package com.clinica.hce.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class IpfsService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String       addUrl;
    private final String       catUrl;

    public IpfsService(
            @Qualifier("ipfsRestTemplate") RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${ipfs.api.host:localhost}") String host,
            @Value("${ipfs.api.port:5001}") int port) {

        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        String base  = "http://" + host + ":" + port + "/api/v0";
        this.addUrl  = base + "/add";
        this.catUrl  = base + "/cat";
    }

    /**
     * Sube contenido textual al nodo IPFS local (texto plano o Base64 cifrado).
     *
     * @param contenido String a persistir.
     * @return CID asignado por IPFS.
     */
    public String subirAIpfs(String contenido) {
        return subirArchivoAIpfs(contenido.getBytes(StandardCharsets.UTF_8), "record.json");
    }

    /**
     * Sube bytes binarios al nodo IPFS local vía multipart/form-data.
     * Usar para imágenes médicas, PDFs y otros archivos adjuntos.
     *
     * @param bytes    contenido binario del archivo.
     * @param filename nombre con el que se registra el archivo en el part multipart.
     * @return CID asignado por IPFS.
     */
    public String subirArchivoAIpfs(byte[] bytes, String filename) {
        try {
            ByteArrayResource resource = new ByteArrayResource(bytes) {
                @Override public String getFilename() { return filename; }
            };

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", resource);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            ResponseEntity<String> response = restTemplate.postForEntity(
                addUrl, new HttpEntity<>(body, headers), String.class);

            if (response.getBody() == null) {
                throw new IpfsException("Respuesta vacía del nodo IPFS al subir archivo");
            }

            String firstLine = response.getBody().trim().lines().findFirst()
                .orElseThrow(() -> new IpfsException("Respuesta IPFS sin contenido"));

            JsonNode node = objectMapper.readTree(firstLine);
            String cid = node.path("Hash").asText();

            if (cid.isBlank()) {
                throw new IpfsException("El nodo IPFS no devolvió un CID válido: " + firstLine);
            }

            log.info("[IPFS] Archivo subido — CID: {} nombre: {}", cid, filename);
            return cid;

        } catch (IpfsException e) {
            throw e;
        } catch (Exception e) {
            throw new IpfsException("Error al subir archivo al nodo IPFS en " + addUrl, e);
        }
    }

    /**
     * Descarga el contenido asociado a un CID desde el nodo IPFS local.
     * El contenido retornado es exactamente lo que fue subido (p.ej. Base64 cifrado AES-GCM).
     *
     * @param cid Content Identifier de IPFS.
     * @return String con el contenido raw almacenado bajo ese CID.
     */
    public String descargarDeIpfs(String cid) {
        try {
            String url = catUrl + "?arg=" + cid;
            ResponseEntity<byte[]> response = restTemplate.postForEntity(url, null, byte[].class);

            if (response.getBody() == null || response.getBody().length == 0) {
                throw new IpfsException("Respuesta vacía del nodo IPFS al descargar CID: " + cid);
            }

            String contenido = new String(response.getBody(), StandardCharsets.UTF_8);
            log.info("[IPFS] Contenido descargado — CID: {} ({} bytes)", cid, response.getBody().length);
            return contenido;

        } catch (IpfsException e) {
            throw e;
        } catch (Exception e) {
            throw new IpfsException("Error al descargar CID " + cid + " del nodo IPFS", e);
        }
    }

    public static final class IpfsException extends RuntimeException {
        public IpfsException(String message)                  { super(message); }
        public IpfsException(String message, Throwable cause) { super(message, cause); }
    }
}
