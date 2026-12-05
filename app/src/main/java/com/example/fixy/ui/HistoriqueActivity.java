package com.example.fixy.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.Demande;
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.FactureInfo;
import com.example.fixy.model.ReclamationInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.ConfianceService;
import com.example.fixy.service.HistoriqueService;
import com.example.fixy.service.SuiviService;
import com.example.fixy.ui.artisan.MissionArtisanActivity;
import com.example.fixy.ui.client.DemandeClientActivity;
import com.example.fixy.util.EtatUi;
import com.example.fixy.util.ReclamationUi;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.TexteUtils;
import com.example.fixy.util.UrgenceUi;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HistoriqueActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "mode";
    public static final String MODE_MISSIONS = "MISSIONS";
    public static final String MODE_FACTURES = "FACTURES";
    public static final String MODE_RECLAMATIONS = "RECLAMATIONS";

    private SuiviService suiviService;
    private HistoriqueService historique;
    private ConfianceService confiance;
    private SessionManager session;
    private String role;
    private String mode;
    private LinearLayout container;
    private TextView tvEmpty, tvDesc;
    private boolean pret = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        role = session.getRole();
        if (!session.estConnecte() || User.ROLE_ADMIN.equals(role)) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);

        suiviService = new SuiviService(this);
        historique = new HistoriqueService(this);
        confiance = new ConfianceService(this);

        container = findViewById(R.id.container);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvDesc = findViewById(R.id.tvDesc);

        mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) mode = MODE_MISSIONS;

        TextView tvTitle = findViewById(R.id.tvTitle);
        switch (mode) {
            case MODE_FACTURES:
                tvTitle.setText(R.string.history_invoices);
                tvEmpty.setText(R.string.invoices_empty);
                break;
            case MODE_RECLAMATIONS:
                tvTitle.setText(R.string.history_claims);
                tvDesc.setText(R.string.history_claims_desc);
                tvEmpty.setText(R.string.claims_empty);
                break;
            default:
                tvTitle.setText(R.string.history_missions);
                tvDesc.setText(R.string.history_missions_desc);
                tvEmpty.setText(R.string.missions_history_empty);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        pret = true;
    }

    // On relit à chaque retour : un état ou un montant a pu changer
    @Override
    protected void onResume() {
        super.onResume();
        if (pret) charger();
    }

    private void charger() {
        container.removeAllViews();
        int n;
        switch (mode) {
            case MODE_FACTURES:     n = chargerFactures(); break;
            case MODE_RECLAMATIONS: n = chargerReclamations(); break;
            default:                n = chargerMissions();
        }
        tvEmpty.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
    }

    private boolean estClient() {
        return User.ROLE_CLIENT.equals(role);
    }

    // Ouvre le détail de la demande selon le rôle
    private void ouvrirDemande(long demandeId) {
        if (estClient()) {
            startActivity(new Intent(this, DemandeClientActivity.class)
                    .putExtra(DemandeClientActivity.EXTRA_DEMANDE_ID, demandeId));
        } else {
            startActivity(new Intent(this, MissionArtisanActivity.class)
                    .putExtra(MissionArtisanActivity.EXTRA_DEMANDE_ID, demandeId));
        }
    }

    // ---------- Missions ----------
    private int chargerMissions() {
        List<DemandeInfo> liste = new ArrayList<>();
        if (estClient()) {
            for (DemandeInfo d : suiviService.getDemandesClient(session.getUserId())) {
                if (Demande.ETAT_ACCEPTEE.equals(d.etat) || Demande.ETAT_EN_COURS.equals(d.etat)
                        || Demande.ETAT_TERMINEE.equals(d.etat)) {
                    liste.add(d);
                }
            }
        } else {
            liste = suiviService.getMissionsArtisan(session.getUserId());
        }

        for (DemandeInfo d : liste) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_demande, container, false);

            ((TextView) item.findViewById(R.id.tvTitre)).setText(d.metier);

            TextView tvUrgence = item.findViewById(R.id.tvUrgence);
            tvUrgence.setText(UrgenceUi.libelle(this, d.urgence));
            tvUrgence.setTextColor(ContextCompat.getColor(this, UrgenceUi.couleur(d.urgence)));

            ((TextView) item.findViewById(R.id.tvDesc)).setText(d.description);

            String date = d.date != null && d.date.length() >= 10 ? d.date.substring(0, 10) : "";
            ((TextView) item.findViewById(R.id.tvMeta)).setText(estClient()
                    ? date + " · " + d.adresse
                    : getString(R.string.request_client, d.clientNom) + " · " + d.adresse);

            TextView tvEtat = item.findViewById(R.id.tvEtat);
            tvEtat.setText(EtatUi.demande(this, d.etat));
            tvEtat.setTextColor(ContextCompat.getColor(this, EtatUi.couleurDemande(d.etat)));

            final long id = d.id;
            item.setOnClickListener(v -> ouvrirDemande(id));
            container.addView(item);
        }
        return liste.size();
    }

    // ---------- Factures et revenus ----------
    private int chargerFactures() {
        long uid = session.getUserId();
        List<FactureInfo> liste = estClient()
                ? historique.getFacturesClient(uid) : historique.getFacturesArtisan(uid);

        if (estClient()) {
            double total = 0;
            for (FactureInfo f : liste) total += f.prix;
            tvDesc.setText(getString(R.string.invoices_total_client,
                    TexteUtils.nombre(total), liste.size()));
        } else {
            double[] r = historique.getRevenus(uid);     // {mois, nombre, total}
            tvDesc.setText(getString(R.string.invoices_total_artisan,
                    TexteUtils.nombre(r[2]), TexteUtils.nombre(r[0])));
        }

        for (FactureInfo f : liste) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_admin, container, false);

            ((TextView) item.findViewById(R.id.tvTitre)).setText(getString(R.string.invoice_line,
                    String.format(Locale.US, "%05d", f.id), TexteUtils.nombre(f.prix)));
            ((TextView) item.findViewById(R.id.tvSous)).setText(
                    getString(R.string.invoice_with, f.metier, f.autreNom));
            ((TextView) item.findViewById(R.id.tvEtat)).setText(
                    f.date != null && f.date.length() >= 10 ? f.date.substring(0, 10) : "");
            item.findViewById(R.id.btnAction).setVisibility(View.GONE);

            final long demandeId = f.demandeId;
            item.setOnClickListener(v -> ouvrirDemande(demandeId));
            container.addView(item);
        }
        return liste.size();
    }

    // ---------- Réclamations ----------
    private int chargerReclamations() {
        List<ReclamationInfo> liste =
                confiance.getHistoriqueReclamations(session.getUserId(), role);

        for (ReclamationInfo r : liste) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_demande, container, false);

            ((TextView) item.findViewById(R.id.tvTitre)).setText(r.clientNom + " → " + r.artisanNom);
            ((TextView) item.findViewById(R.id.tvUrgence)).setText(ReclamationUi.type(this, r.type));
            ((TextView) item.findViewById(R.id.tvDesc)).setText(r.description);

            String date = r.date != null && r.date.length() >= 10 ? r.date.substring(0, 10) : "";
            ((TextView) item.findViewById(R.id.tvMeta)).setText(r.metier + " · " + date);

            TextView tvEtat = item.findViewById(R.id.tvEtat);
            tvEtat.setText(ReclamationUi.etat(this, r.etat));
            tvEtat.setTextColor(ContextCompat.getColor(this, ReclamationUi.couleurEtat(r.etat)));

            final long id = r.id;
            item.setOnClickListener(v -> startActivity(new Intent(this, ReclamationActivity.class)
                    .putExtra(ReclamationActivity.EXTRA_RECLAMATION_ID, id)));
            container.addView(item);
        }
        return liste.size();
    }
}