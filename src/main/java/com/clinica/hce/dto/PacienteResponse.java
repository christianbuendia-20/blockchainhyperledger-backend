package com.clinica.hce.dto;

import com.clinica.hce.entity.enums.Genero;
import com.clinica.hce.entity.enums.TipoDocumento;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class PacienteResponse {

    private UUID          id;
    private TipoDocumento tipoDocumento;
    private String        numeroDocumento;   // descifrado por @Convert al leer de DB
    private String        apellidoPaterno;
    private String        apellidoMaterno;
    private String        nombres;
    private LocalDate     fechaNacimiento;
    private Genero        genero;
    private String        telefono;
    private String        email;
    private String        direccion;
    private boolean       activo;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    // registroHash y numeroDocumentoHash son tokens internos; nunca se exponen al cliente
}
