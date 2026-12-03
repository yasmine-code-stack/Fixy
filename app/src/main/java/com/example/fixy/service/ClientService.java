package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.dao.ArtisanDao;
import com.example.fixy.dao.ClientDao;
import com.example.fixy.dao.FavoriDao;
import com.example.fixy.model.ArtisanInfo;

import java.util.ArrayList;
import java.util.List;

public class ClientService {

    private final ClientDao clientDao;
    private final FavoriDao favoriDao;
    private final ArtisanDao artisanDao;

    public ClientService(Context context) {
        clientDao = new ClientDao(context);
        favoriDao = new FavoriDao(context);
        artisanDao = new ArtisanDao(context);
    }

    // ----- Position -----
    public double[] getPosition(long utilisateurId) {
        return clientDao.getPosition(utilisateurId);
    }

    public void enregistrerPosition(long utilisateurId, double latitude, double longitude) {
        clientDao.mettreAJourPosition(utilisateurId, latitude, longitude);
    }

    // ----- Favoris (C16) -----
    public boolean estFavori(long utilisateurId, long artisanId) {
        long clientId = clientDao.getIdParUtilisateur(utilisateurId);
        return clientId > 0 && favoriDao.estFavori(clientId, artisanId);
    }

    // Ajoute ou retire ; renvoie le nouvel état (true = maintenant en favori)
    public boolean basculerFavori(long utilisateurId, long artisanId) {
        long clientId = clientDao.getIdParUtilisateur(utilisateurId);
        if (clientId <= 0) return false;
        if (favoriDao.estFavori(clientId, artisanId)) {
            favoriDao.retirer(clientId, artisanId);
            return false;
        }
        favoriDao.ajouter(clientId, artisanId);
        return true;
    }

    public List<ArtisanInfo> getFavoris(long utilisateurId) {
        long clientId = clientDao.getIdParUtilisateur(utilisateurId);
        if (clientId <= 0) return new ArrayList<>();
        return artisanDao.getFavoris(clientId);
    }
}