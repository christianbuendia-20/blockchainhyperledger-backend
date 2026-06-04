package com.clinica.hce;

import org.hyperledger.fabric.client.Gateway;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifica que el ApplicationContext arranca correctamente sin depender de
 * infraestructura externa (Hyperledger Fabric, red real).
 *
 * El bean Gateway se mockea para evitar la conexión gRPC durante los tests.
 * Para tests de integración reales usar el perfil 'integration'.
 */
@SpringBootTest
@ActiveProfiles("test")
class HceApplicationTests {

    // Reemplaza el bean fabricGateway con un mock de Mockito.
    // Esto evita que FabricConfig intente leer crypto-config/ ni conectarse al peer.
    @MockBean
    Gateway gateway;

    @Test
    void contextLoads() {
        // Solo verifica que el ApplicationContext se inicializa sin errores.
    }
}
