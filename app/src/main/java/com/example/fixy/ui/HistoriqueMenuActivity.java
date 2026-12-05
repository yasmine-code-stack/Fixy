package com.example.fixy.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.model.User;
import com.example.fixy.ui.client.MesDemandesActivity;
import com.example.fixy.util.SessionManager;

public class HistoriqueMenuActivity extends AppCompatActivity {

    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        String role = session.getRole();
        if (!session.estConnecte() || User.ROLE_ADMIN.equals(role)) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);   // même mise en page de liste

        ((TextView) findViewById(R.id.tvTitle)).setText(R.string.history_title);
        ((TextView) findViewById(R.id.tvDesc)).setText(R.string.history_desc);
        findViewById(R.id.tvEmpty).setVisibility(View.GONE);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        container = findViewById(R.id.container);

        if (User.ROLE_CLIENT.equals(role)) {
            ajouter(R.string.history_requests, R.string.history_requests_desc,
                    new Intent(this, MesDemandesActivity.class));
        }
        ajouter(R.string.history_missions, R.string.history_missions_desc,
                historique(HistoriqueActivity.MODE_MISSIONS));
        ajouter(R.string.history_invoices, R.string.history_invoices_desc,
                historique(HistoriqueActivity.MODE_FACTURES));
        ajouter(R.string.history_claims, R.string.history_claims_desc,
                historique(HistoriqueActivity.MODE_RECLAMATIONS));
    }

    private Intent historique(String mode) {
        return new Intent(this, HistoriqueActivity.class)
                .putExtra(HistoriqueActivity.EXTRA_MODE, mode);
    }

    private void ajouter(int titre, int description, Intent intent) {
        View item = LayoutInflater.from(this).inflate(R.layout.item_admin, container, false);
        ((TextView) item.findViewById(R.id.tvTitre)).setText(titre);
        ((TextView) item.findViewById(R.id.tvSous)).setText(description);
        item.findViewById(R.id.tvEtat).setVisibility(View.GONE);
        item.findViewById(R.id.btnAction).setVisibility(View.GONE);
        item.setOnClickListener(v -> startActivity(intent));
        container.addView(item);
    }
}