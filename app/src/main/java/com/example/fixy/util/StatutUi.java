package com.example.fixy.util;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.model.Artisan;

public class StatutUi {

    public static String libelle(Context c, String statut, String heureRetour) {
        if (statut == null) return c.getString(R.string.status_label_offline);
        switch (statut) {
            case Artisan.STATUT_DISPONIBLE:
                return c.getString(R.string.status_label_available);
            case Artisan.STATUT_EN_INTERVENTION:
                return c.getString(R.string.status_label_busy);
            case Artisan.STATUT_EN_PAUSE:
                return heureRetour != null && !heureRetour.isEmpty()
                        ? c.getString(R.string.status_label_pause_until, heureRetour)
                        : c.getString(R.string.status_label_pause);
            default:
                return c.getString(R.string.status_label_offline);
        }
    }

    public static int couleur(String statut) {
        if (statut == null) return R.color.fx_text_secondary;
        switch (statut) {
            case Artisan.STATUT_DISPONIBLE:       return R.color.fx_success;
            case Artisan.STATUT_EN_INTERVENTION:
            case Artisan.STATUT_EN_PAUSE:         return R.color.fx_warning;
            default:                              return R.color.fx_text_secondary;
        }
    }
}