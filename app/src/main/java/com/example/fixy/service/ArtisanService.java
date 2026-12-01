package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.dao.ArtisanDao;
import com.example.fixy.model.Artisan;

public class ArtisanService {

    public static final int OK = 0;
    public static final int ERR_METIER = 1;
    public static final int ERR_TARIF = 2;
    public static final int ERR_INTROUVABLE = 3;
    public static final int ERR_PROFIL_INCOMPLET = 4;
    public static final int ERR_HEURE = 5;
    public static final int ERR_EN_INTERVENTION = 6;

    private final ArtisanDao dao;

    public ArtisanService(Context context) {
        dao = new ArtisanDao(context);
    }

    public Artisan getProfil(long utilisateurId) {
        return dao.getByUtilisateurId(utilisateurId);
    }

    // A1 : créer / modifier son profil
    public int sauvegarderProfil(long utilisateurId, long metierId, String tarifTexte,
                                 String description, String zone) {
        Artisan a = dao.getByUtilisateurId(utilisateurId);
        if (a == null) return ERR_INTROUVABLE;
        if (metierId <= 0) return ERR_METIER;

        double tarif;
        try {
            tarif = Double.parseDouble(tarifTexte.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return ERR_TARIF;
        }
        if (tarif <= 0) return ERR_TARIF;

        dao.mettreAJourProfil(a.getId(), metierId, tarif,
                description == null ? "" : description.trim(),
                zone == null ? "" : zone.trim());
        return OK;
    }

    // A2 : changer son statut (DISPONIBLE, EN_PAUSE avec heure de retour, HORS_LIGNE)
    public int changerStatut(long utilisateurId, String statut, String heureRetour) {
        Artisan a = dao.getByUtilisateurId(utilisateurId);
        if (a == null) return ERR_INTROUVABLE;

        // En intervention, le statut est géré automatiquement par le système (S4)
        if (Artisan.STATUT_EN_INTERVENTION.equals(a.getStatut())) return ERR_EN_INTERVENTION;

        if (Artisan.STATUT_DISPONIBLE.equals(statut)
                && (a.getMetierId() <= 0 || a.getTarifHoraire() <= 0)) {
            return ERR_PROFIL_INCOMPLET;
        }
        if (Artisan.STATUT_EN_PAUSE.equals(statut)
                && (heureRetour == null || heureRetour.isEmpty())) {
            return ERR_HEURE;
        }

        dao.mettreAJourStatut(a.getId(), statut,
                Artisan.STATUT_EN_PAUSE.equals(statut) ? heureRetour : null);
        return OK;
    }
}