package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.dao.ArtisanDao;
import com.example.fixy.dao.CalendrierDao;
import com.example.fixy.dao.ClientDao;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.CreneauInfo;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CalendrierService {

    public static final int OK = 0;
    public static final int ERR_INCONNUE = 1;
    public static final int ERR_DATE = 2;
    public static final int ERR_PASSE = 3;
    public static final int ERR_HEURES = 4;
    public static final int ERR_CONGE = 5;
    public static final int ERR_EXISTE = 6;
    public static final int ERR_JOUR_RESERVE = 7;
    public static final int ERR_PRIS = 8;
    public static final int ERR_URGENT = 9;
    public static final int ERR_ETAT = 10;
    public static final int ERR_DEJA = 11;

    private final Context ctx;
    private final CalendrierDao dao;
    private final ArtisanDao artisanDao;
    private final ClientDao clientDao;

    public CalendrierService(Context context) {
        ctx = context.getApplicationContext();
        dao = new CalendrierDao(ctx);
        artisanDao = new ArtisanDao(ctx);
        clientDao = new ClientDao(ctx);
    }

    public static String aujourdhui() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String heureActuelle() {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
    }

    private static String demain() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 1);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
    }

    // ---------- Artisan (A7) ----------
    public List<CreneauInfo> getCalendrier(long userId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        return a == null ? new ArrayList<>() : dao.listerArtisan(a.getId(), aujourdhui());
    }

    public int ajouterCreneaux(long userId, String date, int debut, int fin) {
        if (date == null || date.isEmpty()) return ERR_DATE;
        if (date.compareTo(aujourdhui()) < 0) return ERR_PASSE;
        if (fin <= debut) return ERR_HEURES;

        Artisan a = artisanDao.getByUtilisateurId(userId);
        if (a == null) return ERR_INCONNUE;

        int n = dao.ajouterCreneaux(a.getId(), date, debut, fin);
        if (n == CalendrierDao.CONGE) return ERR_CONGE;
        return n == 0 ? ERR_EXISTE : OK;
    }

    public int poserConge(long userId, String date) {
        if (date == null || date.isEmpty()) return ERR_DATE;
        if (date.compareTo(aujourdhui()) < 0) return ERR_PASSE;

        Artisan a = artisanDao.getByUtilisateurId(userId);
        if (a == null) return ERR_INCONNUE;

        return dao.poserConge(a.getId(), date) == CalendrierDao.OK ? OK : ERR_JOUR_RESERVE;
    }

    public boolean supprimer(long userId, long creneauId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        return a != null && dao.supprimer(creneauId, a.getId());
    }

    // ---------- Client (C10) ----------
    public List<CreneauInfo> getLibres(long artisanId) {
        return dao.listerLibres(artisanId, aujourdhui(), heureActuelle());
    }

    public CreneauInfo getReservation(long demandeId) {
        return dao.getReservation(demandeId);
    }

    public int reserver(long userId, long demandeId, long creneauId) {
        long clientId = clientDao.getIdParUtilisateur(userId);
        if (clientId <= 0) return ERR_INCONNUE;
        try {
            switch (dao.reserver(creneauId, demandeId, clientId)) {
                case CalendrierDao.OK:      return OK;
                case CalendrierDao.PRIS:    return ERR_PRIS;
                case CalendrierDao.URGENT:  return ERR_URGENT;
                case CalendrierDao.ETAT:    return ERR_ETAT;
                case CalendrierDao.DEJA:    return ERR_DEJA;
                default:                    return ERR_INCONNUE;
            }
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }

    // ---------- A3 : rappel de rendez-vous (aujourd'hui et demain) ----------
    public void genererRappels(long userId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        if (a == null) return;

        String aujourdhui = aujourdhui();
        String demain = demain();
        String maintenant = heureActuelle();

        for (CreneauInfo c : dao.listerReservesProches(a.getId(), aujourdhui, demain)) {
            boolean ceJour = c.date.equals(aujourdhui);
            if (ceJour && c.heureDebut.compareTo(maintenant) <= 0) continue;   // déjà passé

            String message = ctx.getString(R.string.alert_reminder,
                    ctx.getString(ceJour ? R.string.reminder_today : R.string.reminder_tomorrow),
                    c.date, c.heureDebut,
                    c.clientNom == null ? "" : c.clientNom,
                    c.metier == null ? "" : c.metier);
            dao.ajouterAlerteUnique(userId, message, "IMPORTANT");
        }
    }
}