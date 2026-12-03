package com.example.fixy.ui.client;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.ArtisanInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.ArtisanService;
import com.example.fixy.service.ClientService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.DistanceUtils;
import com.example.fixy.util.LocationHelper;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.StatutUi;
import com.example.fixy.util.TexteUtils;

import java.util.List;

public class ArtisansListeActivity extends AppCompatActivity {

    public static final String EXTRA_METIER_ID = "metier_id";
    public static final String EXTRA_TITRE = "titre";
    public static final String EXTRA_FAVORIS = "favoris";

    private ArtisanService service;
    private ClientService clientService;
    private SessionManager session;
    private LocationHelper locationHelper;
    private LinearLayout container;
    private TextView tvEmpty, tvDesc;
    private long metierId;
    private boolean modeFavoris;
    private boolean positionDemandee = false;
    private double[] positionClient;     // {latitude, longitude} ou null

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_CLIENT.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);   // même mise en page de liste

        service = new ArtisanService(this);
        clientService = new ClientService(this);
        locationHelper = new LocationHelper(this);

        container = findViewById(R.id.container);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvDesc = findViewById(R.id.tvDesc);

        metierId = getIntent().getLongExtra(EXTRA_METIER_ID, 0);
        modeFavoris = getIntent().getBooleanExtra(EXTRA_FAVORIS, false);
        String titre = getIntent().getStringExtra(EXTRA_TITRE);

        ((TextView) findViewById(R.id.tvTitle)).setText(
                titre != null ? titre : getString(R.string.section_artisans));
        tvEmpty.setText(modeFavoris ? R.string.favorites_empty : R.string.artisans_empty);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Dernière position connue du client (enregistrée dans la base)
        positionClient = clientService.getPosition(session.getUserId());
    }

    // On recharge à chaque retour : un statut ou un favori a pu changer
    @Override
    protected void onResume() {
        super.onResume();
        if (service == null) return;
        charger();

        // Position actuelle demandée une seule fois par ouverture de l'écran
        if (!positionDemandee) {
            positionDemandee = true;
            locationHelper.demander(new LocationHelper.Callback() {
                @Override
                public void onPosition(double latitude, double longitude) {
                    clientService.enregistrerPosition(session.getUserId(), latitude, longitude);
                    positionClient = new double[]{latitude, longitude};
                    charger();
                }

                @Override
                public void onEchec() {
                    if (positionClient == null) {
                        Toast.makeText(ArtisansListeActivity.this,
                                R.string.err_location, Toast.LENGTH_LONG).show();
                    }
                }
            });
        }
    }

    private void charger() {
        container.removeAllViews();

        List<ArtisanInfo> liste = modeFavoris
                ? clientService.getFavoris(session.getUserId())
                : service.getListe(metierId);

        // S1 + C2 : calcul des distances et tri du plus proche au plus loin
        DistanceUtils.trier(liste, positionClient);
        tvDesc.setText(positionClient != null
                ? R.string.desc_artisans_sorted : R.string.desc_artisans);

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

            // Statut, puis distance
            String ligne = StatutUi.libelle(this, a.statut, a.heureRetour);
            if (a.distanceKm >= 0) {
                ligne += " · " + DistanceUtils.formater(this, a.distanceKm);
            } else if (positionClient != null) {
                ligne += " · " + getString(R.string.distance_unknown);
            }
            TextView tvStatut = item.findViewById(R.id.tvStatut);
            tvStatut.setText(ligne);
            tvStatut.setTextColor(ContextCompat.getColor(this, StatutUi.couleur(a.statut)));

            item.setOnClickListener(v -> startActivity(
                    new Intent(this, ProfilArtisanClientActivity.class)
                            .putExtra(ProfilArtisanClientActivity.EXTRA_ARTISAN_ID, a.artisanId)));

            container.addView(item);
        }
        tvEmpty.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
    }
}