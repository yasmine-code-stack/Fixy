package com.example.fixy.model;

public class DevisInfo {
    public long id;
    public long demandeId;
    public long artisanId;
    public String artisanNom;
    public double artisanScore;
    public boolean artisanVerifie;
    public double artisanLat;
    public double artisanLon;
    public boolean artisanPosition;
    public double prix;
    public String duree;            // en heures
    public String datePropose;
    public String message;
    public String etat;
    public double distanceKm = -1;
}