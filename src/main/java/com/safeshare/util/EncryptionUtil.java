package com.safeshare.util;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * AES-256-GCM Encryption Utility
 *
 * Why AES-256-GCM?
 * - AES-256: 256-bit key strength (vs old AES-128-ECB)
 * - GCM (Galois/Counter Mode): Provides BOTH confidentiality AND integrity
 * (authentication tag).
 * If anyone tampers with the encrypted data, decryption will automatically
 * fail.
 * - Random IV (Initialization Vector): Every file gets a brand-new random
 * 12-byte IV,
 * so even if two users upload the same file, the ciphertext is completely
 * different.
 *
 * Encrypted data format: [12-byte IV] + [encrypted data + 16-byte GCM auth tag]
 */
public class EncryptionUtil {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12; // 96 bits — GCM recommended IV size
    private static final int GCM_TAG_LENGTH = 128; // 128-bit authentication tag (maximum)
    private static final int KEY_SIZE_BITS = 256; // AES-256

    /**
     * Derives the encryption key.
     * Priority: AES_SECRET_KEY environment variable → fallback dev key.
     * 
     * In production (Render/cloud): set AES_SECRET_KEY to a random 32-char string.
     * Generate one with: openssl rand -base64 32
     */
    private static SecretKey getSecretKey() {
        String rawKey = System.getenv("AES_SECRET_KEY");
        if (rawKey == null || rawKey.isBlank()) {
            // Secure fallback for local development — CHANGE IN PRODUCTION
            rawKey = "SafeShareDevKey!SafeShareDevKey!"; // exactly 32 chars = 256 bits
        }
        // Pad or trim to exactly 32 bytes for AES-256
        byte[] keyBytes = Arrays.copyOf(rawKey.getBytes(java.nio.charset.StandardCharsets.UTF_8), 32);
        return new SecretKeySpec(keyBytes, "AES");
    }

    /**
     * Encrypts raw bytes using AES-256-GCM.
     * Prepends the random IV to the output so it can be stored and later used for
     * decryption.
     *
     * @param data raw file bytes
     * @return [IV (12 bytes)] + [ciphertext + GCM auth tag]
     */
    public static byte[] encrypt(byte[] data) throws Exception {
        SecretKey key = getSecretKey();

        // Generate a fresh random IV for every encryption operation
        byte[] iv = new byte[GCM_IV_LENGTH];
        new SecureRandom().nextBytes(iv);

        GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, key, parameterSpec);

        byte[] ciphertext = cipher.doFinal(data);

        // Prepend IV to ciphertext: output = iv + ciphertext
        byte[] encrypted = new byte[GCM_IV_LENGTH + ciphertext.length];
        System.arraycopy(iv, 0, encrypted, 0, GCM_IV_LENGTH);
        System.arraycopy(ciphertext, 0, encrypted, GCM_IV_LENGTH, ciphertext.length);

        return encrypted;
    }

    /**
     * Decrypts AES-256-GCM encrypted bytes.
     * Extracts the IV from the first 12 bytes, then decrypts the rest.
     * If the data was tampered with, GCM will throw an AEADBadTagException
     * automatically.
     *
     * @param encryptedData [IV (12 bytes)] + [ciphertext + GCM auth tag]
     * @return original raw file bytes
     */
    public static byte[] decrypt(byte[] encryptedData) throws Exception {
        if (encryptedData == null || encryptedData.length < GCM_IV_LENGTH + 1) {
            throw new IllegalArgumentException("Invalid encrypted data: too short or null.");
        }

        SecretKey key = getSecretKey();

        // Extract the IV from the first 12 bytes
        byte[] iv = Arrays.copyOfRange(encryptedData, 0, GCM_IV_LENGTH);
        // The rest is the ciphertext (+ GCM auth tag)
        byte[] ciphertext = Arrays.copyOfRange(encryptedData, GCM_IV_LENGTH, encryptedData.length);

        GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, key, parameterSpec);

        // decrypt() will throw if the auth tag doesn't match (data tampered)
        return cipher.doFinal(ciphertext);
    }
}
