package com.example.fixy.util;

import android.content.Context;

import com.example.fixy.R;

public class EtatUi {

    // Devis : EN_ATTENTE, ACCEPTE, REFUSE
    public static String devis(Context c, String etat) {
        if ("ACCEPTE".equals(etat)) return c.getString(R.string.quote_status_accepted);
        if ("REFUSE".equals(etat)) return c.getString(R.string.quote_status_refused);
        return c.getString(R.string.quote_status_pending);
    }

    public static int couleurDevis(String etat) {
        if ("ACCEPTE".equals(etat)) return R.color.fx_success;
        if ("REFUSE".equals(etat)) return R.color.fx_danger;
        return R.color.fx_warning;
    }

    // Demande : ENVOYEE, DEVIS_RECUS, ACCEPTEE, EN_COURS, TERMINEE, ANNULEE
    public static String demande(Context c, String etat) {
        if (etat == null) return "";
        switch (etat) {
            case "DEVIS_RECUS": return c.getString(R.string.request_state_quotes);
            case "ACCEPTEE":    return c.getString(R.string.request_state_accepted);
            case "EN_COURS":    return c.getString(R.string.request_state_progress);
            case "TERMINEE":    return c.getString(R.string.request_state_done);
            case "ANNULEE":     return c.getString(R.string.request_state_cancelled);
            default:            return c.getString(R.string.request_state_sent);
        }
    }

    public static int couleurDemande(String etat) {
        if (etat == null) return R.color.fx_text_secondary;
        switch (etat) {
            case "DEVIS_RECUS": return R.color.fx_primary;
            case "ACCEPTEE":
            case "TERMINEE":    return R.color.fx_success;
            case "EN_COURS":    return R.color.fx_warning;
            case "ANNULEE":     return R.color.fx_danger;
            default:            return R.color.fx_text_secondary;
        }
    }
}