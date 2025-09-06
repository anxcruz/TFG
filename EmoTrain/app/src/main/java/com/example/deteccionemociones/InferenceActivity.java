package com.example.deteccionemociones;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.Size;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.*;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class InferenceActivity extends AppCompatActivity {

    private static final int REQ_CAMERA = 1001;

    private PreviewView previewView;
    private TextView tvInference;
    private Button switchCameraButton, helpButton, btnBack;
    private GridLayout emotionGrid;

    private int lensFacing = CameraSelector.LENS_FACING_FRONT;

    private ExecutorService cameraExecutor;
    private EmotionClassifier classifier;
    private FaceDetector faceDetector;
    private final AtomicBoolean isProcessing = new AtomicBoolean(false);

    private ProcessCameraProvider cameraProvider; // para re-bind rápido

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inference);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        previewView        = findViewById(R.id.previewView);
        tvInference        = findViewById(R.id.tvInference);
        switchCameraButton = findViewById(R.id.switchCameraButton);
        helpButton         = findViewById(R.id.helpButton);
        btnBack            = findViewById(R.id.btnBack);
        emotionGrid        = findViewById(R.id.emotionGrid);

        // Modo compatible y escala: evita pantalla negra en ciertos dispositivos/emuladores
        previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);

        classifier = new EmotionClassifier(this);

        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .enableTracking()
                .build();
        faceDetector = FaceDetection.getClient(options);

        cameraExecutor = Executors.newSingleThreadExecutor();

        // Permiso de cámara
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        } else {
            obtainCameraProviderAndStart();
        }

        switchCameraButton.setOnClickListener(v -> {
            lensFacing = (lensFacing == CameraSelector.LENS_FACING_FRONT)
                    ? CameraSelector.LENS_FACING_BACK
                    : CameraSelector.LENS_FACING_FRONT;
            Toast.makeText(this,
                    lensFacing == CameraSelector.LENS_FACING_FRONT ? "Cámara frontal" : "Cámara trasera",
                    Toast.LENGTH_SHORT).show();
            bindUseCases();
        });

        helpButton.setOnClickListener(v ->
                Toast.makeText(this, "Apunta tu rostro al marco. Usa 🔄 para cambiar de cámara.", Toast.LENGTH_LONG).show()
        );

        btnBack.setOnClickListener(v -> finish());
    }

    private void obtainCameraProviderAndStart() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                bindUseCases();
            } catch (Exception e) {
                tvInference.setText("Error cámara: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindUseCases() {
        if (cameraProvider == null) return;

        try {
            // 1) Preview
            Preview preview = new Preview.Builder().build();
            // Asigna el SurfaceProvider del PreviewView (clave para ver el preview)
            preview.setSurfaceProvider(previewView.getSurfaceProvider());

            // 2) Selector de cámara
            CameraSelector selector = new CameraSelector.Builder()
                    .requireLensFacing(lensFacing).build();

            // 3) Análisis (para inferencia)
            ImageAnalysis analysis = new ImageAnalysis.Builder()
                    .setTargetResolution(new Size(480, 640))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build();

            analysis.setAnalyzer(cameraExecutor, image -> {
                if (!isProcessing.compareAndSet(false, true)) {
                    image.close();
                    return;
                }

                // 1) Bitmap del frame (rotado)
                Bitmap frame = ImageUtils.imageToBitmapRotated(image);
                image.close();

                // 2) Detección de cara con ML Kit
                InputImage input = InputImage.fromBitmap(frame, 0);
                faceDetector.process(input)
                        .addOnSuccessListener(faces -> {
                            if (faces == null || faces.isEmpty()) {
                                runOnUiThread(() -> tvInference.setText("Emoción: (sin rostro)"));
                            } else {
                                // Elige la cara más grande
                                Face best = faces.get(0);
                                for (Face f : faces) {
                                    if (area(f.getBoundingBox()) > area(best.getBoundingBox())) best = f;
                                }
                                Rect box = best.getBoundingBox();

                                // 3) Recortar ROI; espejar si cámara frontal
                                Bitmap faceBmp = ImageUtils.cropFace(
                                        frame, box,
                                        lensFacing == CameraSelector.LENS_FACING_FRONT,
                                        Math.max(64, frame.getWidth()/4),
                                        Math.max(64, frame.getHeight()/4)
                                );

                                // 4) Clasificar con TFLite
                                String result = classifier.classify(faceBmp);
                                runOnUiThread(() -> tvInference.setText("Emoción: " + result));
                            }
                        })
                        .addOnFailureListener(e ->
                                runOnUiThread(() -> tvInference.setText("Error detección: " + e.getMessage()))
                        )
                        .addOnCompleteListener(t -> isProcessing.set(false));
            });

            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(this, selector, preview, analysis);

            // Si por timing el SurfaceProvider no estaba listo, lo re-asignamos
            if (previewView.getSurfaceProvider() == null) {
                previewView.post(() -> preview.setSurfaceProvider(previewView.getSurfaceProvider()));
            }

        } catch (Exception e) {
            e.printStackTrace();
            runOnUiThread(() -> tvInference.setText("Error bind cámara: " + e.getMessage()));
        }
    }

    private static int area(Rect r) { return Math.max(0, r.width()) * Math.max(0, r.height()); }

    @Override protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
        faceDetector.close();
    }

    @Override public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                                     @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                obtainCameraProviderAndStart();
            } else {
                tvInference.setText("Permiso de cámara denegado");
            }
        }
    }
}
