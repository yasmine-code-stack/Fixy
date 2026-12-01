package com.example.fixy.ui.auth;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.service.AuthService;

// Transforme un code de résultat d'AuthService en message lisible
public class AuthMessages {

    public static String get(Context ctx, int code) {
        switch (code) {
            case AuthService.ERR_CHAMPS_VIDES:     return ctx.getString(R.string.err_champs_vides);
            case AuthService.ERR_EMAIL_INVALIDE:   return ctx.getString(R.string.err_email_invalide);
            case AuthService.ERR_MDP_COURT:        return ctx.getString(R.string.err_mdp_court);
            case AuthService.ERR_EMAIL_EXISTE:     return ctx.getString(R.string.err_email_existe);
            case AuthService.ERR_TEL_EXISTE:       return ctx.getString(R.string.err_tel_existe);
            case AuthService.ERR_IDENTIFIANTS:     return ctx.getString(R.string.err_identifiants);
            case AuthService.ERR_COMPTE_SUSPENDU:  return ctx.getString(R.string.err_compte_suspendu);
            default:                               return ctx.getString(R.string.err_inconnue);
        }
    }
}