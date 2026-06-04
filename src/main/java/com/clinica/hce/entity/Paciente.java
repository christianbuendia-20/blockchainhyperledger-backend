package com.clinica.hce.entity;

import com.clinica.hce.entity.converter.EncryptedStringConverter;
import com.clinica.hce.entity.enums.Genero;
import com.clinica.hce.entity.enums.TipoDocumento;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "pacientes",
    indexes = @Index(name = "idx_pac_doc_hash", columnList = "numero_documento_hash")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class Paciente {

    // FHIR: Resource.id — identificador técnico interno
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    @ToString.Include
    @Column(updatable = false, nullable = false, columnDefinition = "UUID")
    private UUID id;

    // FHIR: Patient.identifier.system
    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false, length = 30)
    private TipoDocumento tipoDocumento;

    // FHIR: Patient.identifier.value — PHI cifrado en reposo (HIPAA)
    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "numero_documento", nullable = false, columnDefinition = "TEXT")
    private String numeroDocumento;

    // HMAC-SHA256 del numeroDocumento: permite lookup exacto sin descifrar
    @ToString.Include
    @Column(name = "numero_documento_hash", nullable = false, unique = true, length = 64)
    private String numeroDocumentoHash;

    // FHIR: Patient.name.family
    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "apellido_paterno", nullable = false, columnDefinition = "TEXT")
    private String apellidoPaterno;

    // FHIR: Patient.name.family (segundo apellido)
    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "apellido_materno", columnDefinition = "TEXT")
    private String apellidoMaterno;

    // FHIR: Patient.name.given
    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "nombres", nullable = false, columnDefinition = "TEXT")
    private String nombres;

    // FHIR: Patient.birthDate — en claro para cálculos de edad y filtros por rango
    @Column(name = "fecha_nacimiento", nullable = false)
    private LocalDate fechaNacimiento;

    // FHIR: Patient.gender (AdministrativeGender)
    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(name = "genero", nullable = false, length = 10)
    private Genero genero;

    // FHIR: Patient.telecom[system=phone] — PHI cifrado
    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "telefono", columnDefinition = "TEXT")
    private String telefono;

    // FHIR: Patient.telecom[system=email] — PHI cifrado
    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "email", columnDefinition = "TEXT")
    private String email;

    // FHIR: Patient.address.text — PHI cifrado
    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "direccion", columnDefinition = "TEXT")
    private String direccion;

    // FHIR: Patient.active
    @ToString.Include
    @Builder.Default
    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    // Hash SHA-256 del snapshot del registro para anclar en Hyperledger Fabric
    @Column(name = "registro_hash", length = 64)
    private String registroHash;

    @ToString.Include
    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
