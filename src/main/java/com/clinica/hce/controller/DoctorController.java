package com.clinica.hce.controller;

import com.clinica.hce.dto.DoctorRequest;
import com.clinica.hce.dto.DoctorResponse;
import com.clinica.hce.service.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/doctores")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;

    @PostMapping
    public ResponseEntity<DoctorResponse> registrar(@RequestBody DoctorRequest request) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(doctorService.registrar(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DoctorResponse> obtenerPorId(@PathVariable UUID id) {
        return doctorService.buscarPorId(id)
            .map(ResponseEntity::ok)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Doctor no encontrado con id: " + id));
    }

    @GetMapping
    public ResponseEntity<List<DoctorResponse>> listarTodos() {
        return ResponseEntity.ok(doctorService.listarTodos());
    }
}
