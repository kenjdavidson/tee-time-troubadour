package com.kenjdavidson.teetimes.users;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class PiiCrypto {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final byte[] encryptionKey;
    private final byte[] lookupKey;

    public PiiCrypto() {
        String secret = System.getenv("PII_ENCRYPTION_KEY");
        if (secret == null || !secret.matches("[0-9a-fA-F]{64}")) {
            throw new IllegalStateException("PII_ENCRYPTION_KEY must be a stable 32-byte hex key");
        }
        byte[] root = HexFormat.of().parseHex(secret);
        try {
            Mac derivation = Mac.getInstance("HmacSHA256");
            derivation.init(new SecretKeySpec(root, "HmacSHA256"));
            encryptionKey = derivation.doFinal("tee-times:pii:aes:v1".getBytes(StandardCharsets.UTF_8));
            lookupKey = derivation.doFinal("tee-times:email-index:hmac:v1".getBytes(StandardCharsets.UTF_8));
            java.util.Arrays.fill(root, (byte) 0);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to derive profile keys", e);
        }
    }

    public String encrypt(String value) {
        if (value == null) return null;
        try {
            byte[] nonce = new byte[12];
            RANDOM.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"), new GCMParameterSpec(128, nonce));
            byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            byte[] result = new byte[nonce.length + encrypted.length];
            System.arraycopy(nonce, 0, result, 0, nonce.length);
            System.arraycopy(encrypted, 0, result, nonce.length, encrypted.length);
            return Base64.getEncoder().encodeToString(result);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to encrypt profile data", e);
        }
    }

    String decrypt(String value) {
        if (value == null) return null;
        try {
            byte[] bytes = Base64.getDecoder().decode(value);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"), new GCMParameterSpec(128, bytes, 0, 12));
            return new String(cipher.doFinal(bytes, 12, bytes.length - 12), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Unable to decrypt profile data", e);
        }
    }

    public String emailLookup(String normalizedEmail) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(lookupKey, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(normalizedEmail.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to index email", e);
        }
    }
}
