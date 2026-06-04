package com.clinica.hce.dto;

import lombok.Data;

@Data
public class DoctorRequest {

    private String nombres;
    private String apellidos;
    private String cmp;
    private String especialidad;
    private String correo;
}
