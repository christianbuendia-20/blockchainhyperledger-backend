package com.clinica.hce.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Component
public class AesEncryptionUtil {

    private static final String AES_CIPHER = "AES/GCM/NoPadding";
    private static final String HMAC_ALGO  = "HmacSHA256";
    private static final int    IV_LEN     = 12;   // 96 bits — NIST SP 800-38D
    private static final int    TAG_BITS   = 128;
    private static final int    KEY_BITS   = 256;

    private final SecretKey aesKey;
    private final SecretKey hmacKey;

    public AesEncryptionUtil(
            @Value("${encryption.aes.secret-key}") String base64AesKey,
            @Value("${encryption.aes.hmac-key}")   String base64HmacKey) {

        byte[] aesBytes  = Base64.getDecoder().decode(base64AesKey);
        byte[] hmacBytes = Base64.getDecoder().decode(base64HmacKey);

        if (aesBytes.length  != 32) throw new IllegalArgumentException("AES key must be 32 bytes (256-bit)");
        if (hmacBytes.length != 32) throw new IllegalArgumentException("HMAC key must be 32 bytes");

        this.aesKey  = new SecretKeySpec(aesBytes,  "AES");
        this.hmacKey = new SecretKeySpec(hmacBytes, "HmacSHA256");
    }

    // Salida: Base64( IV[12] || Ciphertext || GCM-Tag[16] )
    public String encrypt(String plaintext) {
        try {
            byte[] iv = new byte[IV_LEN];
            new SecureRandom().nextBytes(iv);

            Cipher cipher = Cipher.getInstance(AES_CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            byte[] combined = new byte[IV_LEN + ciphertext.length];
            System.arraycopy(iv,         0, combined, 0,      IV_LEN);
            System.arraycopy(ciphertext, 0, combined, IV_LEN, ciphertext.length);

            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new CryptoException("AES-GCM encrypt failed", e);
        }
    }

    public String decrypt(String encryptedBase64) {
        try {
            byte[] combined   = Base64.getDecoder().decode(encryptedBase64);
            byte[] iv         = new byte[IV_LEN];
            byte[] ciphertext = new byte[combined.length - IV_LEN];

            System.arraycopy(combined, 0,      iv,         0, IV_LEN);
            System.arraycopy(combined, IV_LEN, ciphertext, 0, ciphertext.length);

            Cipher cipher = Cipher.getInstance(AES_CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(TAG_BITS, iv));

            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new CryptoException("AES-GCM decrypt failed", e);
        }
    }

    // HMAC-SHA256 determinista para búsquedas en DB sin exponer plaintext.
    // Usar exclusivamente en campos indexados (ej. numeroDocumento).
    public String hmac(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(hmacKey);
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new CryptoException("HMAC-SHA256 failed", e);
        }
    }

    // Ejecutar una sola vez en setup inicial o rotación de claves.
    public static String generateBase64Key() {
        try {
            KeyGenerator kg = KeyGenerator.getInstance("AES");
            kg.init(KEY_BITS, new SecureRandom());
            return Base64.getEncoder().encodeToString(kg.generateKey().getEncoded());
        } catch (Exception e) {
            throw new CryptoException("Key generation failed", e);
        }
    }

    public static final class CryptoException extends RuntimeException {
        public CryptoException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
