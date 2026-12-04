package com.example.fixy.ui;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.service.ConfianceService;

public class ConfianceMessages {

    public static String get(Context c, int code) {
        switch (code) {
            case ConfianceService.ERR_NOTE:             return c.getString(R.string.err_review_note);
            case ConfianceService.ERR_NON_TERMINEE:     return c.getString(R.string.err_review_closed);
            case ConfianceService.ERR_DEJA_NOTE:        return c.getString(R.string.err_review_exists);
            case ConfianceService.ERR_DESCRIPTION:      return c.getString(R.string.err_claim_desc);
            case ConfianceService.ERR_ETAT:             return c.getString(R.string.err_claim_state);
            case ConfianceService.ERR_REPONSE:          return c.getString(R.string.err_claim_answer);
            case ConfianceService.ERR_SANS_MISSION:     return c.getString(R.string.err_claim_no_mission);
            case ConfianceService.ERR_DEJA_RECLAMATION: return c.getString(R.string.err_claim_exists);
            default:                                    return c.getString(R.string.err_inconnue);
        }
    }
}