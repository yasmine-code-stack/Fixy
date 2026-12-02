package com.example.fixy.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import com.example.fixy.dao.UserDao;
import com.example.fixy.model.User;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.service.AuthService;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.ThemeManager;

// Écran de base des 3 accueils : vérifie le rôle, affiche le nom, gère déconnexion et thème
public abstract class BaseHomeActivity extends AppCompatActivity {

    protected SessionManager session;

    protected abstract String roleAttendu();

    protected abstract int titreRole();

    // Chaque rôle peut fournir son propre layout
    protected int layoutId() { return R.layout.activity_home; }

    // Appelée quand l'écran est prêt (pour les éléments propres à chaque rôle)
    protected void onAccueilPret() { }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        // Compte suspendu pendant que la session était ouverte -> on la ferme
        User compte = new UserDao(this).getById(session.getUserId());
        if (compte == null || !compte.isActif()) {
            new AuthService(this).deconnecter();
            Toast.makeText(this, R.string.err_compte_suspendu, Toast.LENGTH_LONG).show();
            Navigation.ouvrirLogin(this);
            return;
        }
        // Accès limité selon le rôle : non connecté ou mauvais rôle -> connexion
        if (!session.estConnecte() || !roleAttendu().equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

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

        onAccueilPret();
    }
}