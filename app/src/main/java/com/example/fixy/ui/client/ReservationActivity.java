package com.example.fixy.ui.client;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.model.CreneauInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.CalendrierService;
import com.example.fixy.ui.CalendrierMessages;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.SessionManager;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class ReservationActivity extends AppCompatActivity {

    public static final String EXTRA_DEMANDE_ID = "demande_id";
    public static final String EXTRA_ARTISAN_ID = "artisan_id";
    public static final String EXTRA_ARTISAN_NOM = "artisan_nom";

    private CalendrierService service;
    private SessionManager session;
    private LinearLayout container;
    private TextView tvEmpty;
    private long demandeId;
    private long artisanId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_CLIENT.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_admin_liste);   // même mise en page de liste

        service = new CalendrierService(this);
        demandeId = getIntent().getLongExtra(EXTRA_DEMANDE_ID, 0);
        artisanId = getIntent().getLongExtra(EXTRA_ARTISAN_ID, 0);
        String artisanNom = getIntent().getStringExtra(EXTRA_ARTISAN_NOM);

        container = findViewById(R.id.container);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText(R.string.reservation_empty);

        ((TextView) findViewById(R.id.tvTitle)).setText(R.string.reservation_title);
        ((TextView) findViewById(R.id.tvDesc)).setText(
                getString(R.string.reservation_desc, artisanNom == null ? "" : artisanNom));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        charger();
    }

    private void charger() {
        container.removeAllViews();
        // Règle 4 : seuls les créneaux encore libres sont proposés
        List<CreneauInfo> liste = service.getLibres(artisanId);

        for (CreneauInfo c : liste) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_admin, container, false);

            ((TextView) item.findViewById(R.id.tvTitre)).setText(
                    c.date + " · " + c.heureDebut + " - " + c.heureFin);
            item.findViewById(R.id.tvSous).setVisibility(View.GONE);
            item.findViewById(R.id.tvEtat).setVisibility(View.GONE);

            MaterialButton btn = item.findViewById(R.id.btnAction);
            btn.setText(R.string.btn_reserve);
            btn.setOnClickListener(v -> confirmer(c));

            container.addView(item);
        }
        tvEmpty.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmer(CreneauInfo c) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_reserve_title)
                .setMessage(c.date + " · " + c.heureDebut + " - " + c.heureFin)
                .setPositiveButton(R.string.btn_confirm, (d, w) -> reserver(c))
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void reserver(CreneauInfo c) {
        int r = service.reserver(session.getUserId(), demandeId, c.id);
        if (r == CalendrierService.OK) {
            Toast.makeText(this, R.string.msg_reserved, Toast.LENGTH_LONG).show();
            finish();
        } else {
            Toast.makeText(this, CalendrierMessages.get(this, r), Toast.LENGTH_LONG).show();
            charger();       // la liste est relue : le créneau pris a disparu
        }
    }
}