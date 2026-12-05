package com.example.fixy.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.MessageInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.ChatService;
import com.example.fixy.util.SessionManager;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class ChatActivity extends AppCompatActivity {

    public static final String EXTRA_AUTRE_ID = "autre_id";
    public static final String EXTRA_AUTRE_NOM = "autre_nom";

    private ChatService service;
    private SessionManager session;
    private long autreId;
    private LinearLayout container;
    private ScrollView scroll;
    private TextView tvEmpty;
    private TextInputEditText etMessage;
    private boolean pret = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        String role = session.getRole();
        if (!session.estConnecte()
                || (!User.ROLE_CLIENT.equals(role) && !User.ROLE_ARTISAN.equals(role))) {
            Navigation.ouvrirLogin(this);
            return;
        }

        service = new ChatService(this);
        autreId = getIntent().getLongExtra(EXTRA_AUTRE_ID, 0);

        // Seuls le client et l'artisan d'une mission acceptée peuvent discuter
        if (!service.autorise(session.getUserId(), autreId)) {
            Toast.makeText(this, R.string.err_chat_forbidden, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_chat);

        container = findViewById(R.id.container);
        scroll = findViewById(R.id.scroll);
        tvEmpty = findViewById(R.id.tvEmpty);
        etMessage = findViewById(R.id.etMessage);

        String nom = getIntent().getStringExtra(EXTRA_AUTRE_NOM);
        ((TextView) findViewById(R.id.tvTitle)).setText(
                getString(R.string.chat_with, nom == null ? "" : nom));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSend).setOnClickListener(v -> envoyer());

        pret = true;
        charger();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pret) charger();
    }

    private void charger() {
        container.removeAllViews();
        List<MessageInfo> liste = service.lister(session.getUserId(), autreId);

        for (MessageInfo m : liste) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_message, container, false);
            boolean moi = m.expediteurId == session.getUserId();

            TextView bulle = item.findViewById(R.id.tvBulle);
            bulle.setText(m.contenu);
            bulle.setBackgroundResource(moi ? R.drawable.bg_bubble_mine : R.drawable.bg_bubble_other);
            bulle.setTextColor(ContextCompat.getColor(this,
                    moi ? R.color.fx_on_primary : R.color.fx_text));

            TextView heure = item.findViewById(R.id.tvHeure);
            heure.setText(m.date != null && m.date.length() >= 16 ? m.date.substring(0, 16) : "");

            // Mes messages à droite, ceux de l'autre à gauche
            int gravite = moi ? Gravity.END : Gravity.START;
            ((LinearLayout.LayoutParams) bulle.getLayoutParams()).gravity = gravite;
            ((LinearLayout.LayoutParams) heure.getLayoutParams()).gravity = gravite;

            container.addView(item);
        }

        tvEmpty.setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void envoyer() {
        int r = service.envoyer(session.getUserId(), autreId, String.valueOf(etMessage.getText()));
        if (r == ChatService.OK) {
            etMessage.setText("");
            charger();
        } else if (r == ChatService.ERR_VIDE) {
            Toast.makeText(this, R.string.err_chat_empty, Toast.LENGTH_SHORT).show();
        } else if (r == ChatService.ERR_INTERDIT) {
            Toast.makeText(this, R.string.err_chat_forbidden, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, R.string.err_inconnue, Toast.LENGTH_LONG).show();
        }
    }
}