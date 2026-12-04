package com.example.fixy.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.dao.UserDao;
import com.example.fixy.model.User;
import com.example.fixy.service.AlerteService;
import com.example.fixy.service.AuthService;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.ThemeManager;

// Écran de base des 3 accueils : vérifie le rôle, affiche le nom, gère déconnexion, thème et cloche
public abstract class BaseHomeActivity extends AppCompatActivity {

    protected SessionManager session;
    private AlerteService alertes;
    private boolean pret = false;

    protected abstract String roleAttendu();

    protected abstract int titreRole();

    protected int layoutId() { return R.layout.activity_home; }

    protected void onAccueilPret() { }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);

        // Accès limité selon le rôle : non connecté ou mauvais rôle -> connexion
        if (!session.estConnecte() || !roleAttendu().equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        // Compte suspendu pendant que la session était ouverte -> on la ferme
        User compte = new UserDao(this).getById(session.getUserId());
        if (compte == null || !compte.isActif()) {
            new AuthService(this).deconnecter();
            Toast.makeText(this, R.string.err_compte_suspendu, Toast.LENGTH_LONG).show();
            Navigation.ouvrirLogin(this);
            return;
        }

        alertes = new AlerteService(this);
        setContentView(layoutId());

        TextView tvRole = findViewById(R.id.tvRole);
        if (tvRole != null) tvRole.setText(titreRole());

        TextView tvNom = findViewById(R.id.tvNom);
        if (tvNom != null) tvNom.setText(session.getNom());

        View btnLogout = findViewById(R.id.btnLogout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                new AuthService(this).deconnecter();   // F3 : fermer la session
                Navigation.ouvrirLogin(this);
            });
        }

        View btnTheme = findViewById(R.id.btnTheme);
        if (btnTheme != null) {
            btnTheme.setOnClickListener(v -> ThemeManager.basculer(this));
        }

        // F4 : la cloche ouvre l'écran des alertes
        View bell = findViewById(R.id.btnBell);
        if (bell != null) {
            bell.setOnClickListener(v -> startActivity(new Intent(this, AlertesActivity.class)));
        }

        pret = true;
        onAccueilPret();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pret) majCloche();
    }

    // La cloche devient rouge quand il y a des alertes non lues
    private void majCloche() {
        View bell = findViewById(R.id.btnBell);
        if (!(bell instanceof ImageButton)) return;
        int n = alertes.compterNonLues(session.getUserId());
        int couleur = ContextCompat.getColor(this, n > 0 ? R.color.fx_danger : R.color.fx_text);
        ((ImageButton) bell).setImageTintList(ColorStateList.valueOf(couleur));
    }
}