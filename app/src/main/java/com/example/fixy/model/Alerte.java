package com.example.fixy.model;

public class Alerte {
    public static final String NIVEAU_URGENT = "URGENT";
    public static final String NIVEAU_IMPORTANT = "IMPORTANT";
    public static final String NIVEAU_INFORMATION = "INFORMATION";

    public long id;
    public String message;
    public String niveau;
    public boolean lu;
    public String date;
}