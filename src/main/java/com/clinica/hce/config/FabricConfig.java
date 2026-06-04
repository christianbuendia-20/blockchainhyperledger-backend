package com.clinica.hce.config;

import io.grpc.ChannelCredentials;
import io.grpc.Grpc;
import io.grpc.ManagedChannel;
import io.grpc.TlsChannelCredentials;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hyperledger.fabric.client.Gateway;
import org.hyperledger.fabric.client.identity.Identities;
import org.hyperledger.fabric.client.identity.Identity;
import org.hyperledger.fabric.client.identity.Signer;
import org.hyperledger.fabric.client.identity.Signers;
import org.hyperledger.fabric.client.identity.X509Identity;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.time.Duration;

@Slf4j
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(FabricProperties.class)
public class FabricConfig {

    private final FabricProperties props;

    /**
     * Bean del Gateway de Hyperledger Fabric (nuevo SDK, Fabric v2.4+).
     * La conexión gRPC se delega al peer; no se administran canales ni orderers manualmente.
     * Spring llama a close() al apagar el contexto.
     */
    @Bean(destroyMethod = "close")
    public Gateway fabricGateway() throws Exception {
        Path basePath = resolveCryptoBase();

        Path tlsCertPath  = basePath.resolve(
            "peerOrganizations/org1.clinica.com/peers/peer0.org1.clinica.com/tls/ca.crt");
        Path signcertsDir = basePath.resolve(
            "peerOrganizations/org1.clinica.com/users/Admin@org1.clinica.com/msp/signcerts");
        Path keystoreDir  = basePath.resolve(
            "peerOrganizations/org1.clinica.com/users/Admin@org1.clinica.com/msp/keystore");

        assertExists(tlsCertPath,  "TLS CA cert del peer");
        assertExists(signcertsDir, "Directorio signcerts del Admin");
        assertExists(keystoreDir,  "Directorio keystore del Admin");

        // ── gRPC con TLS ─────────────────────────────────────────────────────
        ChannelCredentials credentials = TlsChannelCredentials.newBuilder()
            .trustManager(tlsCertPath.toFile())
            .build();

        ManagedChannel grpcChannel = Grpc
            .newChannelBuilder(props.getPeer().getEndpoint(), credentials)
            .overrideAuthority(props.getPeer().getTlsOverride()) // SNI = nombre real del peer
            .build();

        // ── Identidad x.509 del Admin ────────────────────────────────────────
        Path certFile = firstFileIn(signcertsDir, "signcerts");
        X509Certificate certificate = Identities.readX509Certificate(
            Files.newBufferedReader(certFile));
        Identity identity = new X509Identity(props.getMspId(), certificate);

        // ── Clave privada (nombre dinámico en keystore/) ─────────────────────
        Path keyFile    = firstFileIn(keystoreDir, "keystore");
        PrivateKey key  = Identities.readPrivateKey(Files.newBufferedReader(keyFile));
        Signer signer   = Signers.newPrivateKeySigner(key);

        log.info("[Fabric] Conectando a {} (override: {})",
            props.getPeer().getEndpoint(), props.getPeer().getTlsOverride());

        return Gateway.newInstance()
            .identity(identity)
            .signer(signer)
            .connection(grpcChannel)
            .connect();
    }

    @Bean("ipfsRestTemplate")
    public RestTemplate ipfsRestTemplate(RestTemplateBuilder builder) {
        return builder
            .connectTimeout(Duration.ofSeconds(5))
            .readTimeout(Duration.ofSeconds(30))
            .build();
    }

    // ── Utilidades privadas ──────────────────────────────────────────────────

    private Path resolveCryptoBase() {
        String raw = props.getCrypto().getBasePath();
        Path path  = Paths.get(raw);
        if (!path.isAbsolute()) {
            path = Paths.get(System.getProperty("user.dir")).resolve(path).normalize();
        }
        return path;
    }

    private static Path firstFileIn(Path dir, String label) throws IOException {
        try (var stream = Files.list(dir)) {
            return stream
                .filter(p -> !Files.isDirectory(p))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                    "[Fabric] No se encontró ningún archivo en " + label + ": " + dir +
                    ". Asegúrate de haber ejecutado ./network/start-network.sh"));
        }
    }

    private static void assertExists(Path path, String label) {
        if (!Files.exists(path)) {
            throw new IllegalStateException(
                "[Fabric] Archivo/directorio no encontrado — " + label + ": " + path +
                ". Ejecuta ./network/start-network.sh primero.");
        }
    }
}
