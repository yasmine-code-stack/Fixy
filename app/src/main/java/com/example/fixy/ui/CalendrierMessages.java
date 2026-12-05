package com.example.fixy.ui;

import android.content.Context;

import com.example.fixy.R;
import com.example.fixy.service.CalendrierService;

public class CalendrierMessages {

    public static String get(Context c, int code) {
        switch (code) {
            case CalendrierService.ERR_DATE:         return c.getString(R.string.err_cal_date);
            case CalendrierService.ERR_PASSE:        return c.getString(R.string.err_cal_past);
            case CalendrierService.ERR_HEURES:       return c.getString(R.string.err_cal_hours);
            case CalendrierService.ERR_CONGE:        return c.getString(R.string.err_cal_leave_day);
            case CalendrierService.ERR_EXISTE:       return c.getString(R.string.err_cal_exists);
            case CalendrierService.ERR_JOUR_RESERVE: return c.getString(R.string.err_cal_booked_day);
            case CalendrierService.ERR_PRIS:         return c.getString(R.string.err_slot_taken);
            case CalendrierService.ERR_URGENT:       return c.getString(R.string.reservation_urgent);
            case CalendrierService.ERR_ETAT:         return c.getString(R.string.err_reserve_state);
            case CalendrierService.ERR_DEJA:         return c.getString(R.string.err_reserve_already);
            default:                                 return c.getString(R.string.err_inconnue);
        }
    }
}