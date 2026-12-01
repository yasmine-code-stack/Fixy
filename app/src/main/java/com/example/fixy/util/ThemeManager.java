package com.example.fixy.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

public class ThemeManager {

    private static final String PREFS = "fixy_theme";
    private static final String KEY_MODE = "mode";

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // À appeler au démarrage de l'application
    public static void appliquerSauvegarde(Context c) {
        int mode = prefs(c).getInt(KEY_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static boolean estSombre(Context c) {
        int flags = c.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return flags == Configuration.UI_MODE_NIGHT_YES;
    }

    // Bascule clair <-> sombre et mémorise le choix
    public static void basculer(Context c) {
        int nouveau = estSombre(c)
                ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_YES;
        prefs(c).edit().putInt(KEY_MODE, nouveau).apply();
        AppCompatDelegate.setDefaultNightMode(nouveau);   // recrée l'écran automatiquement
    }
}