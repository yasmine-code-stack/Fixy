package com.example.fixy.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.service.AuthService;
import com.example.fixy.ui.Navigation;

public class LoginActivity extends AppCompatActivity {

    private AuthService auth;
    private EditText etEmail, etPassword;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = new AuthService(this);
        auth.creerAdminParDefaut();

        // Déjà connecté ? On va directement à l'accueil du rôle
        if (auth.estConnecte()) {
            Navigation.ouvrirAccueil(this, auth.getRoleConnecte());
            return;
        }

        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        Button btnLogin = findViewById(R.id.btnLogin);
        TextView tvGoRegister = findViewById(R.id.tvGoRegister);

        btnLogin.setOnClickListener(v -> seConnecter());
        tvGoRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void seConnecter() {
        int resultat = auth.connecter(
                etEmail.getText().toString(),
                etPassword.getText().toString());

        if (resultat == AuthService.OK) {
            Navigation.ouvrirAccueil(this, auth.getRoleConnecte());
        } else {
            Toast.makeText(this, AuthMessages.get(this, resultat), Toast.LENGTH_LONG).show();
        }
    }


    }
