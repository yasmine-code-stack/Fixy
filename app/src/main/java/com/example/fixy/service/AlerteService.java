package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.dao.AlerteDao;
import com.example.fixy.model.Alerte;

import java.util.List;

public class AlerteService {

    private final AlerteDao dao;

    public AlerteService(Context context) {
        dao = new AlerteDao(context);
    }

    public List<Alerte> lister(long userId) { return dao.lister(userId); }

    public int compterNonLues(long userId) { return dao.compterNonLues(userId); }

    public void marquerToutesLues(long userId) { dao.marquerToutesLues(userId); }
}