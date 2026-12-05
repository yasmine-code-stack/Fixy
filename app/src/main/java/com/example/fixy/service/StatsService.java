package com.example.fixy.service;

import android.content.Context;

import com.example.fixy.dao.StatsDao;
import com.example.fixy.model.StatsInfo;

public class StatsService {

    private final StatsDao dao;

    public StatsService(Context context) {
        dao = new StatsDao(context);
    }

    public StatsInfo lire() {
        return dao.lire();
    }
}