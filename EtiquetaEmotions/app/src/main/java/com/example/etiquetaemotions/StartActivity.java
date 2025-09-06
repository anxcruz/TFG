package com.example.etiquetaemotions;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.common.api.ApiException;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;

public class StartActivity extends AppCompatActivity {

    private LinearLayout profileListContainer;
    private EditText profileInput;
    private SharedPreferences preferences;
    public static final String PREFS_NAME = "EtiquetaPrefs";
    public static final String KEY_PROFILES = "profiles";
    public static String currentProfile = null;

    private static final int RC_SIGN_IN = 9001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_start);

        profileInput = findViewById(R.id.profileInput);
        profileListContainer = findViewById(R.id.profileListContainer);
        preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        Button createProfileBtn = findViewById(R.id.createProfileBtn);
        Button skipProfileBtn = findViewById(R.id.skipProfileBtn);
        Button exportDataBtn = findViewById(R.id.exportDataBtn);
        Button helpButton = findViewById(R.id.helpButton);

        helpButton.setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Ayuda")
                    .setMessage("• Crear: añade un nuevo perfil.\n" +
                            "• Omitir perfil: entra sin seleccionar un perfil.\n" +
                            "• Exportar datos: sube fotos etiquetadas a Google Drive.\n" +
                            "• Cada perfil aparece con su botón y un icono para eliminarlo.")
                    .setPositiveButton("Entendido", null)
                    .show();
        });

        createProfileBtn.setOnClickListener(v -> createProfile());
        skipProfileBtn.setOnClickListener(v -> {
            currentProfile = "general";
            goToMainMenu();
        });

        exportDataBtn.setOnClickListener(v -> exportImagesToDrive());

        checkPermissions();
        loadProfiles();
    }

    private void checkPermissions() {
        String[] permissions = {
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.CAMERA,
                Manifest.permission.INTERNET,
                Manifest.permission.ACCESS_NETWORK_STATE
        };

        List<String> toRequest = new ArrayList<>();
        for (String perm : permissions) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                toRequest.add(perm);
            }
        }

        if (!toRequest.isEmpty()) {
            ActivityCompat.requestPermissions(this, toRequest.toArray(new String[0]), 1);
        }
    }

    private void loadProfiles() {
        profileListContainer.removeAllViews();
        Set<String> profiles = preferences.getStringSet(KEY_PROFILES, new HashSet<>());

        for (String profile : profiles) {
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.HORIZONTAL);

            Button btn = new Button(this);
            btn.setText(profile);
            btn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            btn.setOnClickListener(v -> {
                currentProfile = profile;
                goToMainMenu();
            });

            Button deleteBtn = new Button(this);
            deleteBtn.setText("🗑️");
            deleteBtn.setTextSize(18);
            deleteBtn.setBackgroundColor(0xFFF44336);
            deleteBtn.setTextColor(0xFFFFFFFF);
            deleteBtn.setOnClickListener(v -> deleteProfile(profile));

            layout.addView(btn);
            layout.addView(deleteBtn);
            profileListContainer.addView(layout);
        }
    }

    private void createProfile() {
        String profileName = profileInput.getText().toString().trim();
        if (profileName.isEmpty()) {
            Toast.makeText(this, "El nombre del perfil no puede estar vacío", Toast.LENGTH_SHORT).show();
            return;
        }

        Set<String> profiles = new HashSet<>(preferences.getStringSet(KEY_PROFILES, new HashSet<>()));
        if (!profiles.add(profileName)) {
            Toast.makeText(this, "El perfil ya existe", Toast.LENGTH_SHORT).show();
            return;
        }

        preferences.edit().putStringSet(KEY_PROFILES, profiles).apply();
        currentProfile = profileName;
        loadProfiles();
        profileInput.setText("");
    }

    private void deleteProfile(String profile) {
        Set<String> profiles = new HashSet<>(preferences.getStringSet(KEY_PROFILES, new HashSet<>()));
        profiles.remove(profile);
        preferences.edit().putStringSet(KEY_PROFILES, profiles).apply();

        File dir = new File(getExternalFilesDir(null), "fotos/" + profile);
        if (dir.exists()) {
            deleteDirectory(dir);
        }

        loadProfiles();
    }

    private boolean deleteDirectory(File dir) {
        if (dir != null && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File child : files) {
                    deleteDirectory(child);
                }
            }
        }
        return dir.delete();
    }

    private void goToMainMenu() {
        Intent intent = new Intent(this, MainMenuActivity.class);
        startActivity(intent);
    }

    private void exportImagesToDrive() {
        Toast.makeText(this, "Iniciando exportación a Google Drive", Toast.LENGTH_SHORT).show();

        GoogleSignInAccount account = GoogleSignInHelper.getSignedInAccount(this);
        if (account == null) {
            GoogleSignInHelper.signIn(this);
            return;
        }

        File fotosDir = new File(getExternalFilesDir(null), "fotos");
        if (!fotosDir.exists()) {
            Toast.makeText(this, "No hay fotos para exportar", Toast.LENGTH_SHORT).show();
            return;
        }

        GoogleDriveUploader uploader = new GoogleDriveUploader(this, account);
        uploader.uploadImages(fotosDir);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == GoogleSignInHelper.getRequestCode()) {
            try {
                GoogleSignInAccount account = GoogleSignInHelper.getSignedInAccountFromIntent(data);
                if (account != null) {
                    File fotosDir = new File(getExternalFilesDir(null), "fotos");
                    GoogleDriveUploader uploader = new GoogleDriveUploader(this, account);
                    uploader.uploadImages(fotosDir);
                } else {
                    Toast.makeText(this, "Error al iniciar sesión con Google", Toast.LENGTH_SHORT).show();
                }
            } catch (ApiException e) {
                e.printStackTrace();
                Toast.makeText(this, "Fallo en autenticación: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }
}
