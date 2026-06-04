package com.clinica.hce.dto;

import com.clinica.hce.entity.enums.Genero;
import com.clinica.hce.entity.enums.TipoDocumento;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PacienteRequest {

    private TipoDocumento tipoDocumento;
    private String        numeroDocumento;
    private String        apellidoPaterno;
    private String        apellidoMaterno;
    private String        nombres;
    private LocalDate     fechaNacimiento;
    private Genero        genero;
    private String        telefono;
    private String        email;
    private String        direccion;
}
