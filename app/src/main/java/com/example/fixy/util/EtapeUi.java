package com.example.fixy.util;

import com.example.fixy.R;

public class EtapeUi {

    public static int libelle(String etape) {
        if (etape == null) return R.string.step_not_started;
        switch (etape) {
            case "EN_ROUTE":  return R.string.step_en_route;
            case "SUR_PLACE": return R.string.step_sur_place;
            case "EN_COURS":  return R.string.step_en_cours;
            case "TERMINEE":  return R.string.step_terminee;
            default:          return R.string.step_not_started;
        }
    }

    // Texte du bouton qui fait passer à l'étape suivante (0 : plus d'étape)
    public static int boutonSuivant(String etape) {
        if (etape == null) return R.string.btn_step_start;
        switch (etape) {
            case "EN_ROUTE":  return R.string.btn_step_onsite;
            case "SUR_PLACE": return R.string.btn_step_work;
            case "EN_COURS":  return R.string.btn_step_done;
            default:          return 0;
        }
    }
}