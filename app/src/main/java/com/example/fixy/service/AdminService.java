package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.dao.AdminDao;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.CompteInfo;
import com.example.fixy.model.Metier;

import java.util.List;

public class AdminService {

    public static final int OK = 0;
    public static final int ERR_NOM_VIDE = 1;
    public static final int ERR_METIER_EXISTE = 2;
    public static final int ERR_INCONNUE = 3;

    private final AdminDao adminDao;
    private final MetierDao metierDao;

    public AdminService(Context context) {
        adminDao = new AdminDao(context);
        metierDao = new MetierDao(context);
    }

    public List<CompteInfo> getArtisans() { return adminDao.getArtisans(); }
    public List<CompteInfo> getComptes() { return adminDao.getComptes(); }
    public List<Metier> getMetiers() { return metierDao.getTous(); }

    // AD1 : seul l'admin peut attribuer ou retirer le badge (règle 8)
    public void setVerifie(long artisanId, boolean verifie) {
        adminDao.setVerifie(artisanId, verifie);
    }

    // AD2 : suspendre / réactiver
    public void setActif(long userId, boolean actif) {
        adminDao.setActif(userId, actif);
    }

    // AD7 : gérer les métiers
    public int ajouterMetier(String nom) {
        nom = nom == null ? "" : nom.trim();
        if (nom.isEmpty()) return ERR_NOM_VIDE;
        if (metierDao.nomExiste(nom, 0)) return ERR_METIER_EXISTE;
        return metierDao.ajouter(nom) > 0 ? OK : ERR_INCONNUE;
    }

    public int renommerMetier(long id, String nom) {
        nom = nom == null ? "" : nom.trim();
        if (nom.isEmpty()) return ERR_NOM_VIDE;
        if (metierDao.nomExiste(nom, id)) return ERR_METIER_EXISTE;
        return metierDao.renommer(id, nom) ? OK : ERR_INCONNUE;
    }
}