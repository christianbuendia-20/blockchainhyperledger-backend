package com.clinica.hce.dto;

import lombok.Data;

import java.util.UUID;

@Data
public class HistoriaClinicaRequest {

    private UUID   pacienteId;
    /** CONSULTA | LABORATORIO | IMAGEN | PROCEDIMIENTO | URGENCIA */
    private String tipo;
    private String anamnesis;
    private String diagnostico;
    private String tratamiento;
    private String notas;
    /** CID asignado por IPFS al archivo de imagen adjunto (lo asigna el servicio, no el cliente). */
    private String imagenCid;
}
