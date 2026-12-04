package com.example.fixy.ui.client;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.example.fixy.R;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.Demande;
import com.example.fixy.model.Metier;
import com.example.fixy.model.User;
import com.example.fixy.service.ClientService;
import com.example.fixy.service.DemandeService;
import com.example.fixy.ui.DemandeMessages;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.ImageUtils;
import com.example.fixy.util.LocationHelper;
import com.example.fixy.util.SessionManager;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class NouvelleDemandeActivity extends AppCompatActivity {

    public static final String EXTRA_METIER_NOM = "metier_nom";

    private DemandeService service;
    private SessionManager session;
    private LocationHelper locationHelper;

    private Spinner spMetier;
    private TextInputEditText etDescription, etAdresse;
    private TextView tvPosition;
    private RadioGroup rgUrgence;
    private ImageView ivPhoto;
    private View btnRemovePhoto;

    private String photoChemin;
    private boolean aPosition;
    private double latitude, longitude;
    private boolean envoyee = false;

    private File fichierCamera;
    private Uri uriCamera;

    // Photo depuis la galerie
    private final ActivityResultLauncher<String> choisirPhoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) traiterPhoto(uri);
            });

    // Photo depuis l'appareil photo
    private final ActivityResultLauncher<Uri> prendrePhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), succes -> {
                if (Boolean.TRUE.equals(succes) && uriCamera != null) traiterPhoto(uriCamera);
                if (fichierCamera != null) {
                    fichierCamera.delete();
                    fichierCamera = null;
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_CLIENT.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_nouvelle_demande);

        service = new DemandeService(this);
        locationHelper = new LocationHelper(this);

        spMetier = findViewById(R.id.spMetier);
        etDescription = findViewById(R.id.etDescription);
        etAdresse = findViewById(R.id.etAdresse);
        tvPosition = findViewById(R.id.tvPosition);
        rgUrgence = findViewById(R.id.rgUrgence);
        ivPhoto = findViewById(R.id.ivPhoto);
        btnRemovePhoto = findViewById(R.id.btnRemovePhoto);

        // Liste des métiers, avec présélection si on vient du profil d'un artisan
        List<Metier> metiers = new MetierDao(this).getTous();
        spMetier.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, metiers));
        String metierNom = getIntent().getStringExtra(EXTRA_METIER_NOM);
        if (metierNom != null) {
            for (int i = 0; i < metiers.size(); i++) {
                if (metiers.get(i).getNom().equalsIgnoreCase(metierNom)) {
                    spMetier.setSelection(i);
                    break;
                }
            }
        }

        // Dernière position connue du client
        double[] pos = new ClientService(this).getPosition(session.getUserId());
        if (pos != null) {
            aPosition = true;
            latitude = pos[0];
            longitude = pos[1];
            tvPosition.setText(R.string.position_saved);
        } else {
            tvPosition.setText(R.string.position_unknown);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnLocate).setOnClickListener(v -> localiser());
        findViewById(R.id.btnGallery).setOnClickListener(v -> choisirPhoto.launch("image/*"));
        findViewById(R.id.btnCamera).setOnClickListener(v -> ouvrirCamera());
        btnRemovePhoto.setOnClickListener(v -> retirerPhoto());
        findViewById(R.id.btnSend).setOnClickListener(v -> envoyer());
    }

    // ---------- Position ----------
    private void localiser() {
        locationHelper.demander(new LocationHelper.Callback() {
            @Override
            public void onPosition(double lat, double lon) {
                aPosition = true;
                latitude = lat;
                longitude = lon;
                tvPosition.setText(R.string.position_saved);
                new ClientService(NouvelleDemandeActivity.this)
                        .enregistrerPosition(session.getUserId(), lat, lon);
            }

            @Override
            public void onEchec() {
                Toast.makeText(NouvelleDemandeActivity.this,
                        R.string.err_location, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------- Photo ----------
    private void ouvrirCamera() {
        try {
            File dossier = new File(getCacheDir(), "camera");
            dossier.mkdirs();
            fichierCamera = File.createTempFile("photo_", ".jpg", dossier);
            uriCamera = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", fichierCamera);
            prendrePhoto.launch(uriCamera);
        } catch (IOException | IllegalArgumentException e) {
            Toast.makeText(this, R.string.err_photo, Toast.LENGTH_LONG).show();
        }
    }

    private void traiterPhoto(Uri uri) {
        String chemin = ImageUtils.copierRedimensionner(this, uri, "demandes");
        if (chemin == null) {
            Toast.makeText(this, R.string.err_photo, Toast.LENGTH_LONG).show();
            return;
        }
        if (photoChemin != null) new File(photoChemin).delete();   // remplace l'ancienne
        photoChemin = chemin;
        afficherApercu();
    }

    private void retirerPhoto() {
        if (photoChemin != null) new File(photoChemin).delete();
        photoChemin = null;
        afficherApercu();
    }

    private void afficherApercu() {
        if (photoChemin != null) {
            ivPhoto.setVisibility(View.VISIBLE);
            btnRemovePhoto.setVisibility(View.VISIBLE);
            ImageUtils.afficher(ivPhoto, photoChemin, 2);
        } else {
            ivPhoto.setVisibility(View.GONE);
            btnRemovePhoto.setVisibility(View.GONE);
            ivPhoto.setImageDrawable(null);
        }
    }

    // ---------- Envoi ----------
    private String urgenceChoisie() {
        int id = rgUrgence.getCheckedRadioButtonId();
        if (id == R.id.rbCritical) return Demande.URGENCE_CRITIQUE;
        if (id == R.id.rbMedium) return Demande.URGENCE_MOYENNE;
        return Demande.URGENCE_FAIBLE;
    }

    private void envoyer() {
        long metierId = 0;
        if (spMetier.getSelectedItem() != null) {
            metierId = ((Metier) spMetier.getSelectedItem()).getId();
        }

        int r = service.creerDemande(
                session.getUserId(),
                metierId,
                String.valueOf(etDescription.getText()),
                String.valueOf(etAdresse.getText()),
                urgenceChoisie(),
                photoChemin,
                aPosition, latitude, longitude);

        if (r == DemandeService.OK) {
            envoyee = true;
            Toast.makeText(this, R.string.msg_request_sent, Toast.LENGTH_LONG).show();
            finish();
        } else {
            Toast.makeText(this, DemandeMessages.get(this, r), Toast.LENGTH_LONG).show();
        }
    }

    // Si on quitte sans envoyer, on supprime la photo copiée
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (!envoyee && !isChangingConfigurations() && photoChemin != null) {
            new File(photoChemin).delete();
        }
    }
}