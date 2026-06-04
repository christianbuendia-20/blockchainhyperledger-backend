package com.clinica.hce.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class DoctorResponse {

    private UUID          id;
    private String        nombres;
    private String        apellidos;
    private String        cmp;
    private String        especialidad;
    private String        correo;
    private boolean       activo;
    private LocalDateTime createdAt;
}
