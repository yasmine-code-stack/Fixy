package com.example.fixy.ui;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.service.DemandeService;

public class DemandeMessages {

    public static String get(Context c, int code) {
        switch (code) {
            case DemandeService.ERR_METIER:       return c.getString(R.string.err_metier);
            case DemandeService.ERR_DESCRIPTION:  return c.getString(R.string.err_request_desc);
            case DemandeService.ERR_ADRESSE:      return c.getString(R.string.err_request_address);
            case DemandeService.ERR_PRIX:         return c.getString(R.string.err_price);
            case DemandeService.ERR_DUREE:        return c.getString(R.string.err_duration);
            case DemandeService.ERR_DATE:         return c.getString(R.string.err_date);
            case DemandeService.ERR_FERMEE:       return c.getString(R.string.err_request_closed);
            case DemandeService.ERR_DEJA_ENVOYE:  return c.getString(R.string.err_quote_exists);
            case DemandeService.ERR_PROFIL:       return c.getString(R.string.err_need_profile_requests);
            default:                              return c.getString(R.string.err_inconnue);
        }
    }
}