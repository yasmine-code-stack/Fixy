package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.dao.ArtisanDao;
import com.example.fixy.dao.PhotoDao;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.ArtisanInfo;
import com.example.fixy.model.PhotoRealisation;

import java.io.File;
import java.util.List;

public class ArtisanService {

    public static final int OK = 0;
    public static final int ERR_METIER = 1;
    public static final int ERR_TARIF = 2;
    public static final int ERR_INTROUVABLE = 3;
    public static final int ERR_PROFIL_INCOMPLET = 4;
    public static final int ERR_HEURE = 5;
    public static final int ERR_EN_INTERVENTION = 6;

    private final ArtisanDao dao;
    private final PhotoDao photoDao;

    public ArtisanService(Context context) {
        dao = new ArtisanDao(context);
        photoDao = new PhotoDao(context);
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

    // A2 : changer son statut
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

    // ----- Photos de réalisations -----
    public List<PhotoRealisation> getPhotos(long artisanId) {
        return photoDao.lister(artisanId);
    }

    public void ajouterPhoto(long artisanId, String chemin) {
        photoDao.ajouter(artisanId, chemin);
    }

    public void supprimerPhoto(long photoId) {
        String chemin = photoDao.supprimer(photoId);
        if (chemin != null) new File(chemin).delete();
    }

    // ----- Consultation par le client -----
    public List<ArtisanInfo> getListe(long metierId) {
        return dao.getListe(metierId);
    }

    public ArtisanInfo getInfo(long artisanId) {
        return dao.getInfo(artisanId);
    }
    // ----- Position de l'artisan -----
    public void enregistrerPosition(long utilisateurId, double latitude, double longitude) {
        Artisan a = dao.getByUtilisateurId(utilisateurId);
        if (a != null) dao.mettreAJourPosition(a.getId(), latitude, longitude);
    }
}