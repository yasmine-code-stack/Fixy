package com.example.fixy.ui.client;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.fixy.R;
import com.example.fixy.model.AvisInfo;
import com.example.fixy.model.Demande;
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.DevisInfo;
import com.example.fixy.model.ReclamationInfo;
import com.example.fixy.model.SuiviInfo;
import com.example.fixy.model.User;
import com.example.fixy.service.ConfianceService;
import com.example.fixy.service.SuiviService;
import com.example.fixy.ui.ConfianceMessages;
import com.example.fixy.ui.Navigation;
import com.example.fixy.ui.ReclamationActivity;
import com.example.fixy.util.DistanceUtils;
import com.example.fixy.util.EtapeUi;
import com.example.fixy.util.EtatUi;
import com.example.fixy.util.ImageUtils;
import com.example.fixy.util.SessionManager;
import com.example.fixy.util.TexteUtils;
import com.example.fixy.util.UrgenceUi;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class DemandeClientActivity extends AppCompatActivity {

    public static final String EXTRA_DEMANDE_ID = "demande_id";

    private SuiviService service;
    private ConfianceService confiance;
    private SessionManager session;
    private DemandeInfo demande;
    private SuiviInfo suiviCourant;
    private long demandeId;
    private int tri = SuiviService.TRI_PRIX;
    private LinearLayout containerDevis;
    private boolean pret = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        if (!session.estConnecte() || !User.ROLE_CLIENT.equals(session.getRole())) {
            Navigation.ouvrirLogin(this);
            return;
        }

        service = new SuiviService(this);
        confiance = new ConfianceService(this);
        demandeId = getIntent().getLongExtra(EXTRA_DEMANDE_ID, 0);
        demande = service.getDemandeClient(session.getUserId(), demandeId);
        if (demande == null) {
            finish();
            return;
        }

        setContentView(R.layout.activity_demande_client);
        containerDevis = findViewById(R.id.containerDevis);

        // Informations qui ne changent pas
        ((TextView) findViewById(R.id.tvTitre)).setText(demande.metier);

        TextView tvUrgence = findViewById(R.id.tvUrgence);
        tvUrgence.setText(getString(R.string.urgency_value,
                UrgenceUi.libelle(this, demande.urgence)));
        tvUrgence.setTextColor(ContextCompat.getColor(this, UrgenceUi.couleur(demande.urgence)));

        ((TextView) findViewById(R.id.tvDescription)).setText(demande.description);
        ((TextView) findViewById(R.id.tvAdresse)).setText(demande.adresse);

        if (demande.photoChemin != null && new File(demande.photoChemin).exists()) {
            ImageView iv = findViewById(R.id.ivPhoto);
            iv.setVisibility(View.VISIBLE);
            ImageUtils.afficher(iv, demande.photoChemin, 2);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSortPrice).setOnClickListener(v -> changerTri(SuiviService.TRI_PRIX));
        findViewById(R.id.btnSortRating).setOnClickListener(v -> changerTri(SuiviService.TRI_NOTE));
        findViewById(R.id.btnSortDistance).setOnClickListener(v -> changerTri(SuiviService.TRI_DISTANCE));

        findViewById(R.id.btnRate).setOnClickListener(v -> {
            if (suiviCourant != null) dialogAvis(suiviCourant);
        });
        findViewById(R.id.btnClaim).setOnClickListener(v -> dialogReclamation());
        findViewById(R.id.btnSeeClaim).setOnClickListener(v -> ouvrirReclamation());

        pret = true;
        afficher();
    }

    // On relit la base au retour (par exemple depuis l'écran de la réclamation)
    @Override
    protected void onResume() {
        super.onResume();
        if (pret) afficher();
    }

    private void changerTri(int nouveau) {
        tri = nouveau;
        afficherDevis();
    }
    // ---------- C10 : réservation d'un créneau (règles 4 et 5) ----------
    private void majReservation(SuiviInfo suivi) {
        View carte = findViewById(R.id.layoutReservation);
        boolean avantDemarrage = suivi != null && suivi.etape == null
                && Demande.ETAT_ACCEPTEE.equals(demande.etat);
        if (!avantDemarrage) {
            carte.setVisibility(View.GONE);
            return;
        }
        carte.setVisibility(View.VISIBLE);

        TextView tv = findViewById(R.id.tvReservation);
        android.widget.Button btn = findViewById(R.id.btnReserve);

        // Règle 5 : pour une urgence, le calendrier est ignoré
        if (Demande.URGENCE_CRITIQUE.equals(demande.urgence)) {
            tv.setText(R.string.reservation_urgent);
            btn.setVisibility(View.GONE);
            return;
        }

        com.example.fixy.model.CreneauInfo rdv =
                new com.example.fixy.service.CalendrierService(this).getReservation(demandeId);
        if (rdv != null) {
            tv.setText(getString(R.string.reservation_done, rdv.date, rdv.heureDebut, rdv.heureFin));
            btn.setVisibility(View.GONE);
        } else {
            tv.setText(R.string.reservation_none);
            btn.setVisibility(View.VISIBLE);
            btn.setOnClickListener(v -> startActivity(
                    new Intent(this, ReservationActivity.class)
                            .putExtra(ReservationActivity.EXTRA_DEMANDE_ID, demandeId)
                            .putExtra(ReservationActivity.EXTRA_ARTISAN_ID, suivi.artisanId)
                            .putExtra(ReservationActivity.EXTRA_ARTISAN_NOM, suivi.artisanNom)));
        }
    }
    // Relit la base et met à jour tout ce qui peut changer
    private void afficher() {
        DemandeInfo maj = service.getDemandeClient(session.getUserId(), demandeId);
        if (maj == null) {
            finish();
            return;
        }
        demande = maj;

        TextView tvEtat = findViewById(R.id.tvEtat);
        tvEtat.setText(EtatUi.demande(this, demande.etat));
        tvEtat.setTextColor(ContextCompat.getColor(this, EtatUi.couleurDemande(demande.etat)));

        boolean ouverte = Demande.ETAT_ENVOYEE.equals(demande.etat)
                || Demande.ETAT_DEVIS_RECUS.equals(demande.etat);
        boolean annulee = Demande.ETAT_ANNULEE.equals(demande.etat);

        findViewById(R.id.layoutQuotes).setVisibility(ouverte ? View.VISIBLE : View.GONE);
        if (ouverte) afficherDevis();

        SuiviInfo suivi = (ouverte || annulee) ? null : service.getSuivi(demandeId);
        suiviCourant = suivi;
        findViewById(R.id.layoutSuivi).setVisibility(suivi != null ? View.VISIBLE : View.GONE);
        findViewById(R.id.layoutFacture).setVisibility(View.GONE);
        if (suivi != null) afficherSuivi(suivi);

        // Avis et réclamation : seulement quand la mission a réellement démarré
        View post = findViewById(R.id.layoutPost);
        if (suivi != null && suivi.interventionId > 0) {
            post.setVisibility(View.VISIBLE);
            majAvisEtReclamation(suivi);
        } else {
            post.setVisibility(View.GONE);
        }
        majReservation(suivi);
        // C18 : discuter avec l'artisan dont le devis a été retenu
        View chat = findViewById(R.id.btnChat);
        if (suivi != null && suivi.artisanUserId > 0) {
            chat.setVisibility(View.VISIBLE);
            final long autreId = suivi.artisanUserId;
            final String autreNom = suivi.artisanNom;
            chat.setOnClickListener(v -> startActivity(
                    new Intent(this, com.example.fixy.ui.ChatActivity.class)
                            .putExtra(com.example.fixy.ui.ChatActivity.EXTRA_AUTRE_ID, autreId)
                            .putExtra(com.example.fixy.ui.ChatActivity.EXTRA_AUTRE_NOM, autreNom)));
        } else {
            chat.setVisibility(View.GONE);
        }

    }

    // ---------- C8 : comparaison des devis ----------
    private void afficherDevis() {
        containerDevis.removeAllViews();
        List<DevisInfo> liste = service.getDevis(demande, tri);

        findViewById(R.id.tvNoQuotes).setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
        findViewById(R.id.layoutSort).setVisibility(liste.isEmpty() ? View.GONE : View.VISIBLE);

        for (DevisInfo v : liste) {
            View item = LayoutInflater.from(this)
                    .inflate(R.layout.item_devis, containerDevis, false);

            ((TextView) item.findViewById(R.id.tvNom)).setText(v.artisanNom);

            TextView tvBadge = item.findViewById(R.id.tvBadge);
            tvBadge.setText(v.artisanVerifie ? R.string.badge_verified : R.string.badge_not_verified);
            tvBadge.setTextColor(ContextCompat.getColor(this,
                    v.artisanVerifie ? R.color.fx_primary : R.color.fx_text_secondary));

            ((TextView) item.findViewById(R.id.tvPrix)).setText(
                    getString(R.string.quote_card_price, TexteUtils.nombre(v.prix)));
            ((TextView) item.findViewById(R.id.tvInfo)).setText(
                    getString(R.string.quote_card_info, v.duree, v.datePropose));

            String ligne = getString(R.string.score_value, TexteUtils.nombre(v.artisanScore));
            ligne += " · " + (v.distanceKm >= 0
                    ? DistanceUtils.formater(this, v.distanceKm)
                    : getString(R.string.distance_unknown));
            ((TextView) item.findViewById(R.id.tvScore)).setText(ligne);

            TextView tvMessage = item.findViewById(R.id.tvMessage);
            if (v.message == null || v.message.isEmpty()) {
                tvMessage.setVisibility(View.GONE);
            } else {
                tvMessage.setText(v.message);
            }

            item.findViewById(R.id.btnChoisir).setOnClickListener(x -> confirmerChoix(v));
            containerDevis.addView(item);
        }
    }

    // ---------- C9 : choisir un devis ----------
    private void confirmerChoix(DevisInfo v) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_choose_quote, v.artisanNom))
                .setMessage(R.string.dialog_choose_msg)
                .setPositiveButton(R.string.btn_confirm, (d, w) -> choisir(v))
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void choisir(DevisInfo v) {
        int r = service.choisirDevis(session.getUserId(), demandeId, v.id);
        if (r == SuiviService.OK) {
            Toast.makeText(this, R.string.msg_quote_chosen, Toast.LENGTH_LONG).show();
        } else if (r == SuiviService.ERR_FERMEE) {
            Toast.makeText(this, R.string.err_choose_closed, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, R.string.err_inconnue, Toast.LENGTH_LONG).show();
        }
        afficher();
    }

    // ---------- C11 et C12 : suivi et facture ----------
    private void afficherSuivi(SuiviInfo s) {
        ((TextView) findViewById(R.id.tvFollowArtisan)).setText(
                getString(R.string.follow_artisan, s.artisanNom));
        ((TextView) findViewById(R.id.tvFollowQuote)).setText(getString(R.string.quote_summary,
                TexteUtils.nombre(s.prix), s.duree, s.datePropose));

        TextView tvStep = findViewById(R.id.tvFollowStep);
        tvStep.setText(s.etape == null
                ? getString(R.string.follow_waiting)
                : getString(R.string.follow_step, getString(EtapeUi.libelle(s.etape))));

        if (s.aFacture) {
            findViewById(R.id.layoutFacture).setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.tvInvoiceNumber)).setText(getString(
                    R.string.invoice_number, String.format(Locale.US, "%05d", s.factureId)));
            ((TextView) findViewById(R.id.tvInvoiceAmount)).setText(getString(
                    R.string.invoice_amount, TexteUtils.nombre(s.facturePrix)));
            ((TextView) findViewById(R.id.tvInvoiceDate)).setText(getString(
                    R.string.invoice_date,
                    s.factureDate != null && s.factureDate.length() >= 10
                            ? s.factureDate.substring(0, 10) : s.factureDate));
        }
    }

    // ---------- C13 : avis, C14 / C15 : réclamation ----------
    private void majAvisEtReclamation(SuiviInfo s) {
        TextView tvAvis = findViewById(R.id.tvAvisInfo);
        View btnRate = findViewById(R.id.btnRate);

        AvisInfo avis = confiance.getAvis(demandeId);
        if (avis != null) {
            tvAvis.setVisibility(View.VISIBLE);
            tvAvis.setText(getString(R.string.your_review, String.valueOf(avis.note)));
            btnRate.setVisibility(View.GONE);
        } else {
            tvAvis.setVisibility(View.GONE);
            // On ne peut noter qu'une fois l'intervention terminée
            btnRate.setVisibility("TERMINEE".equals(s.etape) ? View.VISIBLE : View.GONE);
        }

        ReclamationInfo rec = confiance.getReclamationDemande(
                session.getUserId(), session.getRole(), demandeId);
        findViewById(R.id.btnClaim).setVisibility(rec == null ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnSeeClaim).setVisibility(rec != null ? View.VISIBLE : View.GONE);
    }

    private void dialogAvis(SuiviInfo s) {
        View vue = getLayoutInflater().inflate(R.layout.dialog_avis, null);
        RatingBar barre = vue.findViewById(R.id.ratingBar);
        TextInputEditText etComment = vue.findViewById(R.id.etComment);

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_rate_title, s.artisanNom))
                .setView(vue)
                .setPositiveButton(R.string.btn_send, (d, w) -> {
                    int r = confiance.noter(session.getUserId(), demandeId,
                            Math.round(barre.getRating()),
                            String.valueOf(etComment.getText()));
                    if (r == ConfianceService.OK) {
                        Toast.makeText(this, R.string.msg_review_sent, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, ConfianceMessages.get(this, r),
                                Toast.LENGTH_LONG).show();
                    }
                    afficher();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void dialogReclamation() {
        View vue = getLayoutInflater().inflate(R.layout.dialog_reclamation, null);
        Spinner spType = vue.findViewById(R.id.spType);
        spType.setAdapter(ArrayAdapter.createFromResource(this, R.array.claim_types,
                android.R.layout.simple_spinner_dropdown_item));
        TextInputEditText etDesc = vue.findViewById(R.id.etDesc);
        TextInputEditText etSolution = vue.findViewById(R.id.etSolution);

        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_claim_title)
                .setView(vue)
                .setPositiveButton(R.string.btn_send, null)
                .setNegativeButton(R.string.btn_cancel, null)
                .create();
        d.show();

        // Le dialogue reste ouvert en cas d'erreur : le texte saisi n'est pas perdu
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int r = confiance.creerReclamation(session.getUserId(), demandeId,
                    spType.getSelectedItemPosition(),
                    String.valueOf(etDesc.getText()),
                    String.valueOf(etSolution.getText()));
            if (r == ConfianceService.OK) {
                d.dismiss();
                Toast.makeText(this, R.string.msg_claim_sent, Toast.LENGTH_SHORT).show();
                afficher();
            } else {
                Toast.makeText(this, ConfianceMessages.get(this, r), Toast.LENGTH_LONG).show();
            }
        });
    }

    // C15 : suivre sa réclamation
    private void ouvrirReclamation() {
        ReclamationInfo rec = confiance.getReclamationDemande(
                session.getUserId(), session.getRole(), demandeId);
        if (rec == null) return;
        startActivity(new Intent(this, ReclamationActivity.class)
                .putExtra(ReclamationActivity.EXTRA_RECLAMATION_ID, rec.id));
    }
}