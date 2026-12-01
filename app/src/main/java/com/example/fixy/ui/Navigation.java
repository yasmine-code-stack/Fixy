package com.example.fixy.ui;

import android.app.Activity;
import android.content.Intent;

import com.example.fixy.model.User;
import com.example.fixy.ui.admin.AdminHomeActivity;
import com.example.fixy.ui.artisan.ArtisanHomeActivity;
import com.example.fixy.ui.auth.LoginActivity;
import com.example.fixy.ui.client.ClientHomeActivity;

public class Navigation {

    // Redirection selon le rôle
    public static void ouvrirAccueil(Activity a, String role) {
        Class<?> cible;
        if (User.ROLE_ADMIN.equals(role)) {
            cible = AdminHomeActivity.class;
        } else if (User.ROLE_ARTISAN.equals(role)) {
            cible = ArtisanHomeActivity.class;
        } else {
            cible = ClientHomeActivity.class;
        }
        demarrer(a, cible);
    }

    public static void ouvrirLogin(Activity a) {
        demarrer(a, LoginActivity.class);
    }

    // Vide la pile d'écrans : le bouton Retour ne ramène pas à l'écran précédent
    private static void demarrer(Activity a, Class<?> cible) {
        Intent i = new Intent(a, cible);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }
}