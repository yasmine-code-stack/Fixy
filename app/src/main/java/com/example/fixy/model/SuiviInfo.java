package com.example.fixy.model;

// Suivi d'une demande acceptée : devis retenu, étape de l'intervention, facture
public class SuiviInfo {
    public long devisId;
    public long artisanId;
    public long artisanUserId;
    public String artisanNom;
    public double prix;
    public String duree;
    public String datePropose;

    public long interventionId;
    public String etape;          // null : l'artisan n'a pas encore démarré

    public boolean aFacture;
    public long factureId;
    public double facturePrix;
    public String factureDate;
}