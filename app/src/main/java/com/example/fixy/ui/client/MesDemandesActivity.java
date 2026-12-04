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
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.SuiviService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.EtatUi;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.UrgenceUi;

import java.util.List;

public class MesDemandesActivity extends AppCompatActivity {

    private SuiviService service;
    private SessionManager session;
    private LinearLayout container;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_CLIENT.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);

        service = new SuiviService(this);
        container = findViewById(R.id.container);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText(R.string.my_requests_empty);

        ((TextView) findViewById(R.id.tvTitle)).setText(R.string.my_requests_title);
        ((TextView) findViewById(R.id.tvDesc)).setText(R.string.my_requests_desc);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    // On recharge à chaque retour : l'état d'une demande a pu changer
    @Override
    protected void onResume() {
        super.onResume();
        if (service != null) charger();
    }

    private void charger() {
        container.removeAllViews();
        List<DemandeInfo> liste = service.getDemandesClient(session.getUserId());

        for (DemandeInfo d : liste) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_demande, container, false);

            ((TextView) item.findViewById(R.id.tvTitre)).setText(d.metier);

            TextView tvUrgence = item.findViewById(R.id.tvUrgence);
            tvUrgence.setText(UrgenceUi.libelle(this, d.urgence));
            tvUrgence.setTextColor(ContextCompat.getColor(this, UrgenceUi.couleur(d.urgence)));

            ((TextView) item.findViewById(R.id.tvDesc)).setText(d.description);

            String meta = getString(R.string.requests_quotes_count, d.nbDevis);
            if (d.date != null && d.date.length() >= 10) meta += " · " + d.date.substring(0, 10);
            ((TextView) item.findViewById(R.id.tvMeta)).setText(meta);

            TextView tvEtat = item.findViewById(R.id.tvEtat);
            tvEtat.setText(EtatUi.demande(this, d.etat));
            tvEtat.setTextColor(ContextCompat.getColor(this, EtatUi.couleurDemande(d.etat)));

            final long demandeId = d.id;
            item.setOnClickListener(v -> startActivity(
                    new Intent(this, DemandeClientActivity.class)
                            .putExtra(DemandeClientActivity.EXTRA_DEMANDE_ID, demandeId)));

            container.addView(item);
        }
        tvEmpty.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
    }
}