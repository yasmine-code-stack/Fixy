package com.example.fixy.util;

public class TexteUtils {

    // "Karim Mansour" -> "KM"
    public static String initiales(String nom) {
        if (nom == null || nom.trim().isEmpty()) return "?";
        String[] mots = nom.trim().split("\\s+");
        String ini = mots[0].substring(0, 1);
        if (mots.length > 1) ini += mots[1].substring(0, 1);
        return ini.toUpperCase();
    }

    // 25.0 -> "25", 22.5 -> "22.5"
    public static String nombre(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}