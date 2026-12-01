package com.example.fixy.ui;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.service.AuthService;
import com.example.fixy.util.SessionManager;

// Écran de base des 3 accueils : vérifie le rôle, affiche le nom, gère la déconnexion
public abstract class BaseHomeActivity extends AppCompatActivity {

    protected abstract String roleAttendu();
    protected abstract int titreRole();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);

        // Accès limité selon le rôle : non connecté ou mauvais rôle -> connexion
        if (!session.estConnecte() || !roleAttendu().equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_home);

        ((TextView) findViewById(R.id.tvRole)).setText(titreRole());
        ((TextView) findViewById(R.id.tvNom)).setText(
                getString(R.string.home_welcome) + " " + session.getNom());

        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            new AuthService(this).deconnecter();   // F3 : fermer la session
            Navigation.ouvrirLogin(this);
        });
    }
}