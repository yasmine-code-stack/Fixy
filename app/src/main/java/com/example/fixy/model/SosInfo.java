package com.example.fixy.model;

public class SosInfo {
    public long sosId;
    public long demandeId;
    public String metier;
    public String description;
    public String adresse;
    public String clientNom;
    public double distanceKm = -1;
    public int secondes;         // temps restant pour répondre
}