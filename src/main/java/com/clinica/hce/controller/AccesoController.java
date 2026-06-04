package com.clinica.hce.controller;

import com.clinica.hce.dto.AccesoRequest;
import com.clinica.hce.service.FabricGatewayService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/accesos")
@RequiredArgsConstructor
public class AccesoController {

    private final FabricGatewayService fabricService;

    /**
     * Otorga a un médico permiso de lectura sobre los registros de un paciente.
     * Registra el permiso en el ledger de Hyperledger Fabric (inmutable, auditable).
     *
     * POST /api/accesos/otorgar
     * Body: { "pacienteId": "uuid", "doctorId": "uuid" }
     */
    @PostMapping("/otorgar")
    public ResponseEntity<Void> grantAccess(@RequestBody AccesoRequest request) {
        fabricService.grantAccess(request.getPacienteId(), request.getDoctorId());
        return ResponseEntity.ok().build();
    }

    /**
     * Revoca el permiso de un médico sobre los registros de un paciente.
     * Elimina la entrada de acceso del ledger de Hyperledger Fabric.
     *
     * POST /api/accesos/revocar
     * Body: { "pacienteId": "uuid", "doctorId": "uuid" }
     */
    @PostMapping("/revocar")
    public ResponseEntity<Void> revokeAccess(@RequestBody AccesoRequest request) {
        fabricService.revokeAccess(request.getPacienteId(), request.getDoctorId());
        return ResponseEntity.ok().build();
    }
}
