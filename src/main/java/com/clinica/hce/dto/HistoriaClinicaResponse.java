package com.clinica.hce.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class HistoriaClinicaResponse {

    private UUID          id;
    private UUID          pacienteId;
    private String        tipo;
    private String        registroHash;
    private String        ipfsHash;
    private String        fabricTxId;
    private LocalDateTime createdAt;
}
