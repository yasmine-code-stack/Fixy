package com.example.fixy.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.ReclamationInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.ConfianceService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.ui.ReclamationActivity;
import com.example.fixy.util.ReclamationUi;
import com.example.fixy.util.SessionManager;

import java.util.List;

public class ReclamationsAdminActivity extends AppCompatActivity {

    private ConfianceService service;
    private SessionManager session;
    private LinearLayout container;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_ADMIN.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);

        service = new ConfianceService(this);
        container = findViewById(R.id.container);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText(R.string.claims_empty);

        ((TextView) findViewById(R.id.tvTitle)).setText(R.string.admin_claims);
        ((TextView) findViewById(R.id.tvDesc)).setText(R.string.admin_claims_desc);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (service != null) charger();
    }

    private void charger() {
        container.removeAllViews();
        List<ReclamationInfo> liste = service.getToutes(session.getRole());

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
            item.setOnClickListener(v -> startActivity(
                    new Intent(this, ReclamationActivity.class)
                            .putExtra(ReclamationActivity.EXTRA_RECLAMATION_ID, id)));

            container.addView(item);
        }
        tvEmpty.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
    }
}