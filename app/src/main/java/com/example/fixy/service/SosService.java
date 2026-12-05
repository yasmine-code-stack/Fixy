package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.dao.ArtisanDao;
import com.example.fixy.dao.ClientDao;
import com.example.fixy.dao.SosDao;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.SosInfo;
import com.example.fixy.model.SosSuivi;

public class SosService {

    public static final int OK = 0;
    public static final int ERR_METIER = 1;
    public static final int ERR_DESCRIPTION = 2;
    public static final int ERR_ADRESSE = 3;
    public static final int ERR_POSITION = 4;
    public static final int ERR_AUCUN = 5;
    public static final int ERR_INCONNUE = 6;
    public static final int ERR_EXPIRE = 7;

    private final SosDao dao;
    private final ClientDao clientDao;
    private final ArtisanDao artisanDao;

    public SosService(Context context) {
        dao = new SosDao(context);
        clientDao = new ClientDao(context);
        artisanDao = new ArtisanDao(context);
    }

    // C7 : renvoie l'id de la demande (> 0), ou -ERR_xxx en cas d'erreur
    public long lancer(long userId, long metierId, String description, String adresse,
                       boolean aPosition, double lat, double lon) {
        if (metierId <= 0) return -ERR_METIER;
        description = description == null ? "" : description.trim();
        adresse = adresse == null ? "" : adresse.trim();
        if (description.length() < 5) return -ERR_DESCRIPTION;
        if (adresse.isEmpty()) return -ERR_ADRESSE;
        if (!aPosition) return -ERR_POSITION;

        long clientId = clientDao.getIdParUtilisateur(userId);
        if (clientId <= 0) return -ERR_INCONNUE;

        try {
            long id = dao.lancer(clientId, metierId, description, adresse, lat, lon);
            return id > 0 ? id : -ERR_AUCUN;
        } catch (Exception e) {
            return -ERR_INCONNUE;
        }
    }

    // A6 : le SOS en attente de réponse pour cet artisan (après traitement des délais dépassés)
    public SosInfo getSosArtisan(long userId) {
        dao.traiterExpirations();
        Artisan a = artisanDao.getByUtilisateurId(userId);
        return a == null ? null : dao.getEnAttente(a.getId());
    }

    public int accepter(long userId, long demandeId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        if (a == null) return ERR_INCONNUE;
        try {
            int r = dao.accepter(demandeId, a.getId());
            if (r == SosDao.OK) return OK;
            if (r == SosDao.EXPIRE) return ERR_EXPIRE;
            return ERR_INCONNUE;
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }

    public int refuser(long userId, long demandeId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        if (a == null) return ERR_INCONNUE;
        try {
            return dao.refuser(demandeId, a.getId()) == SosDao.OK ? OK : ERR_INCONNUE;
        } catch (Exception e) {
            return ERR_INCONNUE;
        }
    }

    // Suivi côté client (après traitement des délais dépassés)
    public SosSuivi suivre(long userId, long demandeId) {
        dao.traiterExpirations();
        long clientId = clientDao.getIdParUtilisateur(userId);
        return clientId > 0 ? dao.suivre(demandeId, clientId) : null;
    }
}