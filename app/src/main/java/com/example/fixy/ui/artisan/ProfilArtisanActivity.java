package com.example.fixy.ui.artisan;

import android.net.Uri;
import android.os.Bundle;

import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.Metier;
import com.example.fixy.model.PhotoRealisation;
import com.example.fixy.model.User;
import com.example.fixy.service.ArtisanService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.ImageUtils;
import com.example.fixy.util.LocationHelper;
import com.example.fixy.util.SessionManager;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;
import android.content.Intent;
import com.example.fixy.ui.AvisListeActivity;

public class ProfilArtisanActivity extends AppCompatActivity {

    private ArtisanService service;

    private SessionManager session;
    private LocationHelper locationHelper;
    private long artisanId;
    private Spinner spMetier;
    private TextInputEditText etTarif, etZone, etDescription;
    private LinearLayout containerPhotos;
    private TextView tvNoPhotos, tvPosition;

    // Sélecteur de photo de la galerie
    private final ActivityResultLauncher<String> choisirPhoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) ajouterPhoto(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_ARTISAN.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_profil_artisan);

        service = new ArtisanService(this);
        locationHelper = new LocationHelper(this);
        spMetier = findViewById(R.id.spMetier);
        etTarif = findViewById(R.id.etTarif);
        etZone = findViewById(R.id.etZone);
        etDescription = findViewById(R.id.etDescription);
        containerPhotos = findViewById(R.id.containerPhotos);
        tvNoPhotos = findViewById(R.id.tvNoPhotos);
        tvPosition = findViewById(R.id.tvPosition);

        List<Metier> metiers = new MetierDao(this).getTous();
        spMetier.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, metiers));

        tvPosition.setText(R.string.position_unknown);
        Artisan a = service.getProfil(session.getUserId());
        if (a != null) {
            artisanId = a.getId();
            for (int i = 0; i < metiers.size(); i++) {
                if (metiers.get(i).getId() == a.getMetierId()) {
                    spMetier.setSelection(i);
                    break;
                }
            }
            if (a.getTarifHoraire() > 0) etTarif.setText(String.valueOf(a.getTarifHoraire()));
            if (a.getZone() != null) etZone.setText(a.getZone());
            if (a.getDescription() != null) etDescription.setText(a.getDescription());
            if (a.getLatitude() != 0 || a.getLongitude() != 0) {
                tvPosition.setText(R.string.position_saved);
            }
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> enregistrer());
        findViewById(R.id.btnAddPhoto).setOnClickListener(v -> choisirPhoto.launch("image/*"));
        findViewById(R.id.btnLocate).setOnClickListener(v -> localiser());
        findViewById(R.id.btnAvis).setOnClickListener(v -> startActivity(
                new Intent(this, AvisListeActivity.class)
                        .putExtra(AvisListeActivity.EXTRA_ARTISAN_ID, artisanId)));
        afficherPhotos();
    }

    private void enregistrer() {
        long metierId = 0;
        if (spMetier.getSelectedItem() != null) {
            metierId = ((Metier) spMetier.getSelectedItem()).getId();
        }

        int r = service.sauvegarderProfil(
                session.getUserId(),
                metierId,
                String.valueOf(etTarif.getText()),
                String.valueOf(etDescription.getText()),
                String.valueOf(etZone.getText()));

        if (r == ArtisanService.OK) {
            Toast.makeText(this, R.string.msg_profile_saved, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, ArtisanMessages.get(this, r), Toast.LENGTH_LONG).show();
        }
    }

    // ---------- Position GPS ----------
    private void localiser() {
        locationHelper.demander(new LocationHelper.Callback() {
            @Override
            public void onPosition(double latitude, double longitude) {
                service.enregistrerPosition(session.getUserId(), latitude, longitude);
                tvPosition.setText(R.string.position_saved);
                Toast.makeText(ProfilArtisanActivity.this,
                        R.string.position_saved, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onEchec() {
                Toast.makeText(ProfilArtisanActivity.this,
                        R.string.err_location, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------- Photos de réalisations ----------
    private void ajouterPhoto(Uri uri) {
        String chemin = ImageUtils.copierRedimensionner(this, uri, "realisations");
        if (chemin == null) {
            Toast.makeText(this, R.string.err_photo, Toast.LENGTH_LONG).show();
            return;
        }
        service.ajouterPhoto(artisanId, chemin);
        afficherPhotos();
    }

    private void afficherPhotos() {
        containerPhotos.removeAllViews();
        List<PhotoRealisation> photos = service.getPhotos(artisanId);
        tvNoPhotos.setVisibility(photos.isEmpty() ? View.VISIBLE : View.GONE);

        float densite = getResources().getDisplayMetrics().density;
        int taille = (int) (96 * densite);
        int marge = (int) (8 * densite);

        for (PhotoRealisation p : photos) {
            ImageView vue = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(taille, taille);
            lp.setMarginEnd(marge);
            vue.setLayoutParams(lp);
            vue.setScaleType(ImageView.ScaleType.CENTER_CROP);
            ImageUtils.afficher(vue, p.chemin, 4);
            vue.setOnClickListener(v -> confirmerSuppression(p));
            containerPhotos.addView(vue);
        }
    }

    private void confirmerSuppression(PhotoRealisation p) {
        new AlertDialog.Builder(this)
                .setMessage(R.string.dialog_delete_photo)
                .setPositiveButton(R.string.btn_delete, (d, w) -> {
                    service.supprimerPhoto(p.id);
                    afficherPhotos();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }
}