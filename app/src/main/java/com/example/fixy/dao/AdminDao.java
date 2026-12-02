package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.CompteInfo;

import java.util.ArrayList;
import java.util.List;

public class AdminDao {

    private final DatabaseHelper helper;

    public AdminDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    // Artisans : les non vérifiés d'abord
    public List<CompteInfo> getArtisans() {
        return lister("SELECT a.id, u.id, u.nom, u.telephone, u.email, u.role, u.actif, " +
                "m.nom, a.verifie " +
                "FROM artisan a " +
                "JOIN utilisateur u ON u.id = a.utilisateur_id " +
                "LEFT JOIN metier m ON m.id = a.metier_id " +
                "ORDER BY a.verifie ASC, u.nom");
    }

    // Tous les comptes sauf les administrateurs
    public List<CompteInfo> getComptes() {
        return lister("SELECT 0, u.id, u.nom, u.telephone, u.email, u.role, u.actif, " +
                "NULL, 0 " +
                "FROM utilisateur u WHERE u.role != 'ADMIN' " +
                "ORDER BY u.role, u.nom");
    }

    public void setVerifie(long artisanId, boolean verifie) {
        ContentValues v = new ContentValues();
        v.put("verifie", verifie ? 1 : 0);
        helper.getWritableDatabase().update("artisan", v, "id = ?",
                new String[]{String.valueOf(artisanId)});
    }

    // Un administrateur ne peut jamais être suspendu
    public void setActif(long userId, boolean actif) {
        ContentValues v = new ContentValues();
        v.put("actif", actif ? 1 : 0);
        helper.getWritableDatabase().update("utilisateur", v, "id = ? AND role != 'ADMIN'",
                new String[]{String.valueOf(userId)});
    }

    private List<CompteInfo> lister(String sql) {
        List<CompteInfo> liste = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                CompteInfo i = new CompteInfo();
                i.artisanId = c.getLong(0);
                i.userId = c.getLong(1);
                i.nom = c.getString(2);
                i.telephone = c.getString(3);
                i.email = c.getString(4);
                i.role = c.getString(5);
                i.actif = c.getInt(6) == 1;
                i.metier = c.getString(7);
                i.verifie = c.getInt(8) == 1;
                liste.add(i);
            }
        }
        return liste;
    }
}