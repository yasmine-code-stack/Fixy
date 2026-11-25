package com.example.fixy.model;

public class Client {
    private long id;
    private long utilisateurId;
    private String adresse;
    private double latitude;
    private double longitude;

    public Client() {}

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(long utilisateurId) { this.utilisateurId = utilisateurId; }

    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
}