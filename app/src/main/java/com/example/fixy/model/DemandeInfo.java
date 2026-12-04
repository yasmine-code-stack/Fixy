package com.example.fixy.model;

public class DemandeInfo {
    public long id;
    public long clientId;
    public long clientUserId;
    public String clientNom;
    public long metierId;
    public String metier;
    public String description;
    public String photoChemin;
    public String urgence;
    public String adresse;
    public double latitude;
    public double longitude;
    public boolean aPosition;
    public String etat;
    public String date;
    public int nbDevis;
    public String monDevisEtat;      // état du devis de l'artisan connecté (null s'il n'en a pas envoyé)
    public double distanceKm = -1;   // -1 : distance inconnue
}