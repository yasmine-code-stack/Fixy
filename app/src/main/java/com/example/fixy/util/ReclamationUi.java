package com.example.fixy.util;

import android.content.Context;

import com.example.fixy.R;

public class ReclamationUi {

    // Codes stockés en base, dans le même ordre que les listes de strings.xml
    public static final String[] TYPES = {"RETARD", "TRAVAIL", "PRIX", "COMPORTEMENT", "AUTRE"};
    public static final String[] DECISIONS = {"NON_JUSTIFIEE", "AMIABLE", "AVERTISSEMENT",
            "BAISSE_SCORE", "RETRAIT_BADGE", "SUSPENSION"};

    public static String type(Context c, String code) {
        return libelle(c, R.array.claim_types, TYPES, code);
    }

    public static String decision(Context c, String code) {
        return libelle(c, R.array.claim_decisions, DECISIONS, code);
    }

    private static String libelle(Context c, int tableauId, String[] codes, String code) {
        String[] textes = c.getResources().getStringArray(tableauId);
        for (int i = 0; i < codes.length && i < textes.length; i++) {
            if (codes[i].equals(code)) return textes[i];
        }
        return code == null ? "" : code;
    }

    public static String etat(Context c, String etat) {
        if (etat == null) return "";
        switch (etat) {
            case "EN_EXAMEN": return c.getString(R.string.claim_state_examining);
            case "REPONDUE":  return c.getString(R.string.claim_state_answered);
            case "DECIDEE":   return c.getString(R.string.claim_state_decided);
            case "CLOTUREE":  return c.getString(R.string.claim_state_closed);
            default:          return c.getString(R.string.claim_state_sent);
        }
    }

    public static int couleurEtat(String etat) {
        if (etat == null) return R.color.fx_text_secondary;
        switch (etat) {
            case "EN_EXAMEN":
            case "REPONDUE": return R.color.fx_primary;
            case "DECIDEE":  return R.color.fx_success;
            case "CLOTUREE": return R.color.fx_text_secondary;
            default:         return R.color.fx_warning;
        }
    }

    // 4 -> "★★★★☆"
    public static String etoiles(int note) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) sb.append(i <= note ? "★" : "☆");
        return sb.toString();
    }
}