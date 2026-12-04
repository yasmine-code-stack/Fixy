package com.example.fixy.ui.artisan;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.ArtisanService;
import com.example.fixy.service.DemandeService;
import com.example.fixy.ui.BaseHomeActivity;
import com.example.fixy.util.DistanceUtils;
import com.example.fixy.util.EtatUi;
import com.example.fixy.util.TexteUtils;
import com.example.fixy.util.UrgenceUi;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.List;
import java.util.Locale;

public class ArtisanHomeActivity extends BaseHomeActivity {

    private ArtisanService service;
    private DemandeService demandeService;
    private TextView tvStatutMsg, tvMetier, tvNoDemandes;
    private LinearLayout containerDemandes;

    @Override protected String roleAttendu() { return User.ROLE_ARTISAN; }
    @Override protected int titreRole() { return R.string.home_artisan; }
    @Override protected int layoutId() { return R.layout.activity_home_artisan; }

    @Override
    protected void onAccueilPret() {
        service = new ArtisanService(this);
        demandeService = new DemandeService(this);
        tvStatutMsg = findViewById(R.id.tvStatutMsg);
        tvMetier = findViewById(R.id.tvMetier);
        tvNoDemandes = findViewById(R.id.tvNoDemandes);
        containerDemandes = findViewById(R.id.containerDemandes);

        ((TextView) findViewById(R.id.tvInitiales)).setText(TexteUtils.initiales(session.getNom()));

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

    // Au retour d'un autre écran, on relit la base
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

        afficherDemandes();
    }

    // ---------- A4 : demandes reçues ----------
    private void afficherDemandes() {
        containerDemandes.removeAllViews();
        List<DemandeInfo> liste = demandeService.getDemandesArtisan(session.getUserId());

        if (liste.isEmpty()) {
            tvNoDemandes.setText(demandeService.profilArtisanComplet(session.getUserId())
                    ? R.string.empty_nearby_requests : R.string.err_need_profile_requests);
            tvNoDemandes.setVisibility(View.VISIBLE);
            return;
        }
        tvNoDemandes.setVisibility(View.GONE);

        for (DemandeInfo d : liste) {
            View item = LayoutInflater.from(this)
                    .inflate(R.layout.item_demande, containerDemandes, false);

            ((TextView) item.findViewById(R.id.tvTitre)).setText(d.metier);

            TextView tvUrgence = item.findViewById(R.id.tvUrgence);
            tvUrgence.setText(UrgenceUi.libelle(this, d.urgence));
            tvUrgence.setTextColor(ContextCompat.getColor(this, UrgenceUi.couleur(d.urgence)));

            ((TextView) item.findViewById(R.id.tvDesc)).setText(d.description);

            String meta = d.distanceKm >= 0
                    ? DistanceUtils.formater(this, d.distanceKm)
                    : getString(R.string.distance_unknown);
            if (d.photoChemin != null) meta += " · " + getString(R.string.photo_attached);
            if (d.date != null && d.date.length() >= 10) meta += " · " + d.date.substring(0, 10);
            ((TextView) item.findViewById(R.id.tvMeta)).setText(meta);

            TextView tvEtat = item.findViewById(R.id.tvEtat);
            if (d.monDevisEtat != null) {
                tvEtat.setText(getString(R.string.your_quote_status,
                        EtatUi.devis(this, d.monDevisEtat)));
                tvEtat.setTextColor(ContextCompat.getColor(this,
                        EtatUi.couleurDevis(d.monDevisEtat)));
            } else {
                tvEtat.setText(R.string.request_to_handle);
                tvEtat.setTextColor(ContextCompat.getColor(this, R.color.fx_primary));
            }

            final long demandeId = d.id;
            item.setOnClickListener(v -> startActivity(
                    new Intent(this, DemandeDetailArtisanActivity.class)
                            .putExtra(DemandeDetailArtisanActivity.EXTRA_DEMANDE_ID, demandeId)));

            containerDemandes.addView(item);
        }
    }

    private void messageBientot() {
        Toast.makeText(this, R.string.coming_soon, Toast.LENGTH_SHORT).show();
    }
}