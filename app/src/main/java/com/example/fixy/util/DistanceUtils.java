package com.example.fixy.util;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.model.ArtisanInfo;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class DistanceUtils {

    private static final double RAYON_TERRE_KM = 6371.0;

    // Formule de Haversine : distance à vol d'oiseau entre deux points GPS, en km
    public static double km(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RAYON_TERRE_KM * Math.asin(Math.sqrt(a));
    }

    // Calcule la distance de chaque artisan puis trie du plus proche au plus loin.
    // Les artisans sans position passent à la fin. Sans position du client : pas de tri.
    public static void trier(List<ArtisanInfo> liste, double[] positionClient) {
        for (ArtisanInfo a : liste) {
            a.distanceKm = (positionClient != null && a.aPosition)
                    ? km(positionClient[0], positionClient[1], a.latitude, a.longitude)
                    : -1;
        }
        if (positionClient == null) return;

        // Le tri est stable : à distance égale, l'ordre précédent (statut, score) est gardé
        Collections.sort(liste, (x, y) -> {
            boolean xInconnu = x.distanceKm < 0;
            boolean yInconnu = y.distanceKm < 0;
            if (xInconnu && yInconnu) return 0;
            if (xInconnu) return 1;
            if (yInconnu) return -1;
            return Double.compare(x.distanceKm, y.distanceKm);
        });
    }

    // 0.85 -> "850 m", 3.24 -> "3.2 km"
    public static String formater(Context c, double km) {
        if (km < 1) {
            return c.getString(R.string.distance_m, Math.round(km * 1000));
        }
        return c.getString(R.string.distance_km, String.format(Locale.getDefault(), "%.1f", km));
    }
}