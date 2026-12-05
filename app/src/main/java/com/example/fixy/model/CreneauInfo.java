package com.example.fixy.model;

public class CreneauInfo {
    public static final String LIBRE = "LIBRE";
    public static final String RESERVE = "RESERVE";
    public static final String CONGE = "CONGE";

    public long id;
    public long artisanId;
    public String date;          // yyyy-MM-dd
    public String heureDebut;    // HH:mm
    public String heureFin;
    public String etat;
    public long demandeId;
    public String metier;        // renseigné si réservé
    public String clientNom;     // renseigné si réservé
}