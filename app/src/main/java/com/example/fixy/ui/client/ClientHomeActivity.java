package com.example.fixy.ui.client;

import com.example.fixy.R;
import com.example.fixy.model.User;
import com.example.fixy.ui.BaseHomeActivity;

public class ClientHomeActivity extends BaseHomeActivity {
    @Override protected String roleAttendu() { return User.ROLE_CLIENT; }
    @Override protected int titreRole() { return R.string.home_client; }
}