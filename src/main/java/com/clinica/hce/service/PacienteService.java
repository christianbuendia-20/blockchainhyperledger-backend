package com.clinica.hce.service;

import com.clinica.hce.dto.PacienteRequest;
import com.clinica.hce.dto.PacienteResponse;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PacienteService {

    PacienteResponse registrarPaciente(PacienteRequest request);

    Optional<PacienteResponse> buscarPorId(UUID id);

    Optional<PacienteResponse> buscarPorDocumento(String numeroDocumento);

    List<PacienteResponse> listarTodos();
}
