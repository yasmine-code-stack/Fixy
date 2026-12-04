package com.example.fixy.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.Alerte;
import com.example.fixy.service.AlerteService;
import com.example.fixy.util.SessionManager;

import java.util.List;

// F4 : alertes classées par niveau (urgent, important, information)
public class AlertesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        if (!session.estConnecte()) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);   // même mise en page de liste

        ((TextView) findViewById(R.id.tvTitle)).setText(R.string.alerts_title);
        ((TextView) findViewById(R.id.tvDesc)).setText(R.string.alerts_desc);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        TextView tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText(R.string.alerts_empty);

        LinearLayout container = findViewById(R.id.container);
        AlerteService service = new AlerteService(this);
        List<Alerte> liste = service.lister(session.getUserId());

        for (Alerte a : liste) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_alerte, container, false);

            int texte;
            int couleur;
            if (Alerte.NIVEAU_URGENT.equals(a.niveau)) {
                texte = R.string.level_urgent;
                couleur = R.color.fx_danger;
            } else if (Alerte.NIVEAU_IMPORTANT.equals(a.niveau)) {
                texte = R.string.level_important;
                couleur = R.color.fx_warning;
            } else {
                texte = R.string.level_info;
                couleur = R.color.fx_primary;
            }

            TextView tvNiveau = item.findViewById(R.id.tvNiveau);
            tvNiveau.setText(texte);
            tvNiveau.setTextColor(ContextCompat.getColor(this, couleur));

            // Les alertes non lues sont en gras
            TextView tvMessage = item.findViewById(R.id.tvMessage);
            tvMessage.setText(a.message);
            tvMessage.setTypeface(null, a.lu ? Typeface.NORMAL : Typeface.BOLD);

            ((TextView) item.findViewById(R.id.tvDate)).setText(
                    a.date != null && a.date.length() >= 16 ? a.date.substring(0, 16) : a.date);

            container.addView(item);
        }

        tvEmpty.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);

        // L'écran a été vu : tout passe en « lu » (la cloche redevient normale)
        service.marquerToutesLues(session.getUserId());
    }
}