package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.dao.ArtisanDao;
import com.example.fixy.dao.ClientDao;
import com.example.fixy.dao.HistoriqueDao;
import com.example.fixy.model.Artisan;
import com.example.fixy.model.FactureInfo;

import java.util.ArrayList;
import java.util.List;

public class HistoriqueService {

    private final HistoriqueDao dao;
    private final ClientDao clientDao;
    private final ArtisanDao artisanDao;

    public HistoriqueService(Context context) {
        dao = new HistoriqueDao(context);
        clientDao = new ClientDao(context);
        artisanDao = new ArtisanDao(context);
    }

    public List<FactureInfo> getFacturesClient(long userId) {
        long clientId = clientDao.getIdParUtilisateur(userId);
        return clientId > 0 ? dao.facturesClient(clientId) : new ArrayList<>();
    }

    public List<FactureInfo> getFacturesArtisan(long userId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        return a != null ? dao.facturesArtisan(a.getId()) : new ArrayList<>();
    }

    // {revenus du mois, nombre d'interventions facturées, revenus totaux}
    public double[] getRevenus(long userId) {
        Artisan a = artisanDao.getByUtilisateurId(userId);
        return a != null ? dao.revenusArtisan(a.getId()) : new double[]{0, 0, 0};
    }
}