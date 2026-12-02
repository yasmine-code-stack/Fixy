package com.example.fixy.dao;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.Metier;

import java.util.ArrayList;
import java.util.List;

public class MetierDao {

    private final DatabaseHelper helper;

    public MetierDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public List<Metier> getTous() {
        List<Metier> liste = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT id, nom FROM metier ORDER BY nom", null)) {
            while (c.moveToNext()) {
                liste.add(new Metier(c.getLong(0), c.getString(1)));
            }
        }
        return liste;
    }
    // Nom du métier d'un artisan (à partir de l'id de son compte utilisateur)
    public String getNomMetierDeUtilisateur(long utilisateurId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT m.nom FROM artisan a " +
                        "JOIN metier m ON m.id = a.metier_id " +
                        "WHERE a.utilisateur_id = ?",
                new String[]{String.valueOf(utilisateurId)})) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }
    // Vrai si un autre métier porte déjà ce nom (exceptId = 0 pour un ajout)
    public boolean nomExiste(String nom, long exceptId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT 1 FROM metier WHERE LOWER(nom) = LOWER(?) AND id != ?",
                new String[]{nom, String.valueOf(exceptId)})) {
            return c.moveToFirst();
        }
    }

    public long ajouter(String nom) {
        android.content.ContentValues v = new android.content.ContentValues();
        v.put("nom", nom);
        return helper.getWritableDatabase().insert("metier", null, v);
    }

    public boolean renommer(long id, String nom) {
        android.content.ContentValues v = new android.content.ContentValues();
        v.put("nom", nom);
        return helper.getWritableDatabase().update("metier", v, "id = ?",
                new String[]{String.valueOf(id)}) > 0;
    }
    // Retrouve un métier par le début de son nom (0 si introuvable)
    public long getIdParRacine(String racine) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT id FROM metier WHERE nom LIKE ? LIMIT 1",
                new String[]{racine + "%"})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }
}