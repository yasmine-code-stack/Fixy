package com.example.fixy.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.fixy.R;
import com.example.fixy.dao.MetierDao;
import com.example.fixy.model.Metier;
import com.example.fixy.model.User;
import com.example.fixy.service.AuthService;

import java.util.List;

public class RegisterActivity extends AppCompatActivity {

    private AuthService auth;
    private EditText etNom, etTelephone, etEmail, etPassword;
    private RadioGroup rgRole;
    private View layoutMetier;
    private Spinner spMetier;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        auth = new AuthService(this);

        etNom = findViewById(R.id.etNom);
        etTelephone = findViewById(R.id.etTelephone);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        rgRole = findViewById(R.id.rgRole);
        layoutMetier = findViewById(R.id.layoutMetier);
        spMetier = findViewById(R.id.spMetier);
        Button btnRegister = findViewById(R.id.btnRegister);
        TextView tvGoLogin = findViewById(R.id.tvGoLogin);

        // Remplir la liste des métiers depuis la base
        List<Metier> metiers = new MetierDao(this).getTous();
        spMetier.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, metiers));

        // Le choix du métier n'apparaît que pour un artisan
        rgRole.setOnCheckedChangeListener((group, checkedId) ->
                layoutMetier.setVisibility(
                        checkedId == R.id.rbArtisan ? View.VISIBLE : View.GONE));

        btnRegister.setOnClickListener(v -> sInscrire());
        tvGoLogin.setOnClickListener(v -> finish());   // retour à l'écran de connexion
    }

    private void sInscrire() {
        boolean artisan = rgRole.getCheckedRadioButtonId() == R.id.rbArtisan;
        String role = artisan ? User.ROLE_ARTISAN : User.ROLE_CLIENT;

        long metierId = 0;
        if (artisan && spMetier.getSelectedItem() != null) {
            metierId = ((Metier) spMetier.getSelectedItem()).getId();
        }

        int resultat = auth.inscrire(
                etNom.getText().toString(),
                etTelephone.getText().toString(),
                etEmail.getText().toString(),
                etPassword.getText().toString(),
                role,
                metierId);

        if (resultat == AuthService.OK) {
            Toast.makeText(this, R.string.msg_register_ok, Toast.LENGTH_LONG).show();
            finish();   // retour à la connexion
        } else {
            Toast.makeText(this, AuthMessages.get(this, resultat), Toast.LENGTH_LONG).show();
        }
    }
}