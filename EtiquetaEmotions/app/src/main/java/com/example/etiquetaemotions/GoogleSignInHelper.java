package com.example.etiquetaemotions;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.google.android.gms.auth.api.signin.*;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Task;

public class GoogleSignInHelper {

    private static final int REQUEST_CODE_SIGN_IN = 1001;
    private static GoogleSignInAccount signedInAccount;

    public static void signIn(Activity activity) {
        GoogleSignInOptions signInOptions = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(new Scope("https://www.googleapis.com/auth/drive.file"))
                .build();

        GoogleSignInClient client = GoogleSignIn.getClient(activity, signInOptions);
        Intent signInIntent = client.getSignInIntent();
        activity.startActivityForResult(signInIntent, REQUEST_CODE_SIGN_IN);
    }

    public static GoogleSignInAccount getSignedInAccount(Context context) {
        if (signedInAccount != null) return signedInAccount;
        return GoogleSignIn.getLastSignedInAccount(context);
    }

    public static GoogleSignInAccount getSignedInAccountFromIntent(Intent data) throws ApiException {
        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
        signedInAccount = task.getResult(ApiException.class);
        return signedInAccount;
    }

    public static int getRequestCode() {
        return REQUEST_CODE_SIGN_IN;
    }
}
