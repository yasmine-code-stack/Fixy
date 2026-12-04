package com.example.fixy.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.ReclamationInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.ConfianceService;
import com.example.fixy.util.ReclamationUi;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.TexteUtils;

public class ReclamationActivity extends AppCompatActivity {

    public static final String EXTRA_RECLAMATION_ID = "reclamation_id";

    private ConfianceService service;
    private SessionManager session;
    private long reclamationId;
    private boolean pret = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte()) {
            Navigation.ouvrirLogin(this);
            return;
        }

        service = new ConfianceService(this);
        reclamationId = getIntent().getLongExtra(EXTRA_RECLAMATION_ID, 0);

        // Pour l'admin, l'ouverture fait passer la réclamation à « En examen » (AD3)
        if (service.ouvrir(session.getUserId(), session.getRole(), reclamationId) == null) {
            finish();
            return;
        }

        setContentView(R.layout.activity_reclamation);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAnswer).setOnClickListener(v -> dialogReponse());
        findViewById(R.id.btnDecide).setOnClickListener(v -> dialogDecision());
        findViewById(R.id.btnCloseClaim).setOnClickListener(v -> cloturer());

        pret = true;
        afficher();
    }

    private void afficher() {
        ReclamationInfo r = service.getReclamation(
                session.getUserId(), session.getRole(), reclamationId);
        if (r == null) {
            finish();
            return;
        }

        TextView tvEtat = findViewById(R.id.tvEtat);
        tvEtat.setText(ReclamationUi.etat(this, r.etat));
        tvEtat.setTextColor(ContextCompat.getColor(this, ReclamationUi.couleurEtat(r.etat)));

        ((TextView) findViewById(R.id.tvParties)).setText(
                r.clientNom + " → " + r.artisanNom + " · " + r.metier);
        ((TextView) findViewById(R.id.tvType)).setText(ReclamationUi.type(this, r.type));
        ((TextView) findViewById(R.id.tvDescription)).setText(r.description);
        ((TextView) findViewById(R.id.tvSolution)).setText(getString(
                R.string.claim_label_solution,
                r.solution == null || r.solution.isEmpty() ? "—" : r.solution));

        ((TextView) findViewById(R.id.tvReponse)).setText(
                r.reponse == null || r.reponse.isEmpty()
                        ? getString(R.string.claim_no_answer) : r.reponse);
        ((TextView) findViewById(R.id.tvDevis)).setText(
                getString(R.string.quote_card_price, TexteUtils.nombre(r.prix)));
        ((TextView) findViewById(R.id.tvDecision)).setText(
                r.decision == null || r.decision.isEmpty()
                        ? getString(R.string.claim_no_decision)
                        : ReclamationUi.decision(this, r.decision));

        String role = session.getRole();
        boolean artisan = User.ROLE_ARTISAN.equals(role);
        boolean admin = User.ROLE_ADMIN.equals(role);

        boolean ouverte = ReclamationInfo.ETAT_ENVOYEE.equals(r.etat)
                || ReclamationInfo.ETAT_EN_EXAMEN.equals(r.etat);
        boolean aDecider = ReclamationInfo.ETAT_EN_EXAMEN.equals(r.etat)
                || ReclamationInfo.ETAT_REPONDUE.equals(r.etat);

        findViewById(R.id.btnAnswer).setVisibility(artisan && ouverte ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnDecide).setVisibility(admin && aDecider ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnCloseClaim).setVisibility(
                admin && ReclamationInfo.ETAT_DECIDEE.equals(r.etat) ? View.VISIBLE : View.GONE);
    }

    // ---------- A9 : réponse de l'artisan ----------
    private void dialogReponse() {
        EditText et = new EditText(this);
        et.setHint(R.string.hint_answer);
        et.setMinLines(4);
        et.setGravity(Gravity.TOP);

        int marge = (int) (20 * getResources().getDisplayMetrics().density);
        FrameLayout boite = new FrameLayout(this);
        boite.setPadding(marge, marge / 2, marge, 0);
        boite.addView(et);

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_answer_title)
                .setView(boite)
                .setPositiveButton(R.string.btn_send, null)
                .setNegativeButton(R.string.btn_cancel, null)
                .create();
        d.show();

        // Le dialogue reste ouvert si la réponse est refusée : le texte n'est pas perdu
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int r = service.repondre(session.getUserId(), reclamationId,
                    et.getText().toString());
            if (r == ConfianceService.OK) {
                d.dismiss();
                Toast.makeText(this, R.string.msg_claim_answered, Toast.LENGTH_SHORT).show();
                afficher();
            } else {
                Toast.makeText(this, ConfianceMessages.get(this, r), Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------- AD4 : décision de l'admin ----------
    private void dialogDecision() {
        String[] choix = getResources().getStringArray(R.array.claim_decisions);
        final int[] selection = {-1};

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_decide_title)
                .setSingleChoiceItems(choix, -1, (dlg, which) -> selection[0] = which)
                .setPositiveButton(R.string.btn_confirm, null)
                .setNegativeButton(R.string.btn_cancel, null)
                .create();
        d.show();

        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (selection[0] < 0) {
                Toast.makeText(this, R.string.err_choose_decision, Toast.LENGTH_SHORT).show();
                return;
            }
            int r = service.decider(session.getRole(), reclamationId, selection[0]);
            d.dismiss();
            if (r == ConfianceService.OK) {
                Toast.makeText(this, R.string.msg_claim_decided, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, ConfianceMessages.get(this, r), Toast.LENGTH_LONG).show();
            }
            afficher();
        });
    }

    // ---------- AD5 : clôture ----------
    private void cloturer() {
        int r = service.cloturer(session.getRole(), reclamationId);
        if (r == ConfianceService.OK) {
            Toast.makeText(this, R.string.msg_claim_closed, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, ConfianceMessages.get(this, r), Toast.LENGTH_LONG).show();
        }
        afficher();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pret) afficher();
    }
}