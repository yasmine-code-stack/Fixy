package com.example.fixy.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "fixy.db";
    private static final int DB_VERSION = 1;

    private static DatabaseHelper instance;

    // Une seule instance de la base pour toute l'application
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // Active les clés étrangères (désactivées par défaut dans SQLite)
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        // ===== Groupe 1 : Utilisateurs =====
        db.execSQL("CREATE TABLE utilisateur (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nom TEXT NOT NULL, " +
                "telephone TEXT NOT NULL UNIQUE, " +
                "email TEXT NOT NULL UNIQUE, " +
                "mot_de_passe_hash TEXT NOT NULL, " +
                "sel TEXT NOT NULL, " +
                "role TEXT NOT NULL CHECK (role IN ('CLIENT','ARTISAN','ADMIN')), " +
                "actif INTEGER NOT NULL DEFAULT 1, " +
                "date_creation TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)");

        db.execSQL("CREATE TABLE metier (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nom TEXT NOT NULL UNIQUE)");

        db.execSQL("CREATE TABLE client (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "utilisateur_id INTEGER NOT NULL UNIQUE, " +
                "adresse TEXT, " +
                "latitude REAL, " +
                "longitude REAL, " +
                "FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE artisan (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "utilisateur_id INTEGER NOT NULL UNIQUE, " +
                "metier_id INTEGER, " +
                "tarif_horaire REAL, " +
                "description TEXT, " +
                "zone TEXT, " +
                "statut TEXT NOT NULL DEFAULT 'HORS_LIGNE' " +
                "CHECK (statut IN ('DISPONIBLE','EN_INTERVENTION','EN_PAUSE','HORS_LIGNE')), " +
                "heure_retour TEXT, " +
                "score REAL NOT NULL DEFAULT 100, " +
                "verifie INTEGER NOT NULL DEFAULT 0, " +
                "latitude REAL, " +
                "longitude REAL, " +
                "FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE, " +
                "FOREIGN KEY (metier_id) REFERENCES metier(id))");

        db.execSQL("CREATE TABLE photo_realisation (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "artisan_id INTEGER NOT NULL, " +
                "chemin TEXT NOT NULL, " +
                "FOREIGN KEY (artisan_id) REFERENCES artisan(id) ON DELETE CASCADE)");

        // ===== Groupe 2 : Demandes et devis =====
        db.execSQL("CREATE TABLE demande (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "client_id INTEGER NOT NULL, " +
                "metier_id INTEGER NOT NULL, " +
                "description TEXT NOT NULL, " +
                "photo_chemin TEXT, " +
                "urgence TEXT NOT NULL DEFAULT 'FAIBLE' " +
                "CHECK (urgence IN ('FAIBLE','MOYENNE','CRITIQUE')), " +
                "adresse TEXT, " +
                "latitude REAL, " +
                "longitude REAL, " +
                "etat TEXT NOT NULL DEFAULT 'ENVOYEE' " +
                "CHECK (etat IN ('ENVOYEE','DEVIS_RECUS','ACCEPTEE','EN_COURS','TERMINEE','ANNULEE')), " +
                "date_creation TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (client_id) REFERENCES client(id) ON DELETE CASCADE, " +
                "FOREIGN KEY (metier_id) REFERENCES metier(id))");

        db.execSQL("CREATE TABLE devis (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "demande_id INTEGER NOT NULL, " +
                "artisan_id INTEGER NOT NULL, " +
                "prix REAL NOT NULL, " +
                "duree_estimee TEXT, " +
                "date_proposee TEXT, " +
                "message TEXT, " +
                "etat TEXT NOT NULL DEFAULT 'EN_ATTENTE' " +
                "CHECK (etat IN ('EN_ATTENTE','ACCEPTE','REFUSE')), " +
                "FOREIGN KEY (demande_id) REFERENCES demande(id) ON DELETE CASCADE, " +
                "FOREIGN KEY (artisan_id) REFERENCES artisan(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE sos_envoi (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "demande_id INTEGER NOT NULL, " +
                "artisan_id INTEGER NOT NULL, " +
                "ordre INTEGER NOT NULL, " +
                "etat TEXT NOT NULL DEFAULT 'EN_ATTENTE' " +
                "CHECK (etat IN ('EN_ATTENTE','ACCEPTE','REFUSE','EXPIRE')), " +
                "date_envoi TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (demande_id) REFERENCES demande(id) ON DELETE CASCADE, " +
                "FOREIGN KEY (artisan_id) REFERENCES artisan(id) ON DELETE CASCADE)");

        // ===== Groupe 3 : Calendrier et intervention =====
        db.execSQL("CREATE TABLE creneau (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "artisan_id INTEGER NOT NULL, " +
                "date TEXT NOT NULL, " +
                "heure_debut TEXT NOT NULL, " +
                "heure_fin TEXT NOT NULL, " +
                "etat TEXT NOT NULL DEFAULT 'LIBRE' " +
                "CHECK (etat IN ('LIBRE','RESERVE','CONGE')), " +
                "demande_id INTEGER, " +
                "UNIQUE (artisan_id, date, heure_debut), " +
                "FOREIGN KEY (artisan_id) REFERENCES artisan(id) ON DELETE CASCADE, " +
                "FOREIGN KEY (demande_id) REFERENCES demande(id) ON DELETE SET NULL)");

        db.execSQL("CREATE TABLE intervention (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "demande_id INTEGER NOT NULL UNIQUE, " +
                "devis_id INTEGER NOT NULL, " +
                "etape TEXT NOT NULL DEFAULT 'EN_ROUTE' " +
                "CHECK (etape IN ('EN_ROUTE','SUR_PLACE','EN_COURS','TERMINEE')), " +
                "date_maj TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (demande_id) REFERENCES demande(id) ON DELETE CASCADE, " +
                "FOREIGN KEY (devis_id) REFERENCES devis(id))");

        db.execSQL("CREATE TABLE historique_etape (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "intervention_id INTEGER NOT NULL, " +
                "etape TEXT NOT NULL, " +
                "horodatage TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (intervention_id) REFERENCES intervention(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE facture (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "intervention_id INTEGER NOT NULL UNIQUE, " +
                "prix REAL NOT NULL, " +
                "date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (intervention_id) REFERENCES intervention(id) ON DELETE CASCADE)");

        // ===== Groupe 4 : Confiance et communication =====
        db.execSQL("CREATE TABLE avis (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "intervention_id INTEGER NOT NULL UNIQUE, " +
                "note INTEGER NOT NULL CHECK (note BETWEEN 1 AND 5), " +
                "commentaire TEXT, " +
                "date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (intervention_id) REFERENCES intervention(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE reclamation (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "intervention_id INTEGER NOT NULL, " +
                "type TEXT NOT NULL, " +
                "description TEXT NOT NULL, " +
                "solution_souhaitee TEXT, " +
                "reponse_artisan TEXT, " +
                "decision TEXT, " +
                "etat TEXT NOT NULL DEFAULT 'ENVOYEE' " +
                "CHECK (etat IN ('ENVOYEE','EN_EXAMEN','REPONDUE','DECIDEE','CLOTUREE')), " +
                "date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (intervention_id) REFERENCES intervention(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE photo_reclamation (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "reclamation_id INTEGER NOT NULL, " +
                "chemin TEXT NOT NULL, " +
                "auteur TEXT NOT NULL CHECK (auteur IN ('CLIENT','ARTISAN')), " +
                "FOREIGN KEY (reclamation_id) REFERENCES reclamation(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE alerte (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "utilisateur_id INTEGER NOT NULL, " +
                "message TEXT NOT NULL, " +
                "niveau TEXT NOT NULL DEFAULT 'INFORMATION' " +
                "CHECK (niveau IN ('URGENT','IMPORTANT','INFORMATION')), " +
                "lu INTEGER NOT NULL DEFAULT 0, " +
                "date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE message (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "expediteur_id INTEGER NOT NULL, " +
                "destinataire_id INTEGER NOT NULL, " +
                "contenu TEXT NOT NULL, " +
                "date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (expediteur_id) REFERENCES utilisateur(id) ON DELETE CASCADE, " +
                "FOREIGN KEY (destinataire_id) REFERENCES utilisateur(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE favori (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "client_id INTEGER NOT NULL, " +
                "artisan_id INTEGER NOT NULL, " +
                "UNIQUE (client_id, artisan_id), " +
                "FOREIGN KEY (client_id) REFERENCES client(id) ON DELETE CASCADE, " +
                "FOREIGN KEY (artisan_id) REFERENCES artisan(id) ON DELETE CASCADE)");

        // ===== Données de départ : les métiers =====
        String[] metiers = {"Plombier", "Électricien", "Peintre", "Mécanicien",
                "Menuisier", "Maçon", "Serrurier", "Climaticien"};
        for (String m : metiers) {
            db.execSQL("INSERT INTO metier (nom) VALUES (?)", new Object[]{m});
        }
    }

    // Pendant le développement : on supprime tout et on recrée
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        String[] tables = {"favori", "message", "alerte", "photo_reclamation", "reclamation",
                "avis", "facture", "historique_etape", "intervention", "creneau",
                "sos_envoi", "devis", "demande", "photo_realisation", "artisan",
                "client", "metier", "utilisateur"};
        for (String t : tables) {
            db.execSQL("DROP TABLE IF EXISTS " + t);
        }
        onCreate(db);
    }
}