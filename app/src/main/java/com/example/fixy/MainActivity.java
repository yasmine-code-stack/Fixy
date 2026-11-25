package com.example.fixy;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        com.example.fixy.database.DatabaseHelper.getInstance(this).getWritableDatabase();
        com.example.fixy.service.AuthService auth = new com.example.fixy.service.AuthService(this);
        auth.creerAdminParDefaut();

        int r1 = auth.inscrire("Ali", "55123456", "ali@test.com", "123456",
                com.example.fixy.model.User.ROLE_CLIENT, 0);
        int r2 = auth.inscrire("Ali bis", "55999999", "ali@test.com", "123456",
                com.example.fixy.model.User.ROLE_CLIENT, 0);
        int r3 = auth.inscrire("Sami", "55123456", "sami@test.com", "123456",
                com.example.fixy.model.User.ROLE_ARTISAN, 1);

        android.util.Log.d("TEST_INSCRIPTION", "Inscription 1 : " + r1 + " (attendu 0)");
        android.util.Log.d("TEST_INSCRIPTION", "Email en double : " + r2 + " (attendu 4)");
        android.util.Log.d("TEST_INSCRIPTION", "Telephone en double : " + r3 + " (attendu 5)");
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}