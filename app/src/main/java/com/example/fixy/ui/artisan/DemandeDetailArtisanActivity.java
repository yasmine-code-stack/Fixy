package com.example.fixy.ui.artisan;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.Demande;
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.DevisInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.DemandeService;
import com.example.fixy.ui.DemandeMessages;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.DistanceUtils;
import com.example.fixy.util.EtatUi;
import com.example.fixy.util.ImageUtils;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.UrgenceUi;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.util.Calendar;
import java.util.Locale;

public class DemandeDetailArtisanActivity extends AppCompatActivity {

    public static final String EXTRA_DEMANDE_ID = "demande_id";

    private DemandeService service;
    private SessionManager session;
    private DemandeInfo demande;
    private long demandeId;
    private String datePropose;

    private TextInputEditText etPrix, etDuree, etMessage;
    private MaterialButton btnDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_ARTISAN.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        service = new DemandeService(this);
        demandeId = getIntent().getLongExtra(EXTRA_DEMANDE_ID, 0);
        demande = service.getDetailArtisan(session.getUserId(), demandeId);
        if (demande == null) {
            finish();
            return;
        }

        setContentView(R.layout.activity_demande_detail);

        etPrix = findViewById(R.id.etPrix);
        etDuree = findViewById(R.id.etDuree);
        etMessage = findViewById(R.id.etMessage);
        btnDate = findViewById(R.id.btnDate);

        // A4 : description, photo, urgence
        ((TextView) findViewById(R.id.tvTitre)).setText(demande.metier);

        TextView tvUrgence = findViewById(R.id.tvUrgence);
        tvUrgence.setText(getString(R.string.urgency_value,
                UrgenceUi.libelle(this, demande.urgence)));
        tvUrgence.setTextColor(ContextCompat.getColor(this, UrgenceUi.couleur(demande.urgence)));

        ((TextView) findViewById(R.id.tvClient)).setText(
                getString(R.string.request_client, demande.clientNom));
        ((TextView) findViewById(R.id.tvAdresse)).setText(demande.adresse);
        ((TextView) findViewById(R.id.tvDistance)).setText(demande.distanceKm >= 0
                ? DistanceUtils.formater(this, demande.distanceKm)
                : getString(R.string.distance_unknown));
        ((TextView) findViewById(R.id.tvDescription)).setText(demande.description);

        afficherPhoto();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnDate.setOnClickListener(v -> choisirDate());
        findViewById(R.id.btnSendQuote).setOnClickListener(v -> envoyer());

        afficherDevis();
    }

    private void afficherPhoto() {
        if (demande.photoChemin == null || !new File(demande.photoChemin).exists()) return;
        ImageView iv = findViewById(R.id.ivPhoto);
        iv.setVisibility(View.VISIBLE);
        ImageUtils.afficher(iv, demande.photoChemin, 2);
        iv.setOnClickListener(v -> {
            ImageView grande = new ImageView(this);
            grande.setAdjustViewBounds(true);
            ImageUtils.afficher(grande, demande.photoChemin, 1);
            new AlertDialog.Builder(this).setView(grande).show();
        });
    }

    // Affiche soit le devis déjà envoyé, soit le formulaire, soit « demande fermée »
    private void afficherDevis() {
        View layoutSent = findViewById(R.id.layoutSent);
        View layoutForm = findViewById(R.id.layoutForm);
        View tvClosed = findViewById(R.id.tvClosed);

        DevisInfo mon = service.getMonDevis(session.getUserId(), demandeId);

        if (mon != null) {
            layoutForm.setVisibility(View.GONE);
            tvClosed.setVisibility(View.GONE);
            layoutSent.setVisibility(View.VISIBLE);

            ((TextView) findViewById(R.id.tvSentSummary)).setText(getString(
                    R.string.quote_summary,
                    com.example.fixy.util.TexteUtils.nombre(mon.prix), mon.duree, mon.datePropose));

            TextView tvMsg = findViewById(R.id.tvSentMessage);
            if (mon.message == null || mon.message.isEmpty()) {
                tvMsg.setVisibility(View.GONE);
            } else {
                tvMsg.setVisibility(View.VISIBLE);
                tvMsg.setText(mon.message);
            }

            TextView tvStatus = findViewById(R.id.tvSentStatus);
            tvStatus.setText(EtatUi.devis(this, mon.etat));
            tvStatus.setTextColor(ContextCompat.getColor(this, EtatUi.couleurDevis(mon.etat)));
            return;
        }

        layoutSent.setVisibility(View.GONE);
        boolean ouverte = Demande.ETAT_ENVOYEE.equals(demande.etat)
                || Demande.ETAT_DEVIS_RECUS.equals(demande.etat);
        layoutForm.setVisibility(ouverte ? View.VISIBLE : View.GONE);
        tvClosed.setVisibility(ouverte ? View.GONE : View.VISIBLE);
    }

    private void choisirDate() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this, (view, annee, mois, jour) -> {
            datePropose = String.format(Locale.US, "%04d-%02d-%02d", annee, mois + 1, jour);
            btnDate.setText(getString(R.string.label_date_possible, datePropose));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void envoyer() {
        int r = service.envoyerDevis(
                session.getUserId(), demandeId,
                String.valueOf(etPrix.getText()),
                String.valueOf(etDuree.getText()),
                datePropose,
                String.valueOf(etMessage.getText()));

        if (r == DemandeService.OK) {
            Toast.makeText(this, R.string.msg_quote_sent, Toast.LENGTH_LONG).show();
            demande = service.getDetailArtisan(session.getUserId(), demandeId);
            afficherDevis();
        } else {
            Toast.makeText(this, DemandeMessages.get(this, r), Toast.LENGTH_LONG).show();
        }
    }
}