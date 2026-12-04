package com.example.fixy.ui.client;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.ArtisanInfo;
import com.example.fixy.model.PhotoRealisation;
import com.example.fixy.model.User;
import com.example.fixy.service.ArtisanService;
import com.example.fixy.service.ClientService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.ImageUtils;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.StatutUi;
import com.example.fixy.util.TexteUtils;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import com.example.fixy.ui.AvisListeActivity;
public class ProfilArtisanClientActivity extends AppCompatActivity {

    public static final String EXTRA_ARTISAN_ID = "artisan_id";

    private ClientService clientService;
    private SessionManager session;
    private MaterialButton btnFavori;
    private long artisanId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_CLIENT.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        ArtisanService service = new ArtisanService(this);
        clientService = new ClientService(this);

        ArtisanInfo a = service.getInfo(getIntent().getLongExtra(EXTRA_ARTISAN_ID, 0));
        if (a == null) {            // artisan introuvable ou compte suspendu
            finish();
            return;
        }
        artisanId = a.artisanId;

        setContentView(R.layout.activity_artisan_detail);

        ((TextView) findViewById(R.id.tvInitiales)).setText(TexteUtils.initiales(a.nom));
        ((TextView) findViewById(R.id.tvNom)).setText(a.nom);
        ((TextView) findViewById(R.id.tvMetier)).setText(a.metier);

        // C3 : badge « Vérifié »
        TextView tvBadge = findViewById(R.id.tvBadge);
        tvBadge.setText(a.verifie ? R.string.badge_verified : R.string.badge_not_verified);
        tvBadge.setTextColor(ContextCompat.getColor(this,
                a.verifie ? R.color.fx_primary : R.color.fx_text_secondary));

        // C4 : statut de l'artisan
        TextView tvStatut = findViewById(R.id.tvStatut);
        tvStatut.setText(StatutUi.libelle(this, a.statut, a.heureRetour));
        tvStatut.setTextColor(ContextCompat.getColor(this, StatutUi.couleur(a.statut)));

        ((TextView) findViewById(R.id.tvTarif)).setText(a.tarif > 0
                ? getString(R.string.value_tarif, TexteUtils.nombre(a.tarif)) : "—");
        ((TextView) findViewById(R.id.tvScore)).setText(TexteUtils.nombre(a.score));
        ((TextView) findViewById(R.id.tvDescription)).setText(
                a.description == null || a.description.isEmpty()
                        ? getString(R.string.no_description) : a.description);
        ((TextView) findViewById(R.id.tvZone)).setText(
                a.zone == null || a.zone.isEmpty() ? "—" : a.zone);

        afficherPhotos(service.getPhotos(a.artisanId));

        // C16 : favori
        btnFavori = findViewById(R.id.btnFavori);
        majBoutonFavori(clientService.estFavori(session.getUserId(), artisanId));
        btnFavori.setOnClickListener(v ->
                majBoutonFavori(clientService.basculerFavori(session.getUserId(), artisanId)));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        // Branché au Sprint 4 (demandes et devis)
        findViewById(R.id.btnReviews).setOnClickListener(v -> startActivity(
                new Intent(this, AvisListeActivity.class)
                        .putExtra(AvisListeActivity.EXTRA_ARTISAN_ID, artisanId)));
        // « Demander un devis » ouvre une nouvelle demande, avec le métier de cet artisan
        final String metierNom = a.metier;
        findViewById(R.id.btnRequest).setOnClickListener(v ->
                startActivity(new Intent(this, NouvelleDemandeActivity.class)
                        .putExtra(NouvelleDemandeActivity.EXTRA_METIER_NOM, metierNom)));
    }

    private void majBoutonFavori(boolean favori) {
        btnFavori.setText(favori ? R.string.btn_unfavorite : R.string.btn_favorite);
    }

    private void afficherPhotos(List<PhotoRealisation> photos) {
        LinearLayout container = findViewById(R.id.containerPhotos);
        findViewById(R.id.tvNoPhotos).setVisibility(photos.isEmpty() ? View.VISIBLE : View.GONE);

        float densite = getResources().getDisplayMetrics().density;
        int taille = (int) (110 * densite);
        int marge = (int) (8 * densite);

        for (PhotoRealisation p : photos) {
            ImageView vue = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(taille, taille);
            lp.setMarginEnd(marge);
            vue.setLayoutParams(lp);
            vue.setScaleType(ImageView.ScaleType.CENTER_CROP);
            ImageUtils.afficher(vue, p.chemin, 4);
            vue.setOnClickListener(v -> agrandir(p));
            container.addView(vue);
        }
    }

    // Photo en grand
    private void agrandir(PhotoRealisation p) {
        ImageView grande = new ImageView(this);
        grande.setAdjustViewBounds(true);
        ImageUtils.afficher(grande, p.chemin, 1);
        new AlertDialog.Builder(this).setView(grande).show();
    }
}