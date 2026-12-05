package com.example.fixy.ui.client;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.Metier;
import com.example.fixy.model.User;
import com.example.fixy.service.ClientService;
import com.example.fixy.service.SosService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.ConseilUi;
import com.example.fixy.util.LocationHelper;
import com.example.fixy.util.SessionManager;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class SosActivity extends AppCompatActivity {

    private SosService service;
    private ClientService clientService;
    private SessionManager session;
    private LocationHelper locationHelper;

    private Spinner spMetier;
    private TextInputEditText etDescription, etAdresse;
    private TextView tvAdvice;
    private View btnSend;
    private boolean envoiEnCours = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_CLIENT.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_sos);

        service = new SosService(this);
        clientService = new ClientService(this);
        locationHelper = new LocationHelper(this);

        spMetier = findViewById(R.id.spMetier);
        etDescription = findViewById(R.id.etDescription);
        etAdresse = findViewById(R.id.etAdresse);
        tvAdvice = findViewById(R.id.tvAdvice);
        btnSend = findViewById(R.id.btnSendSos);

        List<Metier> metiers = new MetierDao(this).getTous();
        spMetier.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, metiers));

        // S8 : le conseil de sécurité change avec le métier choisi
        spMetier.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                majConseil();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        majConseil();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSend.setOnClickListener(v -> confirmer());
    }

    private void majConseil() {
        Metier m = (Metier) spMetier.getSelectedItem();
        tvAdvice.setText(ConseilUi.pour(this, m != null ? m.getNom() : null));
    }

    private void confirmer() {
        if (envoiEnCours) return;

        if (String.valueOf(etDescription.getText()).trim().length() < 5) {
            Toast.makeText(this, R.string.err_sos_desc, Toast.LENGTH_LONG).show();
            return;
        }
        if (String.valueOf(etAdresse.getText()).trim().isEmpty()) {
            Toast.makeText(this, R.string.err_sos_address, Toast.LENGTH_LONG).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_sos_title)
                .setMessage(R.string.dialog_sos_msg)
                .setPositiveButton(R.string.btn_confirm, (d, w) -> envoyer())
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void envoyer() {
        envoiEnCours = true;
        btnSend.setEnabled(false);

        final double[] sauvee = clientService.getPosition(session.getUserId());
        locationHelper.demander(new LocationHelper.Callback() {
            @Override
            public void onPosition(double lat, double lon) {
                clientService.enregistrerPosition(session.getUserId(), lat, lon);
                lancer(true, lat, lon);
            }

            @Override
            public void onEchec() {
                // Plan B : la dernière position connue
                if (sauvee != null) lancer(true, sauvee[0], sauvee[1]);
                else lancer(false, 0, 0);
            }
        });
    }

    private void lancer(boolean aPosition, double lat, double lon) {
        long metierId = 0;
        if (spMetier.getSelectedItem() != null) {
            metierId = ((Metier) spMetier.getSelectedItem()).getId();
        }

        long r = service.lancer(session.getUserId(), metierId,
                String.valueOf(etDescription.getText()),
                String.valueOf(etAdresse.getText()),
                aPosition, lat, lon);

        if (r > 0) {
            startActivity(new Intent(this, SosAttenteActivity.class)
                    .putExtra(SosAttenteActivity.EXTRA_DEMANDE_ID, r));
            finish();
        } else {
            envoiEnCours = false;
            btnSend.setEnabled(true);
            Toast.makeText(this, messageErreur((int) -r), Toast.LENGTH_LONG).show();
        }
    }

    private String messageErreur(int code) {
        switch (code) {
            case SosService.ERR_METIER:       return getString(R.string.err_metier);
            case SosService.ERR_DESCRIPTION:  return getString(R.string.err_sos_desc);
            case SosService.ERR_ADRESSE:      return getString(R.string.err_sos_address);
            case SosService.ERR_POSITION:     return getString(R.string.err_sos_position);
            case SosService.ERR_AUCUN:        return getString(R.string.err_sos_none);
            default:                          return getString(R.string.err_inconnue);
        }
    }
}