package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.Alerte;

import java.util.ArrayList;
import java.util.List;

public class AlerteDao {

    private final DatabaseHelper helper;

    public AlerteDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    // Utilisé à l'intérieur des transactions des autres DAO (S7)
    public static void inserer(SQLiteDatabase db, long utilisateurId, String message, String niveau) {
        ContentValues v = new ContentValues();
        v.put("utilisateur_id", utilisateurId);
        v.put("message", message);
        v.put("niveau", niveau);
        db.insertOrThrow("alerte", null, v);
    }

    public List<Alerte> lister(long utilisateurId) {
        List<Alerte> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id, message, niveau, lu, date FROM alerte " +
                        "WHERE utilisateur_id = ? " +
                        "ORDER BY CASE niveau WHEN 'URGENT' THEN 0 WHEN 'IMPORTANT' THEN 1 ELSE 2 END, id DESC",
                new String[]{String.valueOf(utilisateurId)})) {
            while (c.moveToNext()) {
                Alerte a = new Alerte();
                a.id = c.getLong(0);
                a.message = c.getString(1);
                a.niveau = c.getString(2);
                a.lu = c.getInt(3) == 1;
                a.date = c.getString(4);
                liste.add(a);
            }
        }
        return liste;
    }

    public int compterNonLues(long utilisateurId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM alerte WHERE utilisateur_id = ? AND lu = 0",
                new String[]{String.valueOf(utilisateurId)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public void marquerToutesLues(long utilisateurId) {
        ContentValues v = new ContentValues();
        v.put("lu", 1);
        helper.getWritableDatabase().update("alerte", v, "utilisateur_id = ? AND lu = 0",
                new String[]{String.valueOf(utilisateurId)});
    }
}