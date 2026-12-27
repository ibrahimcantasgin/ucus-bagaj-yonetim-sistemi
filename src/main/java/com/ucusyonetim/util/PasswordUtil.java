package com.ucusyonetim.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/**
 * Şifre güvenliği için SHA-256 özetleme (hashing) yardımcı sınıfı.
 * PostgreSQL'deki encode(sha256(convert_to(sifre, 'UTF8')), 'hex') çıktısıyla birebir uyumludur.
 */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    public static String sha256Hex(String plainPassword) {
        if (plainPassword == null) {
            return null;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(plainPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algoritması bulunamadı.", e);
        }
    }

    public static boolean isSha256Hash(String value) {
        return value != null && value.matches("^[0-9a-fA-F]{64}$");
    }

    public static String hashIfNeeded(String password) {
        if (password == null) {
            return null;
        }
        if (isSha256Hash(password)) {
            return password.toLowerCase(Locale.ROOT);
        }
        return sha256Hex(password);
    }
}
