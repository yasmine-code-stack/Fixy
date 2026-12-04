package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.dao.ArtisanDao;
import com.example.fixy.dao.ClientDao;
import com.example.fixy.dao.SuiviDao;
import com.example.fixy.dao.UserDao;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.DemandeInfo;
import com.example.fixy.model.DevisInfo;
import com.example.fixy.model.SuiviInfo;
import com.example.fixy.model.User;
import com.example.fixy.util.DistanceUtils;
import com.example.fixy.util.TexteUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class SuiviService {

    public static final int OK = 0;
    public static final int ERR_INCONNUE = 1;
    public static final int ERR_FERMEE = 2;
    public static final int ERR_OCCUPE = 3;
    public static final int ERR_TERMINEE = 4;

    public static final int TRI_PRIX = 0;
    public static final int TRI_NOTE = 1;
    public static final int TRI_DISTANCE = 2;

    private final Context ctx;
    private final SuiviDao dao;
    private final ClientDao clientDao;
    private final ArtisanDao artisanDao;
    private final UserDao userDao;

    public SuiviService(Context context) {
        ctx = context.getApplicationContext();
        dao = new SuiviDao(ctx);
        clientDao = new ClientDao(ctx);
        artisanDao = new ArtisanDao(ctx);
        userDao = new UserDao(ctx);
    }

    // ---------- Client ----------
    public List<DemandeInfo> getDemandesClient(long userId) {
        long clientId = clientDao.getIdParUtilisateur(userId);
        return clientId > 0 ? dao.listerDemandesClient(clientId) : new ArrayList<>();
    }

    public DemandeInfo getDemandeClient(long userId, long demandeId) {
        long clientId = clientDao.getIdParUtilisateur(userId);
        return clientId > 0 ? dao.getDemandeClient(demandeId, clientId) : null;
    }

    // C8 : devis d'une demande, avec distance, triés selon le critère choisi
    public List<DevisInfo> getDevis(DemandeInfo demande, int tri) {
        List<DevisInfo> liste = dao.listerDevis(demande.id);

        for (DevisInfo v : liste) {
            v.distanceKm = (demande.aPosition && v.artisanPosition)
                    ? DistanceUtils.km(demande.latitude, demande.longitude, v.artisanLat, v.artisanLon)
                    : -1;
        }

        Comparator<DevisInfo> cmp;
        if (tri == TRI_NOTE) {
            cmp = (x, y) -> Double.compare(y.artisanScore, x.artisanScore);
        } else if (tri == TRI_DISTANCE) {
            cmp = (x, y) -> {
                if (x.distanceKm < 0 && y.distanceKm < 0) return 0;
                if (x.distanceKm < 0) return 1;
                if (y.distanceKm < 0) return -1;
                return Double.compare(x.distanceKm, y.distanceKm);
            };
        } else {
            cmp = (x, y) -> Double.compare(x.prix, y.prix);
        }
        Collections.sort(liste, cmp);
        return liste;
    }

    // C9 : choisir un devis
    public int choisirDevis(long userId, long demandeId, long devisId) {
        long clientId = clientDao.getIdParUtilisateur(userId);
        if (clientId <= 0) return ERR_INCONNUE;

        DemandeInfo demande = dao.getDemandeClient(demandeId, clientId);
        if (demande == null) return ERR_INCONNUE;

        double prix = 0;
        for (DevisInfo v : dao.listerDevis(demandeId)) {
            if (v.id == devisId) prix = v.prix;
        }

        String accepte = ctx.getString(R.string.alert_quote_accepted, TexteUtils.nombre(prix));
        String refuse = ctx.getString(R.string.alert_quote_refused, demande.metier);

        try {
            int r = dao.choisirDevis(demandeId, devisId, clientId, accepte, refuse);
            if (r == SuiviDao.OK) return OK;
            if (r == SuiviDao.FERME) return ERR_FERMEE;
            return ERR_INCONNUE;
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }

    // ---------- Artisan ----------
    public List<DemandeInfo> getMissionsArtisan(long userId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        return a != null ? dao.listerMissionsArtisan(a.getId()) : new ArrayList<>();
    }

    public DemandeInfo getMissionArtisan(long userId, long demandeId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        return a != null ? dao.getMissionArtisan(demandeId, a.getId()) : null;
    }

    // ---------- Suivi ----------
    public SuiviInfo getSuivi(long demandeId) {
        return dao.getSuivi(demandeId);
    }

    // A8 : étape suivante de l'intervention
    public int avancer(long userId, long demandeId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        if (a == null) return ERR_INCONNUE;

        User u = userDao.getById(userId);
        String nom = u != null ? u.getNom() : "";

        SuiviInfo suivi = dao.getSuivi(demandeId);
        double prix = suivi != null ? suivi.prix : 0;

        String[] messages = {
                ctx.getString(R.string.alert_step_enroute, nom),
                ctx.getString(R.string.alert_step_onsite, nom),
                ctx.getString(R.string.alert_step_working, nom),
                ctx.getString(R.string.alert_step_done, TexteUtils.nombre(prix))
        };

        try {
            switch (dao.avancer(demandeId, a.getId(), messages)) {
                case SuiviDao.OK:            return OK;
                case SuiviDao.OCCUPE:        return ERR_OCCUPE;
                case SuiviDao.DEJA_TERMINEE: return ERR_TERMINEE;
                default:                     return ERR_INCONNUE;
            }
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }
}