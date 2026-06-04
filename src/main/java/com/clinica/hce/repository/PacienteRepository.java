package com.clinica.hce.repository;

import com.clinica.hce.entity.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PacienteRepository extends JpaRepository<Paciente, UUID> {

    Optional<Paciente> findByNumeroDocumentoHash(String hash);

    boolean existsByNumeroDocumentoHash(String hash);
}
