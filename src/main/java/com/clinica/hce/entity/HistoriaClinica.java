package com.clinica.hce.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "historias_clinicas",
    indexes = {
        @Index(name = "idx_hc_paciente",  columnList = "paciente_id"),
        @Index(name = "idx_hc_ipfs_hash", columnList = "ipfs_hash")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class HistoriaClinica {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    @Column(updatable = false, nullable = false, columnDefinition = "UUID")
    private UUID id;

    @ToString.Include
    @Column(name = "paciente_id", nullable = false, columnDefinition = "UUID")
    private UUID pacienteId;

    @ToString.Include
    @Column(name = "tipo", nullable = false, length = 50)
    private String tipo;

    // Contenido médico cifrado con AES-256-GCM (HIPAA).
    // El servicio cifra explícitamente antes de asignar este campo; JPA lo almacena as-is.
    @Column(name = "contenido_cifrado", nullable = false, columnDefinition = "TEXT")
    private String contenidoCifrado;

    // SHA-256 del plaintext — usado por el chaincode para verificar integridad
    @Column(name = "registro_hash", nullable = false, length = 64)
    private String registroHash;

    // CID de IPFS donde reside el contenido cifrado
    @Column(name = "ipfs_hash", nullable = false, length = 128)
    private String ipfsHash;

    // ID de la transacción de Hyperledger Fabric
    @Column(name = "fabric_tx_id", length = 128)
    private String fabricTxId;

    @ToString.Include
    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
