package com.clinica.hce.repository;

import com.clinica.hce.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, UUID> {

    Optional<Doctor> findByCmp(String cmp);

    boolean existsByCmp(String cmp);

    boolean existsByCorreo(String correo);
}
