package com.clinica.hce.service;

import com.clinica.hce.dto.HistoriaClinicaContenidoResponse;
import com.clinica.hce.dto.HistoriaClinicaRequest;
import com.clinica.hce.dto.HistoriaClinicaResponse;
import com.clinica.hce.entity.HistoriaClinica;
import com.clinica.hce.repository.HistoriaClinicaRepository;
import com.clinica.hce.repository.PacienteRepository;
import com.clinica.hce.util.AesEncryptionUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class HistoriaClinicaService {

    private final HistoriaClinicaRepository historiaRepository;
    private final PacienteRepository        pacienteRepository;
    private final AesEncryptionUtil         encryptionUtil;
    private final IpfsService               ipfsService;
    private final FabricGatewayService      fabricService;
    private final ObjectMapper              objectMapper;

    /**
     * Flujo completo de registro (Doble Hash cuando se adjunta imagen):
     *  0. [Opcional] imagen → IPFS → imagenCid asignado en el request.
     *  1. Validar paciente en PostgreSQL.
     *  2. Construir JSON canónico (incluye imagenCid si existe).
     *  3. SHA-256(plaintext) → registroHash.
     *  4. AES-256-GCM(plaintext) → contenidoCifrado.
     *  5. Subir contenidoCifrado a IPFS → ipfsHash.
     *  6. RegistrarHistorial en Fabric → fabricTxId.
     *  7. Persistir en PostgreSQL.
     *
     * @param imagen archivo adjunto opcional (radiografía, PDF, etc.).
     */
    @Transactional
    public HistoriaClinicaResponse registrar(HistoriaClinicaRequest request, MultipartFile imagen)
            throws IOException {

        if (imagen != null && !imagen.isEmpty()) {
            String imagenCid = ipfsService.subirArchivoAIpfs(
                imagen.getBytes(),
                imagen.getOriginalFilename() != null ? imagen.getOriginalFilename() : "imagen"
            );
            request.setImagenCid(imagenCid);
            log.info("[HCE] Imagen adjunta subida a IPFS — CID: {} nombre: {}",
                imagenCid, imagen.getOriginalFilename());
        }

        pacienteRepository.findById(request.getPacienteId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Paciente no encontrado: " + request.getPacienteId()));

        String plaintextJson    = buildCanonicalJson(request);
        String registroHash     = sha256(plaintextJson);
        String contenidoCifrado = encryptionUtil.encrypt(plaintextJson);
        String ipfsHash         = ipfsService.subirAIpfs(contenidoCifrado);

        String historiaId = UUID.randomUUID().toString();
        String fabricTxId = fabricService.registrarHistorial(
            historiaId,
            request.getPacienteId().toString(),
            registroHash,
            ipfsHash
        );

        HistoriaClinica historia = HistoriaClinica.builder()
            .id(UUID.fromString(historiaId))
            .pacienteId(request.getPacienteId())
            .tipo(request.getTipo())
            .contenidoCifrado(contenidoCifrado)
            .registroHash(registroHash)
            .ipfsHash(ipfsHash)
            .fabricTxId(fabricTxId)
            .build();

        HistoriaClinica saved = historiaRepository.save(historia);
        log.info("[HCE] Historia registrada — id={} paciente={} txId={}",
            saved.getId(), saved.getPacienteId(), fabricTxId);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public HistoriaClinicaResponse buscarPorId(UUID id) {
        return historiaRepository.findById(id)
            .map(this::toResponse)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Historia clínica no encontrada: " + id));
    }

    @Transactional(readOnly = true)
    public List<HistoriaClinicaResponse> listarPorPaciente(UUID pacienteId) {
        return historiaRepository
            .findByPacienteIdOrderByCreatedAtDesc(pacienteId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    /**
     * Consulta el historial completo de un paciente descargando y descifrando cada
     * documento desde IPFS. No requiere control de acceso en Fabric.
     *
     * Flujo por cada registro:
     *  1. Obtener ipfsHash de PostgreSQL.
     *  2. Descargar contenido cifrado desde IPFS (/api/v0/cat).
     *  3. Descifrar con AES-256-GCM.
     *  4. Deserializar el JSON médico.
     *
     * @param pacienteId UUID del paciente.
     * @return lista vacía si el paciente no tiene historias registradas.
     */
    @Transactional(readOnly = true)
    public List<HistoriaClinicaContenidoResponse> listarHistorialPorPaciente(UUID pacienteId) {
        List<HistoriaClinica> historias =
            historiaRepository.findByPacienteIdOrderByCreatedAtDesc(pacienteId);

        return historias.stream()
            .map(h -> {
                String contenidoCifrado = ipfsService.descargarDeIpfs(h.getIpfsHash());
                String plaintextJson    = encryptionUtil.decrypt(contenidoCifrado);
                Map<String, Object> contenido = parseJson(plaintextJson, h.getId());

                return HistoriaClinicaContenidoResponse.builder()
                    .id(h.getId())
                    .tipo(h.getTipo())
                    .registroHash(h.getRegistroHash())
                    .fabricTxId(h.getFabricTxId())
                    .createdAt(h.getCreatedAt())
                    .contenido(contenido)
                    .build();
            })
            .toList();
    }

    /** Consulta el estado del registro directamente en el ledger de Fabric. */
    public String verificarEnBlockchain(UUID historiaId) {
        return fabricService.consultarHistorial(historiaId.toString());
    }

    /**
     * Consulta protegida por control de acceso en el ledger de Fabric.
     *
     * Flujo:
     *  1. CheckAccess(pacienteId, doctorId) en Fabric.
     *  2. Si el permiso no existe → 403 Forbidden.
     *  3. Si existe → obtiene ipfsHash de PostgreSQL, descarga de IPFS,
     *     descifra con AES-256-GCM y retorna el JSON médico estructurado.
     *
     * @param pacienteId UUID del paciente propietario de los registros.
     * @param doctorId   Identificador del médico solicitante.
     */
    @Transactional(readOnly = true)
    public List<HistoriaClinicaContenidoResponse> obtenerContenidoConAcceso(
            UUID pacienteId, String doctorId) {

        boolean tieneAcceso = fabricService.checkAccess(pacienteId.toString(), doctorId);
        if (!tieneAcceso) {
            log.warn("[HCE] Acceso denegado — doctor={} intentó acceder a paciente={}",
                doctorId, pacienteId);
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "El médico con id '" + doctorId + "' no tiene permiso para acceder " +
                "a los registros del paciente '" + pacienteId + "'");
        }

        List<HistoriaClinica> historias =
            historiaRepository.findByPacienteIdOrderByCreatedAtDesc(pacienteId);

        return historias.stream()
            .map(h -> {
                String contenidoCifrado = ipfsService.descargarDeIpfs(h.getIpfsHash());
                String plaintextJson    = encryptionUtil.decrypt(contenidoCifrado);
                Map<String, Object> contenido = parseJson(plaintextJson, h.getId());

                return HistoriaClinicaContenidoResponse.builder()
                    .id(h.getId())
                    .tipo(h.getTipo())
                    .registroHash(h.getRegistroHash())
                    .fabricTxId(h.getFabricTxId())
                    .createdAt(h.getCreatedAt())
                    .contenido(contenido)
                    .build();
            })
            .toList();
    }

    // ── Privados ──────────────────────────────────────────────────────────────

    private String buildCanonicalJson(HistoriaClinicaRequest req) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("pacienteId",  req.getPacienteId());
        payload.put("tipo",        req.getTipo());
        payload.put("anamnesis",   req.getAnamnesis());
        payload.put("diagnostico", req.getDiagnostico());
        payload.put("tratamiento", req.getTratamiento());
        payload.put("notas",       req.getNotas());
        if (req.getImagenCid() != null && !req.getImagenCid().isBlank()) {
            payload.put("imagenCid", req.getImagenCid());
        }

        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Error al serializar el registro médico", e);
        }
    }

    private Map<String, Object> parseJson(String json, UUID historiaId) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                "Error al parsear contenido descifrado de IPFS para historia " + historiaId, e);
        }
    }

    private static String sha256(String data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                digest.digest(data.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    private HistoriaClinicaResponse toResponse(HistoriaClinica h) {
        return HistoriaClinicaResponse.builder()
            .id(h.getId())
            .pacienteId(h.getPacienteId())
            .tipo(h.getTipo())
            .registroHash(h.getRegistroHash())
            .ipfsHash(h.getIpfsHash())
            .fabricTxId(h.getFabricTxId())
            .createdAt(h.getCreatedAt())
            .build();
    }
}
