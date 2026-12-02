package com.example.fixy.ui.client;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.ArtisanInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.ArtisanService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.StatutUi;
import com.example.fixy.util.TexteUtils;

import java.util.List;

public class ArtisansListeActivity extends AppCompatActivity {

    public static final String EXTRA_METIER_ID = "metier_id";
    public static final String EXTRA_TITRE = "titre";

    private ArtisanService service;
    private LinearLayout container;
    private TextView tvEmpty;
    private long metierId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_CLIENT.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);   // même mise en page de liste

        service = new ArtisanService(this);
        container = findViewById(R.id.container);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText(R.string.artisans_empty);

        metierId = getIntent().getLongExtra(EXTRA_METIER_ID, 0);
        String titre = getIntent().getStringExtra(EXTRA_TITRE);

        ((TextView) findViewById(R.id.tvTitle)).setText(
                titre != null ? titre : getString(R.string.section_artisans));
        ((TextView) findViewById(R.id.tvDesc)).setText(R.string.desc_artisans);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    // On recharge à chaque retour : le statut d'un artisan a pu changer
    @Override
    protected void onResume() {
        super.onResume();
        if (service != null) charger();
    }

    private void charger() {
        container.removeAllViews();
        List<ArtisanInfo> liste = service.getListe(metierId);

        for (ArtisanInfo a : liste) {
            View item = LayoutInflater.from(this)
                    .inflate(R.layout.item_artisan, container, false);

            ((TextView) item.findViewById(R.id.tvInitiales)).setText(TexteUtils.initiales(a.nom));
            ((TextView) item.findViewById(R.id.tvNom)).setText(a.verifie ? a.nom + " ✓" : a.nom);

            String tarif = a.tarif > 0
                    ? getString(R.string.value_tarif, TexteUtils.nombre(a.tarif)) : "—";
            ((TextView) item.findViewById(R.id.tvSous)).setText(
                    a.metier + " · " + tarif + " · "
                            + getString(R.string.score_value, TexteUtils.nombre(a.score)));

            TextView tvStatut = item.findViewById(R.id.tvStatut);
            tvStatut.setText(StatutUi.libelle(this, a.statut, a.heureRetour));
            tvStatut.setTextColor(ContextCompat.getColor(this, StatutUi.couleur(a.statut)));

            item.setOnClickListener(v -> startActivity(
                    new Intent(this, ProfilArtisanClientActivity.class)
                            .putExtra(ProfilArtisanClientActivity.EXTRA_ARTISAN_ID, a.artisanId)));

            container.addView(item);
        }
        tvEmpty.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
    }
}