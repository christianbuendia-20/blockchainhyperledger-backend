package com.clinica.hce.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "fabric")
public class FabricProperties {

    private String mspId       = "Org1MSP";
    private String channelName = "canal-hce";
    private String chaincodeName = "hce-contract";

    private Peer   peer   = new Peer();
    private Crypto crypto = new Crypto();

    @Data
    public static class Peer {
        /** host:port del peer accesible desde el host (Docker port mapping). */
        private String endpoint   = "localhost:7051";
        /** Nombre del peer en el certificado TLS (para overrideAuthority). */
        private String tlsOverride = "peer0.org1.clinica.com";
    }

    @Data
    public static class Crypto {
        /** Ruta al directorio crypto-config generado por cryptogen. */
        private String basePath = "../network/crypto-config";
    }
}
