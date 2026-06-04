package com.clinica.hce.service;

import com.clinica.hce.dto.PacienteRequest;
import com.clinica.hce.dto.PacienteResponse;
import com.clinica.hce.entity.Paciente;
import com.clinica.hce.repository.PacienteRepository;
import com.clinica.hce.util.AesEncryptionUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PacienteServiceImpl implements PacienteService {

    private final PacienteRepository pacienteRepository;
    private final AesEncryptionUtil  encryptionUtil;

    @Override
    @Transactional
    public PacienteResponse registrarPaciente(PacienteRequest request) {
        String docHash = encryptionUtil.hmac(request.getNumeroDocumento());

        if (pacienteRepository.existsByNumeroDocumentoHash(docHash)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un paciente registrado con ese documento de identidad");
        }

        Paciente paciente = Paciente.builder()
                .tipoDocumento(request.getTipoDocumento())
                .numeroDocumento(request.getNumeroDocumento())
                .apellidoPaterno(request.getApellidoPaterno())
                .apellidoMaterno(request.getApellidoMaterno())
                .nombres(request.getNombres())
                .fechaNacimiento(request.getFechaNacimiento())
                .genero(request.getGenero())
                .telefono(request.getTelefono())
                .email(request.getEmail())
                .direccion(request.getDireccion())
                .activo(true)
                .build();

        paciente.setNumeroDocumentoHash(docHash);
        paciente.setRegistroHash(computeRegistroHash(paciente));

        return toResponse(pacienteRepository.save(paciente));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PacienteResponse> buscarPorId(UUID id) {
        return pacienteRepository.findById(id).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PacienteResponse> buscarPorDocumento(String numeroDocumento) {
        String docHash = encryptionUtil.hmac(numeroDocumento);
        return pacienteRepository.findByNumeroDocumentoHash(docHash).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PacienteResponse> listarTodos() {
        return pacienteRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    // ── Privados ──────────────────────────────────────────────────────────────

    private PacienteResponse toResponse(Paciente p) {
        return PacienteResponse.builder()
                .id(p.getId())
                .tipoDocumento(p.getTipoDocumento())
                .numeroDocumento(p.getNumeroDocumento())
                .apellidoPaterno(p.getApellidoPaterno())
                .apellidoMaterno(p.getApellidoMaterno())
                .nombres(p.getNombres())
                .fechaNacimiento(p.getFechaNacimiento())
                .genero(p.getGenero())
                .telefono(p.getTelefono())
                .email(p.getEmail())
                .direccion(p.getDireccion())
                .activo(p.isActivo())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }

    private String computeRegistroHash(Paciente p) {
        try {
            String canonical = String.join("|",
                    p.getTipoDocumento().name(),
                    p.getNumeroDocumento(),
                    p.getApellidoPaterno(),
                    p.getApellidoMaterno() != null ? p.getApellidoMaterno() : "",
                    p.getNombres(),
                    p.getFechaNacimiento().toString(),
                    p.getGenero().name()
            );
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(canonical.getBytes(StandardCharsets.UTF_8))
            );
        } catch (NoSuchAlgorithmException e) {
            throw new AesEncryptionUtil.CryptoException("SHA-256 not available", e);
        }
    }
}
