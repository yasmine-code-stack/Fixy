package com.example.fixy.model;

// Vue complète d'un artisan (compte + profil), pour les listes et le profil public
public class ArtisanInfo {
    public long artisanId;
    public long userId;
    public String nom;
    public String metier;
    public String description;
    public String zone;
    public String statut;
    public String heureRetour;
    public double tarif;
    public double score;
    public boolean verifie;

    // Position et distance
    public double latitude;
    public double longitude;
    public boolean aPosition;
    public double distanceKm = -1;     // -1 : distance inconnue
}