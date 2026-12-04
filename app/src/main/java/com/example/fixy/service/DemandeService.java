package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.dao.ArtisanDao;
import com.example.fixy.dao.ClientDao;
import com.example.fixy.dao.DemandeDao;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.dao.UserDao;
import com.example.fixy.model.Alerte;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.Demande;
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.DevisInfo;
import com.example.fixy.model.Metier;
import com.example.fixy.model.User;
import com.example.fixy.util.DistanceUtils;
import com.example.fixy.util.TexteUtils;
import com.example.fixy.util.UrgenceUi;

import java.util.ArrayList;
import java.util.List;

public class DemandeService {

    public static final int OK = 0;
    public static final int ERR_METIER = 1;
    public static final int ERR_DESCRIPTION = 2;
    public static final int ERR_ADRESSE = 3;
    public static final int ERR_INCONNUE = 4;
    public static final int ERR_PRIX = 5;
    public static final int ERR_DUREE = 6;
    public static final int ERR_DATE = 7;
    public static final int ERR_FERMEE = 8;
    public static final int ERR_DEJA_ENVOYE = 9;
    public static final int ERR_PROFIL = 10;

    private final Context ctx;
    private final DemandeDao demandeDao;
    private final ClientDao clientDao;
    private final ArtisanDao artisanDao;
    private final UserDao userDao;
    private final MetierDao metierDao;

    public DemandeService(Context context) {
        ctx = context.getApplicationContext();
        demandeDao = new DemandeDao(ctx);
        clientDao = new ClientDao(ctx);
        artisanDao = new ArtisanDao(ctx);
        userDao = new UserDao(ctx);
        metierDao = new MetierDao(ctx);
    }

    // ---------- C5, C6 : créer une demande ----------
    public int creerDemande(long userId, long metierId, String description, String adresse,
                            String urgence, String photoChemin,
                            boolean aPosition, double lat, double lon) {
        if (metierId <= 0) return ERR_METIER;
        description = description == null ? "" : description.trim();
        adresse = adresse == null ? "" : adresse.trim();
        if (description.length() < 10) return ERR_DESCRIPTION;
        if (adresse.isEmpty()) return ERR_ADRESSE;

        if (!Demande.URGENCE_CRITIQUE.equals(urgence) && !Demande.URGENCE_MOYENNE.equals(urgence)) {
            urgence = Demande.URGENCE_FAIBLE;
        }

        long clientId = clientDao.getIdParUtilisateur(userId);
        if (clientId <= 0) return ERR_INCONNUE;

        String message = ctx.getString(R.string.alert_new_request,
                nomMetier(metierId), UrgenceUi.libelle(ctx, urgence));
        String niveau = Demande.URGENCE_CRITIQUE.equals(urgence)
                ? Alerte.NIVEAU_URGENT : Alerte.NIVEAU_IMPORTANT;

        try {
            long id = demandeDao.creerAvecAlertes(clientId, metierId, description, photoChemin,
                    urgence, adresse, aPosition, lat, lon, message, niveau);
            return id > 0 ? OK : ERR_INCONNUE;
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }

    private String nomMetier(long metierId) {
        for (Metier m : metierDao.getTous()) {
            if (m.getId() == metierId) return m.getNom();
        }
        return "";
    }

    // ---------- A4 : demandes reçues par l'artisan ----------
    public boolean profilArtisanComplet(long userId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        return a != null && a.getMetierId() > 0;
    }

    public List<DemandeInfo> getDemandesArtisan(long userId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        if (a == null || a.getMetierId() <= 0) return new ArrayList<>();
        List<DemandeInfo> liste = demandeDao.listerPourArtisan(a.getId(), a.getMetierId());
        for (DemandeInfo d : liste) calculerDistance(d, a);
        return liste;
    }

    public DemandeInfo getDetailArtisan(long userId, long demandeId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        if (a == null) return null;
        DemandeInfo d = demandeDao.getInfoPourArtisan(demandeId, a.getId());
        if (d != null) calculerDistance(d, a);
        return d;
    }

    public DevisInfo getMonDevis(long userId, long demandeId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        return a == null ? null : demandeDao.getMonDevis(demandeId, a.getId());
    }

    private void calculerDistance(DemandeInfo d, Artisan a) {
        boolean artisanPosition = a.getLatitude() != 0 || a.getLongitude() != 0;
        d.distanceKm = (artisanPosition && d.aPosition)
                ? DistanceUtils.km(a.getLatitude(), a.getLongitude(), d.latitude, d.longitude)
                : -1;
    }

    // ---------- A5 : envoyer un devis ----------
    public int envoyerDevis(long userId, long demandeId, String prixTexte, String dureeTexte,
                            String datePropose, String message) {
        double prix;
        double duree;
        try {
            prix = Double.parseDouble(prixTexte.trim().replace(',', '.'));
        } catch (Exception e) {
            return ERR_PRIX;
        }
        if (prix <= 0) return ERR_PRIX;

        try {
            duree = Double.parseDouble(dureeTexte.trim().replace(',', '.'));
        } catch (Exception e) {
            return ERR_DUREE;
        }
        if (duree <= 0) return ERR_DUREE;

        if (datePropose == null || datePropose.isEmpty()) return ERR_DATE;

        Artisan a = artisanDao.getByUtilisateurId(userId);
        if (a == null) return ERR_INCONNUE;
        if (a.getMetierId() <= 0) return ERR_PROFIL;

        // L'artisan ne peut répondre qu'aux demandes de son métier
        DemandeInfo d = demandeDao.getInfoPourArtisan(demandeId, a.getId());
        if (d == null || d.metierId != a.getMetierId()) return ERR_INCONNUE;

        User u = userDao.getById(userId);
        String alerte = ctx.getString(R.string.alert_new_quote,
                u != null ? u.getNom() : "", TexteUtils.nombre(prix));

        try {
            int r = demandeDao.creerDevis(demandeId, a.getId(), prix, TexteUtils.nombre(duree),
                    datePropose, message == null ? "" : message.trim(), alerte);
            switch (r) {
                case DemandeDao.DEVIS_OK:     return OK;
                case DemandeDao.DEVIS_FERME:  return ERR_FERMEE;
                case DemandeDao.DEVIS_EXISTE: return ERR_DEJA_ENVOYE;
                default:                      return ERR_INCONNUE;
            }
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }
}