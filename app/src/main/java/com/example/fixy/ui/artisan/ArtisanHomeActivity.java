package com.example.fixy.ui.artisan;

import com.example.fixy.R;
import com.example.fixy.model.User;
import com.example.fixy.ui.BaseHomeActivity;

public class ArtisanHomeActivity extends BaseHomeActivity {
    @Override protected String roleAttendu() { return User.ROLE_ARTISAN; }
    @Override protected int titreRole() { return R.string.home_artisan; }
}