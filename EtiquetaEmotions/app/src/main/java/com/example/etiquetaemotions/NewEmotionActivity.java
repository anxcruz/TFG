package com.example.etiquetaemotions;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import yuku.ambilwarna.AmbilWarnaDialog; // Color picker

import java.util.Map;

public class NewEmotionActivity extends AppCompatActivity {

    private LinearLayout emotionListContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_emotion);

        Button helpButton = findViewById(R.id.helpButton);
        helpButton.setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Ayuda")
                    .setMessage("• Nombre de la emoción: escribe el nombre que desees.\n" +
                            "• Guardar emoción: crea y almacena la emoción personalizada.\n" +
                            "• Volver: regresa a la pantalla anterior.\n" +
                            "• Puedes eliminar emociones personalizadas ya creadas.")
                    .setPositiveButton("Entendido", null)
                    .show();
        });


        emotionListContainer = findViewById(R.id.emotionListContainer);

        findViewById(R.id.btnAddEmotion).setOnClickListener(v -> showAddEmotionDialog());
        findViewById(R.id.btnBackToMenu).setOnClickListener(v -> finish());

        loadEmotionButtons();
    }

    private void loadEmotionButtons() {
        emotionListContainer.removeAllViews();

        Map<String, int[]> emotions = EmotionManager.getCustomEmotions(this);
        for (Map.Entry<String, int[]> entry : emotions.entrySet()) {
            String name = entry.getKey();
            int[] rgb = entry.getValue();

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 10, 0, 10);

            Button btn = new Button(this);
            btn.setText(name);
            btn.setTextColor(Color.WHITE);
            btn.setBackgroundColor(Color.rgb(rgb[0], rgb[1], rgb[2]));
            btn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button del = new Button(this);
            del.setText("🗑️");
            del.setWidth(100);
            del.setBackgroundColor(Color.RED);
            del.setOnClickListener(v -> {
                EmotionManager.removeCustomEmotion(this, name);
                loadEmotionButtons();
            });

            row.addView(btn);
            row.addView(del);
            emotionListContainer.addView(row);
        }
    }

    private void showAddEmotionDialog() {
        if (EmotionManager.getCustomEmotions(this).size() >= 6) {
            Toast.makeText(this, "Máximo 6 emociones permitidas", Toast.LENGTH_SHORT).show();
            return;
        }

        final EditText input = new EditText(this);
        input.setHint("Nombre de la emoción");

        new AlertDialog.Builder(this)
                .setTitle("Nueva emoción")
                .setMessage("Escribe el nombre de la emoción:")
                .setView(input)
                .setPositiveButton("Siguiente", (dialog, which) -> {
                    String name = input.getText().toString().trim().toLowerCase();
                    if (!name.isEmpty()) {
                        openColorPicker(name);
                    } else {
                        Toast.makeText(this, "Nombre inválido", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void openColorPicker(String name) {
        new AmbilWarnaDialog(this, Color.BLUE, new AmbilWarnaDialog.OnAmbilWarnaListener() {
            @Override public void onOk(AmbilWarnaDialog dialog, int color) {
                int r = Color.red(color);
                int g = Color.green(color);
                int b = Color.blue(color);
                EmotionManager.saveCustomEmotion(NewEmotionActivity.this, name, new int[]{r, g, b});
                loadEmotionButtons();
            }

            @Override public void onCancel(AmbilWarnaDialog dialog) {}
        }).show();
    }
}
