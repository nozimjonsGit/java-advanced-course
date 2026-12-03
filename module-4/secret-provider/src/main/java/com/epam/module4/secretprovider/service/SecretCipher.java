package com.epam.module4.secretprovider.service;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.KDF;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.HKDFParameterSpec;
import org.springframework.stereotype.Component;

/**
 * Encrypts secrets with AES-GCM, under a key derived from the token in their link with
 * HKDF-SHA256. The token is never stored, so the database and its backups cannot reveal a secret
 * without its link, and the application needs no key of its own.
 */
@Component
public class SecretCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int KEY_BYTES = 32;
    /** Keeps this key apart from anything else that might ever be derived from the same token. */
    private static final byte[] KEY_INFO = "secret-provider content encryption key v1".getBytes(StandardCharsets.UTF_8);

    private final SecureRandom random = new SecureRandom();

    /**
     * Returns the random IV followed by the ciphertext and its authentication tag.
     */
    public byte[] encrypt(String content, String token) {
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, keyFor(token), new GCMParameterSpec(TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(content.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.allocate(IV_BYTES + ciphertext.length).put(iv).put(ciphertext).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not encrypt the secret", e);
        }
    }

    /**
     * @throws IllegalStateException if the token is not the one the secret was encrypted with, or
     *                               the encrypted secret was changed
     */
    public String decrypt(byte[] encrypted, String token) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, keyFor(token), new GCMParameterSpec(TAG_BITS, encrypted, 0, IV_BYTES));
            byte[] content = cipher.doFinal(encrypted, IV_BYTES, encrypted.length - IV_BYTES);
            return new String(content, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not decrypt the secret with the token of its link", e);
        }
    }

    private static SecretKey keyFor(String token) throws GeneralSecurityException {
        byte[] tokenBytes = Base64.getUrlDecoder().decode(token);
        return KDF.getInstance("HKDF-SHA256").deriveKey("AES", HKDFParameterSpec.ofExtract()
                .addIKM(tokenBytes)
                .thenExpand(KEY_INFO, KEY_BYTES));
    }
}
