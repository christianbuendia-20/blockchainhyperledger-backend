package com.clinica.hce.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
public class HistoriaClinicaContenidoResponse {

    private UUID   id;
    private String tipo;
    private String registroHash;
    private String fabricTxId;
    private LocalDateTime createdAt;

    // Contenido médico descifrado y parseado desde IPFS.
    // Campos: pacienteId, tipo, anamnesis, diagnostico, tratamiento, notas.
    private Map<String, Object> contenido;
}
