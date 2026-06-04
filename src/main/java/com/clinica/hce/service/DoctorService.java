package com.clinica.hce.service;

import com.clinica.hce.dto.DoctorRequest;
import com.clinica.hce.dto.DoctorResponse;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoctorService {

    DoctorResponse registrar(DoctorRequest request);

    Optional<DoctorResponse> buscarPorId(UUID id);

    List<DoctorResponse> listarTodos();
}
