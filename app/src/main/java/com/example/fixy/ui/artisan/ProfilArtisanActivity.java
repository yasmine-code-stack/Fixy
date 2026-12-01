package com.example.fixy.ui.artisan;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.Metier;
import com.example.fixy.model.User;
import com.example.fixy.service.ArtisanService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.SessionManager;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class ProfilArtisanActivity extends AppCompatActivity {

    private ArtisanService service;
    private SessionManager session;
    private Spinner spMetier;
    private TextInputEditText etTarif, etZone, etDescription;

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
        spMetier = findViewById(R.id.spMetier);
        etTarif = findViewById(R.id.etTarif);
        etZone = findViewById(R.id.etZone);
        etDescription = findViewById(R.id.etDescription);

        List<Metier> metiers = new MetierDao(this).getTous();
        spMetier.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, metiers));

        // Remplir avec le profil actuel
        Artisan a = service.getProfil(session.getUserId());
        if (a != null) {
            for (int i = 0; i < metiers.size(); i++) {
                if (metiers.get(i).getId() == a.getMetierId()) {
                    spMetier.setSelection(i);
                    break;
                }
            }
            if (a.getTarifHoraire() > 0) etTarif.setText(String.valueOf(a.getTarifHoraire()));
            if (a.getZone() != null) etZone.setText(a.getZone());
            if (a.getDescription() != null) etDescription.setText(a.getDescription());
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> enregistrer());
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
}