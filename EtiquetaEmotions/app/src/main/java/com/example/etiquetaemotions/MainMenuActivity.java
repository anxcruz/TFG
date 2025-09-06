package com.example.etiquetaemotions;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class MainMenuActivity extends AppCompatActivity {

    Button btnCapture, btnAddEmotion, btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_menu);

        btnCapture = findViewById(R.id.btnCapture);
        btnAddEmotion = findViewById(R.id.btnAddEmotion);
        btnBack = findViewById(R.id.btnBack);


        Button helpButton = findViewById(R.id.helpButton);
        helpButton.setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Ayuda")
                    .setMessage("• Capturar foto: abre la cámara para etiquetar emociones.\n" +
                            "• Gestionar emociones: permite añadir o eliminar emociones personalizadas.\n" +
                            "• Volver atrás: regresa a la pantalla de selección de perfil.")
                    .setPositiveButton("Entendido", null)
                    .show();
        });


        btnCapture.setOnClickListener(v -> {
            Intent intent = new Intent(MainMenuActivity.this, CaptureActivity.class);
            startActivity(intent);
        });

        btnAddEmotion.setOnClickListener(v -> {
            Intent intent = new Intent(MainMenuActivity.this, NewEmotionActivity.class);
            startActivity(intent);
        });

        btnBack.setOnClickListener(v -> {
            Intent intent = new Intent(MainMenuActivity.this, StartActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });
    }
}
