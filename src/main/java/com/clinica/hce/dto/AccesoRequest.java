package com.clinica.hce.dto;

import lombok.Data;

@Data
public class AccesoRequest {
    private String pacienteId;
    private String doctorId;
}
