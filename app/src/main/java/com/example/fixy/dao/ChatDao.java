package com.example.fixy.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.fixy.database.DatabaseHelper;
import com.example.fixy.model.MessageInfo;

import java.util.ArrayList;
import java.util.List;

public class ChatDao {

    private final DatabaseHelper helper;

    public ChatDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    private static String s(long v) {
        return String.valueOf(v);
    }

    // Deux personnes peuvent discuter seulement si un devis a été accepté entre elles
    public boolean peutDiscuter(long u1, long u2) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM devis v " +
                        "JOIN artisan a ON a.id = v.artisan_id " +
                        "JOIN demande d ON d.id = v.demande_id " +
                        "JOIN client cl ON cl.id = d.client_id " +
                        "WHERE v.etat = 'ACCEPTE' AND " +
                        "((a.utilisateur_id = ? AND cl.utilisateur_id = ?) " +
                        "OR (a.utilisateur_id = ? AND cl.utilisateur_id = ?)) LIMIT 1",
                new String[]{s(u1), s(u2), s(u2), s(u1)})) {
            return c.moveToFirst();
        }
    }

    public List<MessageInfo> lister(long u1, long u2) {
        List<MessageInfo> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id, expediteur_id, contenu, date FROM message " +
                        "WHERE (expediteur_id = ? AND destinataire_id = ?) " +
                        "OR (expediteur_id = ? AND destinataire_id = ?) ORDER BY id",
                new String[]{s(u1), s(u2), s(u2), s(u1)})) {
            while (c.moveToNext()) {
                MessageInfo m = new MessageInfo();
                m.id = c.getLong(0);
                m.expediteurId = c.getLong(1);
                m.contenu = c.getString(2);
                m.date = c.getString(3);
                liste.add(m);
            }
        }
        return liste;
    }

    // Message + alerte au destinataire, dans une seule transaction
    public void envoyer(long de, long vers, String contenu, String messageAlerte) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("expediteur_id", de);
            v.put("destinataire_id", vers);
            v.put("contenu", contenu);
            db.insertOrThrow("message", null, v);

            AlerteDao.inserer(db, vers, messageAlerte, "INFORMATION");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}