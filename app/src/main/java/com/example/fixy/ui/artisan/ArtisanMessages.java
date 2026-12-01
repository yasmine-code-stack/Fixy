package com.example.fixy.ui.artisan;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.service.ArtisanService;

public class ArtisanMessages {

    public static String get(Context ctx, int code) {
        switch (code) {
            case ArtisanService.ERR_METIER:          return ctx.getString(R.string.err_metier);
            case ArtisanService.ERR_TARIF:           return ctx.getString(R.string.err_tarif);
            case ArtisanService.ERR_PROFIL_INCOMPLET: return ctx.getString(R.string.err_profil_incomplet);
            case ArtisanService.ERR_HEURE:           return ctx.getString(R.string.err_heure);
            case ArtisanService.ERR_EN_INTERVENTION: return ctx.getString(R.string.err_en_intervention);
            default:                                 return ctx.getString(R.string.err_inconnue);
        }
    }
}