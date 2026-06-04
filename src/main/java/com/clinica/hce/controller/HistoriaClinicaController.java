package com.clinica.hce.controller;

import com.clinica.hce.dto.HistoriaClinicaContenidoResponse;
import com.clinica.hce.dto.HistoriaClinicaRequest;
import com.clinica.hce.dto.HistoriaClinicaResponse;
import com.clinica.hce.service.HistoriaClinicaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/historias-clinicas")
@RequiredArgsConstructor
public class HistoriaClinicaController {

    private final HistoriaClinicaService historiaClinicaService;

    /**
     * Registra una historia clínica con imagen médica opcional (Doble Hash).
     *
     * Consumo multipart/form-data:
     *  - Part "datos"  : JSON con los campos de HistoriaClinicaRequest.
     *  - Part "imagen" : archivo binario (radiografía, PDF, etc.) — opcional.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<HistoriaClinicaResponse> registrar(
            @RequestPart("datos") HistoriaClinicaRequest request,
            @RequestPart(value = "imagen", required = false) MultipartFile imagen)
            throws IOException {

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(historiaClinicaService.registrar(request, imagen));
    }

    /** Retorna metadatos de una historia por su ID (sin contenido médico). */
    @GetMapping("/{id}")
    public ResponseEntity<HistoriaClinicaResponse> obtenerPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(historiaClinicaService.buscarPorId(id));
    }

    /** Lista metadatos de todas las historias de un paciente (sin contenido). */
    @GetMapping("/paciente/{pacienteId}")
    public ResponseEntity<List<HistoriaClinicaResponse>> listarPorPaciente(
            @PathVariable UUID pacienteId) {

        return ResponseEntity.ok(historiaClinicaService.listarPorPaciente(pacienteId));
    }

    /**
     * Retorna el historial clínico completo de un paciente con contenido descifrado.
     * Descarga cada documento desde IPFS y aplica AES-256-GCM para entregar el JSON médico.
     * No requiere control de acceso en Fabric (uso interno / integración frontend).
     *
     * GET /api/historias-clinicas/paciente/{pacienteId}/historial
     *
     * @return 200 con la lista de registros, o 204 si el paciente no tiene historias.
     */
    @GetMapping("/paciente/{pacienteId}/historial")
    public ResponseEntity<List<HistoriaClinicaContenidoResponse>> listarHistorialPorPaciente(
            @PathVariable UUID pacienteId) {

        List<HistoriaClinicaContenidoResponse> historial =
            historiaClinicaService.listarHistorialPorPaciente(pacienteId);

        if (historial.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(historial);
    }

    /** Verifica la integridad del registro consultando directamente el ledger de Fabric. */
    @GetMapping("/{id}/blockchain")
    public ResponseEntity<String> verificarEnBlockchain(@PathVariable UUID id) {
        return ResponseEntity.ok(historiaClinicaService.verificarEnBlockchain(id));
    }

    /**
     * Endpoint protegido por control de acceso en Fabric.
     *
     * Flujo:
     *  1. CheckAccess(pacienteId, doctorId) en el ledger — si no hay permiso → 403.
     *  2. Obtiene ipfsHash de cada historia desde PostgreSQL.
     *  3. Descarga el contenido cifrado desde IPFS.
     *  4. Descifra con AES-256-GCM.
     *  5. Retorna el JSON médico estructurado.
     *
     * GET /api/historias-clinicas/paciente/{pacienteId}/contenido?doctorId={doctorId}
     */
    @GetMapping("/paciente/{pacienteId}/contenido")
    public ResponseEntity<List<HistoriaClinicaContenidoResponse>> obtenerContenidoPorPaciente(
            @PathVariable UUID pacienteId,
            @RequestParam UUID doctorId) {

        return ResponseEntity.ok(
            historiaClinicaService.obtenerContenidoConAcceso(pacienteId, doctorId.toString()));
    }
}
