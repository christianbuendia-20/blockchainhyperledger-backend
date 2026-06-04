package com.clinica.hce.service;

import com.clinica.hce.dto.DoctorRequest;
import com.clinica.hce.dto.DoctorResponse;
import com.clinica.hce.entity.Doctor;
import com.clinica.hce.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;

    @Override
    @Transactional
    public DoctorResponse registrar(DoctorRequest request) {
        if (doctorRepository.existsByCmp(request.getCmp())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Ya existe un doctor registrado con el CMP: " + request.getCmp());
        }
        if (doctorRepository.existsByCorreo(request.getCorreo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Ya existe un doctor registrado con el correo: " + request.getCorreo());
        }

        Doctor doctor = Doctor.builder()
            .nombres(request.getNombres())
            .apellidos(request.getApellidos())
            .cmp(request.getCmp())
            .especialidad(request.getEspecialidad())
            .correo(request.getCorreo())
            .build();

        return toResponse(doctorRepository.save(doctor));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DoctorResponse> buscarPorId(UUID id) {
        return doctorRepository.findById(id).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponse> listarTodos() {
        return doctorRepository.findAll()
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    private DoctorResponse toResponse(Doctor doctor) {
        return DoctorResponse.builder()
            .id(doctor.getId())
            .nombres(doctor.getNombres())
            .apellidos(doctor.getApellidos())
            .cmp(doctor.getCmp())
            .especialidad(doctor.getEspecialidad())
            .correo(doctor.getCorreo())
            .activo(doctor.isActivo())
            .createdAt(doctor.getCreatedAt())
            .build();
    }
}
