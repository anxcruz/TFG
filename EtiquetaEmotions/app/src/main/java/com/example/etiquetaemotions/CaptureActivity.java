package com.example.etiquetaemotions;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class CaptureActivity extends AppCompatActivity {

    private PreviewView previewView;
    private GridLayout emotionGrid;
    private ImageCapture imageCapture;
    private int lensFacing = CameraSelector.LENS_FACING_BACK;
    private ProcessCameraProvider cameraProvider;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_capture);

        previewView = findViewById(R.id.previewView);
        emotionGrid = findViewById(R.id.emotionGrid);
        Button backButton = findViewById(R.id.btnBackToMenu);

        Button helpButton = findViewById(R.id.helpButton);
        helpButton.setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Ayuda")
                    .setMessage("• Cámara: muestra la vista previa en tiempo real.\n" +
                            "• Emociones: al pulsar una emoción se captura y guarda una foto etiquetada.\n" +
                            "• Volver al menú: regresa a la pantalla principal.")
                    .setPositiveButton("Entendido", null)
                    .show();
        });

        Button switchCameraButton = findViewById(R.id.switchCameraButton);
        switchCameraButton.setOnClickListener(v -> {
            lensFacing = (lensFacing == CameraSelector.LENS_FACING_BACK) ?
                    CameraSelector.LENS_FACING_FRONT : CameraSelector.LENS_FACING_BACK;
            startCamera();
        });

        backButton.setOnClickListener(v -> finish());

        startCamera();
        generateEmotionButtons();
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                imageCapture = new ImageCapture.Builder().build();

                CameraSelector cameraSelector = new CameraSelector.Builder()
                        .requireLensFacing(lensFacing)
                        .build();

                cameraProvider.unbindAll();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);

            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void generateEmotionButtons() {
        Map<String, int[]> emotions = EmotionManager.getAllEmotions(this);

        emotionGrid.removeAllViews();
        for (Map.Entry<String, int[]> entry : emotions.entrySet()) {
            String emotionName = entry.getKey();
            int[] color = entry.getValue();

            Button btn = new Button(this);
            btn.setText(emotionName);
            btn.setBackgroundColor(android.graphics.Color.rgb(color[0], color[1], color[2]));
            btn.setTextColor(android.graphics.Color.WHITE);
            btn.setOnClickListener(v -> takePhoto(emotionName));

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = GridLayout.LayoutParams.MATCH_PARENT;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.setMargins(8, 8, 8, 8);
            btn.setLayoutParams(params);

            emotionGrid.addView(btn);
        }
    }

    private void takePhoto(String emotion) {
        if (imageCapture == null) {
            Toast.makeText(this, "Cámara no disponible", Toast.LENGTH_SHORT).show();
            return;
        }

        // Normalizar emoción para evitar errores al subir/extraer
        emotion = emotion.replaceAll("[^a-zA-Z0-9_\\-]", "_");

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String profileName = StartActivity.currentProfile != null ? StartActivity.currentProfile : "general";

        File dir = new File(getExternalFilesDir(null), "fotos/" + profileName + "/" + emotion);
        if (!dir.exists()) dir.mkdirs();

        File photoFile = new File(dir, emotion + "_" + timeStamp + ".jpg");

        ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(ImageCapture.OutputFileResults outputFileResults) {
                        Toast.makeText(CaptureActivity.this, "Foto guardada: " + photoFile.getName(), Toast.LENGTH_SHORT).show();
                        Log.i("CAPTURE", "Imagen guardada en: " + photoFile.getAbsolutePath());
                    }

                    @Override
                    public void onError(ImageCaptureException exception) {
                        Toast.makeText(CaptureActivity.this, "Error al guardar imagen: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                        Log.e("CAPTURE", "Error guardando imagen", exception);
                    }
                });
    }
}
