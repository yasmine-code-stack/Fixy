package com.example.fixy.ui.admin;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.StatsInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.StatsService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.TexteUtils;

import java.util.Locale;

public class StatsAdminActivity extends AppCompatActivity {

    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_ADMIN.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);

        ((TextView) findViewById(R.id.tvTitle)).setText(R.string.stats_title);
        ((TextView) findViewById(R.id.tvDesc)).setText(R.string.stats_desc);
        findViewById(R.id.tvEmpty).setVisibility(View.GONE);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        container = findViewById(R.id.container);
    }

    // Les chiffres sont recalculés à chaque retour sur l'écran
    @Override
    protected void onResume() {
        super.onResume();
        if (container != null) afficher();
    }

    private void afficher() {
        container.removeAllViews();
        StatsInfo s = new StatsService(this).lire();

        section(R.string.stats_section_users);
        ligne(R.string.stats_clients, String.valueOf(s.clients));
        ligne(R.string.stats_artisans, String.valueOf(s.artisans));
        ligne(R.string.stats_verified, String.valueOf(s.artisansVerifies));
        ligne(R.string.stats_suspended, String.valueOf(s.suspendus));

        section(R.string.stats_section_requests);
        ligne(R.string.stats_requests_total, String.valueOf(s.demandes));
        ligne(R.string.stats_requests_open, String.valueOf(s.demandesOuvertes));
        ligne(R.string.stats_requests_done, String.valueOf(s.demandesTerminees));
        ligne(R.string.stats_requests_cancelled, String.valueOf(s.demandesAnnulees));
        ligne(R.string.stats_sos, String.valueOf(s.sos));

        section(R.string.stats_section_missions);
        ligne(R.string.stats_missions_total, String.valueOf(s.missions));
        ligne(R.string.stats_missions_done, String.valueOf(s.missionsTerminees));
        ligne(R.string.stats_revenue_total,
                getString(R.string.revenue_value, TexteUtils.nombre(s.chiffreAffaires)));

        section(R.string.stats_section_trust);
        ligne(R.string.stats_reviews, String.valueOf(s.avis));
        ligne(R.string.stats_average, s.avis == 0
                ? "—" : String.format(Locale.US, "%.1f/5", s.noteMoyenne));
        ligne(R.string.stats_claims_total, String.valueOf(s.reclamations));
        ligne(R.string.stats_claims_open, String.valueOf(s.reclamationsOuvertes));
    }

    private void section(int titre) {
        float d = getResources().getDisplayMetrics().density;
        TextView t = new TextView(this);
        t.setText(titre);
        t.setTextSize(16);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(ContextCompat.getColor(this, R.color.fx_text));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (16 * d);
        lp.bottomMargin = (int) (8 * d);
        t.setLayoutParams(lp);
        container.addView(t);
    }

    private void ligne(int label, String valeur) {
        View item = LayoutInflater.from(this).inflate(R.layout.item_stat, container, false);
        ((TextView) item.findViewById(R.id.tvLabel)).setText(label);
        ((TextView) item.findViewById(R.id.tvValue)).setText(valeur);
        container.addView(item);
    }
}