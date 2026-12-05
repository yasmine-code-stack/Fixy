package com.example.fixy.ui.client;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.model.Demande;
import com.example.fixy.model.SosSuivi;
import com.example.fixy.model.User;
import com.example.fixy.service.SosService;
import com.example.fixy.ui.Navigation;
import com.example.fixy.util.ConseilUi;
import com.example.fixy.util.SessionManager;

public class SosAttenteActivity extends AppCompatActivity {

    public static final String EXTRA_DEMANDE_ID = "demande_id";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SosService service;
    private SessionManager session;
    private long demandeId;
    private boolean pret = false;

    // Relit l'état du SOS chaque seconde (et fait avancer les délais dépassés : S3)
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (actualiser()) handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_CLIENT.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        setContentView(R.layout.activity_sos_attente);

        service = new SosService(this);
        demandeId = getIntent().getLongExtra(EXTRA_DEMANDE_ID, 0);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnFollow).setOnClickListener(v ->
                startActivity(new Intent(this, DemandeClientActivity.class)
                        .putExtra(DemandeClientActivity.EXTRA_DEMANDE_ID, demandeId)));

        findViewById(R.id.btnClassic).setOnClickListener(v -> {
            startActivity(new Intent(this, NouvelleDemandeActivity.class));
            finish();
        });

        pret = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pret) handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    // Renvoie true tant qu'il faut continuer à relire l'état
    private boolean actualiser() {
        SosSuivi s = service.suivre(session.getUserId(), demandeId);
        if (s == null) {
            finish();
            return false;
        }

        TextView tvStatus = findViewById(R.id.tvStatus);
        TextView tvTimer = findViewById(R.id.tvTimer);
        TextView tvEchecs = findViewById(R.id.tvEchecs);
        View btnFollow = findViewById(R.id.btnFollow);
        View btnClassic = findViewById(R.id.btnClassic);

        ((TextView) findViewById(R.id.tvAdvice)).setText(ConseilUi.pour(this, s.metier));

        btnFollow.setVisibility(View.GONE);
        btnClassic.setVisibility(View.GONE);

        // Un artisan a accepté
        if (s.accepte) {
            tvStatus.setText(getString(R.string.sos_wait_accepted, s.artisanAccepteNom));
            tvTimer.setVisibility(View.GONE);
            tvEchecs.setVisibility(View.GONE);
            btnFollow.setVisibility(View.VISIBLE);
            return false;
        }

        // Plus aucun artisan disponible : la demande est annulée
        if (Demande.ETAT_ANNULEE.equals(s.etatDemande)) {
            tvStatus.setText(R.string.sos_wait_failed);
            tvTimer.setVisibility(View.GONE);
            tvEchecs.setVisibility(View.GONE);
            btnClassic.setVisibility(View.VISIBLE);
            return false;
        }

        // En attente de la réponse de l'artisan sollicité
        if (s.enAttente) {
            tvStatus.setText(getString(R.string.sos_wait_searching, s.artisanNom, s.ordre));
            tvTimer.setVisibility(View.VISIBLE);
            tvTimer.setText(getString(R.string.sos_wait_timer, s.secondes));
        }
        if (s.nbEchecs > 0) {
            tvEchecs.setVisibility(View.VISIBLE);
            tvEchecs.setText(getString(R.string.sos_wait_next, s.nbEchecs));
        }
        return true;
    }
}