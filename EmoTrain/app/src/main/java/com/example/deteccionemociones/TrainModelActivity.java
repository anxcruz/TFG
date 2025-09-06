package com.example.deteccionemociones;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class TrainModelActivity extends AppCompatActivity {

    private Spinner spinnerModels;
    private Button btnStartTraining;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_train_model);

        spinnerModels = findViewById(R.id.spinnerModels);
        btnStartTraining = findViewById(R.id.btnStartTraining);

        // Desplegable vacío (sin elementos)
        ArrayList<String> emptyList = new ArrayList<>();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, emptyList);
        spinnerModels.setAdapter(adapter);

        // Acción de "Entrenar modelo"
        btnStartTraining.setOnClickListener(v ->
                Toast.makeText(this,
                        "No hay suficientes datos para realizar el entrenamiento",
                        Toast.LENGTH_LONG).show()
        );
    }
}
