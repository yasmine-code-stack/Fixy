package com.example.fixy.util;

import android.content.Context;

import com.example.fixy.R;

import java.util.Locale;

public class ConseilUi {

    // S8 : conseil de sécurité selon le métier
    public static String pour(Context c, String metierNom) {
        String n = metierNom == null ? "" : metierNom.toLowerCase(Locale.ROOT);
        if (n.startsWith("plomb")) return c.getString(R.string.advice_water);
        if (n.startsWith("électr") || n.startsWith("electr")) return c.getString(R.string.advice_electric);
        if (n.startsWith("mécan") || n.startsWith("mecan")) return c.getString(R.string.advice_car);
        if (n.startsWith("serrur")) return c.getString(R.string.advice_lock);
        if (n.startsWith("climat")) return c.getString(R.string.advice_cooling);
        if (n.startsWith("maçon") || n.startsWith("macon")) return c.getString(R.string.advice_build);
        return c.getString(R.string.advice_default);
    }
}