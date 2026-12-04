package com.example.fixy.util;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.model.Demande;

public class UrgenceUi {

    public static String libelle(Context c, String urgence) {
        if (Demande.URGENCE_CRITIQUE.equals(urgence)) return c.getString(R.string.urgency_critical);
        if (Demande.URGENCE_MOYENNE.equals(urgence)) return c.getString(R.string.urgency_medium);
        return c.getString(R.string.urgency_low);
    }

    public static int couleur(String urgence) {
        if (Demande.URGENCE_CRITIQUE.equals(urgence)) return R.color.fx_danger;
        if (Demande.URGENCE_MOYENNE.equals(urgence)) return R.color.fx_warning;
        return R.color.fx_text_secondary;
    }
}