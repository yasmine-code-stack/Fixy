package com.example.fixy.ui.artisan;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.ReclamationInfo;
import com.example.fixy.model.SuiviInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.ConfianceService;
import com.example.fixy.service.SuiviService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.ui.ReclamationActivity;
import com.example.fixy.util.EtapeUi;
import com.example.fixy.util.ImageUtils;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.TexteUtils;
import com.example.fixy.util.UrgenceUi;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.util.Locale;

public class MissionArtisanActivity extends AppCompatActivity {

    public static final String EXTRA_DEMANDE_ID = "demande_id";

    private SuiviService service;
    private ConfianceService confiance;
    private SessionManager session;
    private long demandeId;
    private MaterialButton btnStep;
    private boolean pret = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_ARTISAN.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        service = new SuiviService(this);
        confiance = new ConfianceService(this);
        demandeId = getIntent().getLongExtra(EXTRA_DEMANDE_ID, 0);
        DemandeInfo d = service.getMissionArtisan(session.getUserId(), demandeId);
        if (d == null) {
            finish();
            return;
        }

        setContentView(R.layout.activity_mission_artisan);
        btnStep = findViewById(R.id.btnStep);

        ((TextView) findViewById(R.id.tvTitre)).setText(
                getString(R.string.mission_title) + " · " + d.metier);

        TextView tvUrgence = findViewById(R.id.tvUrgence);
        tvUrgence.setText(getString(R.string.urgency_value, UrgenceUi.libelle(this, d.urgence)));
        tvUrgence.setTextColor(ContextCompat.getColor(this, UrgenceUi.couleur(d.urgence)));

        ((TextView) findViewById(R.id.tvClient)).setText(
                getString(R.string.request_client, d.clientNom));
        ((TextView) findViewById(R.id.tvAdresse)).setText(d.adresse);
        ((TextView) findViewById(R.id.tvDescription)).setText(d.description);

        if (d.photoChemin != null && new File(d.photoChemin).exists()) {
            ImageView iv = findViewById(R.id.ivPhoto);
            iv.setVisibility(View.VISIBLE);
            ImageUtils.afficher(iv, d.photoChemin, 2);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnStep.setOnClickListener(v -> avancer());
        findViewById(R.id.btnClaim).setOnClickListener(v -> ouvrirReclamation());
        // A12 : discuter avec le client
        final long clientUserId = d.clientUserId;
        final String clientNom = d.clientNom;
        findViewById(R.id.btnChat).setOnClickListener(v -> startActivity(
                new Intent(this, com.example.fixy.ui.ChatActivity.class)
                        .putExtra(com.example.fixy.ui.ChatActivity.EXTRA_AUTRE_ID, clientUserId)
                        .putExtra(com.example.fixy.ui.ChatActivity.EXTRA_AUTRE_NOM, clientNom)));

        pret = true;
        afficher();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pret) afficher();
    }

    private void afficher() {
        SuiviInfo s = service.getSuivi(demandeId);
        if (s == null) {
            finish();
            return;
        }

        ((TextView) findViewById(R.id.tvQuote)).setText(
                getString(R.string.mission_quote, TexteUtils.nombre(s.prix)));

        ((TextView) findViewById(R.id.tvStep)).setText(s.etape == null
                ? getString(R.string.step_not_started)
                : getString(R.string.follow_step, getString(EtapeUi.libelle(s.etape))));

        int bouton = EtapeUi.boutonSuivant(s.etape);
        if (bouton == 0) {
            btnStep.setVisibility(View.GONE);       // mission terminée
        } else {
            btnStep.setVisibility(View.VISIBLE);
            btnStep.setText(bouton);
        }

        View facture = findViewById(R.id.layoutFacture);
        if (s.aFacture) {
            facture.setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.tvInvoiceNumber)).setText(getString(
                    R.string.invoice_number, String.format(Locale.US, "%05d", s.factureId)));
            ((TextView) findViewById(R.id.tvInvoiceAmount)).setText(getString(
                    R.string.invoice_amount, TexteUtils.nombre(s.facturePrix)));
            ((TextView) findViewById(R.id.tvInvoiceDate)).setText(getString(
                    R.string.invoice_date,
                    s.factureDate != null && s.factureDate.length() >= 10
                            ? s.factureDate.substring(0, 10) : s.factureDate));
        } else {
            facture.setVisibility(View.GONE);
        }

        // Une réclamation du client sur cette mission ?
        ReclamationInfo rec = confiance.getReclamationDemande(
                session.getUserId(), session.getRole(), demandeId);
        findViewById(R.id.btnClaim).setVisibility(rec != null ? View.VISIBLE : View.GONE);
    }

    private void avancer() {
        SuiviInfo avant = service.getSuivi(demandeId);
        boolean derniere = avant != null && "EN_COURS".equals(avant.etape);

        int r = service.avancer(session.getUserId(), demandeId);
        if (r == SuiviService.OK) {
            Toast.makeText(this,
                    derniere ? R.string.msg_mission_done : R.string.msg_step_updated,
                    Toast.LENGTH_SHORT).show();
        } else if (r == SuiviService.ERR_OCCUPE) {
            Toast.makeText(this, R.string.err_mission_busy, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, R.string.err_inconnue, Toast.LENGTH_LONG).show();
        }
        afficher();
    }

    private void ouvrirReclamation() {
        ReclamationInfo rec = confiance.getReclamationDemande(
                session.getUserId(), session.getRole(), demandeId);
        if (rec == null) return;
        startActivity(new Intent(this, ReclamationActivity.class)
                .putExtra(ReclamationActivity.EXTRA_RECLAMATION_ID, rec.id));
    }
}