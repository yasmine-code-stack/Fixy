package com.example.fixy.ui.artisan;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.User;
import com.example.fixy.service.ArtisanService;
import com.example.fixy.ui.BaseHomeActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Locale;

public class ArtisanHomeActivity extends BaseHomeActivity {

    private ArtisanService service;
    private TextView tvStatutMsg, tvMetier;

    @Override protected String roleAttendu() { return User.ROLE_ARTISAN; }
    @Override protected int titreRole() { return R.string.home_artisan; }
    @Override protected int layoutId() { return R.layout.activity_home_artisan; }

    @Override
    protected void onAccueilPret() {
        service = new ArtisanService(this);
        tvStatutMsg = findViewById(R.id.tvStatutMsg);
        tvMetier = findViewById(R.id.tvMetier);

        String nom = session.getNom() == null ? "" : session.getNom().trim();
        ((TextView) findViewById(R.id.tvInitiales)).setText(initiales(nom));

        // A2 : changement de statut
        findViewById(R.id.btnWorking).setOnClickListener(
                v -> appliquer(Artisan.STATUT_DISPONIBLE, null));
        findViewById(R.id.btnNotWorking).setOnClickListener(
                v -> appliquer(Artisan.STATUT_HORS_LIGNE, null));
        findViewById(R.id.btnPause).setOnClickListener(v -> choisirHeureRetour());

        View bell = findViewById(R.id.btnBell);
        if (bell != null) bell.setOnClickListener(v -> messageBientot());

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(R.id.nav_requests);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfilArtisanActivity.class));
                return false;                      // l'onglet reste sur « Demandes »
            }
            if (id != R.id.nav_requests) messageBientot();
            return id == R.id.nav_requests;
        });

        rafraichir();
    }

    // Au retour depuis « Mon profil », on relit la base
    @Override
    protected void onResume() {
        super.onResume();
        if (service != null) rafraichir();
    }

    private void choisirHeureRetour() {
        new TimePickerDialog(this, (view, heure, minute) ->
                appliquer(Artisan.STATUT_EN_PAUSE,
                        String.format(Locale.US, "%02d:%02d", heure, minute)),
                12, 0, true).show();
    }

    private void appliquer(String statut, String heureRetour) {
        int r = service.changerStatut(session.getUserId(), statut, heureRetour);
        if (r == ArtisanService.OK) {
            rafraichir();
        } else {
            Toast.makeText(this, ArtisanMessages.get(this, r), Toast.LENGTH_LONG).show();
        }
    }

    // Relit le profil et met à jour le métier et le message de statut
    private void rafraichir() {
        Artisan a = service.getProfil(session.getUserId());
        if (a == null) return;

        String metier = new MetierDao(this).getNomMetierDeUtilisateur(session.getUserId());
        tvMetier.setText(metier != null ? metier : getString(R.string.role_artisan));

        int couleur = R.color.fx_text_secondary;
        String message;
        switch (a.getStatut()) {
            case Artisan.STATUT_DISPONIBLE:
                message = getString(R.string.status_available_msg);
                couleur = R.color.fx_primary;
                break;
            case Artisan.STATUT_EN_PAUSE:
                message = getString(R.string.status_pause_msg, a.getHeureRetour());
                break;
            case Artisan.STATUT_EN_INTERVENTION:
                message = getString(R.string.status_busy_msg);
                couleur = R.color.fx_primary;
                break;
            default:
                message = getString(R.string.status_offline_msg);
        }
        tvStatutMsg.setText(message);
        tvStatutMsg.setTextColor(ContextCompat.getColor(this, couleur));
    }

    // "Karim Mansour" -> "KM"
    private String initiales(String nom) {
        if (nom.isEmpty()) return "?";
        String[] mots = nom.split("\\s+");
        String ini = mots[0].substring(0, 1);
        if (mots.length > 1) ini += mots[1].substring(0, 1);
        return ini.toUpperCase();
    }

    private void messageBientot() {
        Toast.makeText(this, R.string.coming_soon, Toast.LENGTH_SHORT).show();
    }
}