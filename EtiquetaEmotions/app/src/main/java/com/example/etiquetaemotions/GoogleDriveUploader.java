package com.example.etiquetaemotions;

import android.content.Context;
import android.util.Log;

import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.client.extensions.android.http.AndroidHttp;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.client.http.FileContent;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;

import java.io.IOException;
import java.util.*;

public class GoogleDriveUploader {
    private static final String TAG = "GOOGLE_DRIVE_UPLOAD";
    private static final String ROOT_FOLDER_NAME = "EtiquetaEmotions";

    private final Drive driveService;

    public GoogleDriveUploader(Context context, GoogleSignInAccount account) {
        GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                context,
                Collections.singletonList("https://www.googleapis.com/auth/drive.file")
        );
        credential.setSelectedAccount(account.getAccount());

        driveService = new Drive.Builder(
                AndroidHttp.newCompatibleTransport(),
                new GsonFactory(),
                credential
        ).setApplicationName("EtiquetaEmotions").build();
    }

    public void uploadImages(java.io.File rootDir) {
        new Thread(() -> {
            try {
                String rootFolderId = getOrCreateFolder(ROOT_FOLDER_NAME, null);
                if (rootFolderId == null) {
                    Log.e(TAG, "No se pudo crear la carpeta raíz.");
                    return;
                }

                uploadFolderRecursively(rootDir, rootFolderId);
                Log.i(TAG, "Exportación completada.");
            } catch (Exception e) {
                Log.e(TAG, "Error al subir imágenes", e);
            }
        }).start();
    }

    private void uploadFolderRecursively(java.io.File localDir, String parentDriveId) throws IOException {
        for (java.io.File file : Objects.requireNonNull(localDir.listFiles())) {
            if (file.isDirectory()) {
                String folderId = getOrCreateFolder(file.getName(), parentDriveId);
                uploadFolderRecursively(file, folderId);
            } else {
                uploadFileIfNotExists(file, parentDriveId);
            }
        }
    }

    private String getOrCreateFolder(String folderName, String parentId) throws IOException {
        String query = "mimeType='application/vnd.google-apps.folder' and name='" + folderName + "' and trashed=false";
        if (parentId != null) {
            query += " and '" + parentId + "' in parents";
        }

        FileList result = driveService.files().list().setQ(query).setFields("files(id, name)").execute();
        if (!result.getFiles().isEmpty()) {
            return result.getFiles().get(0).getId();
        }

        File metadata = new File();
        metadata.setName(folderName);
        metadata.setMimeType("application/vnd.google-apps.folder");
        if (parentId != null) {
            metadata.setParents(Collections.singletonList(parentId));
        }

        File folder = driveService.files().create(metadata).setFields("id").execute();
        return folder.getId();
    }

    private void uploadFileIfNotExists(java.io.File localFile, String parentId) throws IOException {
        String query = "name='" + localFile.getName() + "' and '" + parentId + "' in parents and trashed=false";
        FileList existingFiles = driveService.files().list()
                .setQ(query)
                .setFields("files(id, name, size)")
                .execute();

        for (File existing : existingFiles.getFiles()) {
            if (existing.getSize() == localFile.length()) {
                Log.i(TAG, "Ya existe: " + localFile.getName());
                return;
            }
        }

        File metadata = new File();
        metadata.setName(localFile.getName());
        metadata.setParents(Collections.singletonList(parentId));

        FileContent content = new FileContent("image/jpeg", localFile);
        driveService.files().create(metadata, content).execute();
        Log.i(TAG, "Subido: " + localFile.getName());
    }
}
