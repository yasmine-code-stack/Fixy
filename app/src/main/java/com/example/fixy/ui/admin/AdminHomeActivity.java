package com.example.fixy.ui.admin;

import com.example.fixy.R;
import com.example.fixy.model.User;
import com.example.fixy.ui.BaseHomeActivity;

public class AdminHomeActivity extends BaseHomeActivity {
    @Override protected String roleAttendu() { return User.ROLE_ADMIN; }
    @Override protected int titreRole() { return R.string.home_admin; }
}