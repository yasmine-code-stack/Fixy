package com.example.fixy.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public class PasswordUtils {

    // Génère un sel aléatoire (16 octets, écrit en hexadécimal)
    public static String genererSel() {
        byte[] sel = new byte[16];
        new SecureRandom().nextBytes(sel);
        return toHex(sel);
    }

    // Hache le mot de passe avec le sel (SHA-256)
    public static String hacher(String motDePasse, String sel) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest((sel + motDePasse).getBytes(StandardCharsets.UTF_8));
            return toHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 indisponible", e);
        }
    }

    // Vérifie un mot de passe saisi par rapport au hash stocké
    public static boolean verifier(String motDePasseSaisi, String sel, String hashStocke) {
        String hashSaisi = hacher(motDePasseSaisi, sel);
        // Comparaison à temps constant (évite les attaques par mesure du temps)
        return MessageDigest.isEqual(
                hashSaisi.getBytes(StandardCharsets.UTF_8),
                hashStocke.getBytes(StandardCharsets.UTF_8));
    }

    private static String toHex(byte[] octets) {
        StringBuilder sb = new StringBuilder();
        for (byte b : octets) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}