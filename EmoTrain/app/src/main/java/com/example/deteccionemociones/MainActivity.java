package com.example.deteccionemociones;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btnTrain = findViewById(R.id.btnTrainModel);
        Button btnInference = findViewById(R.id.btnInference);

        btnTrain.setOnClickListener(v ->
                startActivity(new Intent(this, TrainModelActivity.class))
        );

        btnInference.setOnClickListener(v ->
                startActivity(new Intent(this, InferenceActivity.class))
        );
    }
}
