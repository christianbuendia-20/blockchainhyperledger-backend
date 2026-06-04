package com.clinica.hce.repository;

import com.clinica.hce.entity.HistoriaClinica;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HistoriaClinicaRepository extends JpaRepository<HistoriaClinica, UUID> {

    List<HistoriaClinica> findByPacienteIdOrderByCreatedAtDesc(UUID pacienteId);

    Optional<HistoriaClinica> findByIpfsHash(String ipfsHash);

    Optional<HistoriaClinica> findByFabricTxId(String fabricTxId);
}
