package com.example.fixy.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.model.AvisInfo;
import com.example.fixy.service.ConfianceService;
import com.example.fixy.util.ReclamationUi;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.TexteUtils;

import java.util.List;
import java.util.Locale;

public class AvisListeActivity extends AppCompatActivity {

    public static final String EXTRA_ARTISAN_ID = "artisan_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!new SessionManager(this).estConnecte()) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);   // même mise en page de liste

        long artisanId = getIntent().getLongExtra(EXTRA_ARTISAN_ID, 0);
        ConfianceService service = new ConfianceService(this);

        ((TextView) findViewById(R.id.tvTitle)).setText(R.string.reviews_title);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Score de fiabilité, moyenne et nombre d'avis
        double[] stats = service.getStats(artisanId);
        int nb = (int) stats[2];
        ((TextView) findViewById(R.id.tvDesc)).setText(nb == 0
                ? getString(R.string.reviews_summary_none, TexteUtils.nombre(stats[0]))
                : getString(R.string.reviews_summary, TexteUtils.nombre(stats[0]),
                String.format(Locale.US, "%.1f", stats[1]), nb));

        TextView tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText(R.string.reviews_empty);

        LinearLayout container = findViewById(R.id.container);
        List<AvisInfo> liste = service.getAvisArtisan(artisanId);

        for (AvisInfo a : liste) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_avis, container, false);

            ((TextView) item.findViewById(R.id.tvNote)).setText(
                    ReclamationUi.etoiles(a.note) + "  " + a.note + "/5");

            TextView tvComment = item.findViewById(R.id.tvComment);
            if (a.commentaire == null || a.commentaire.isEmpty()) {
                tvComment.setVisibility(View.GONE);
            } else {
                tvComment.setText(a.commentaire);
            }

            String date = a.date != null && a.date.length() >= 10 ? a.date.substring(0, 10) : "";
            ((TextView) item.findViewById(R.id.tvAuteur)).setText(
                    getString(R.string.review_by, a.clientNom, date));

            container.addView(item);
        }
        tvEmpty.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
    }
}