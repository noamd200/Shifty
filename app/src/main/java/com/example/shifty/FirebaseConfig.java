package com.example.shifty;

import android.content.Context;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;

public final class FirebaseConfig {
    public static final String API_KEY = "AIzaSyB4Jfg42_Y5AoaaTMUAAbGFuJlcVFX5_vg";

    public static final String APPLICATION_ID = "1:313104022842:android:5e2bbf0fdecf1437aea403";

    public static final String PROJECT_ID = "shifty-570db";

    public static final String STORAGE_BUCKET = "shifty-570db.firebasestorage.app";

    public static final String DATABASE_URL = "https://shifty-570db-default-rtdb.europe-west1.firebasedatabase.app/";

    public static void ensureInitialized(Context context) {
        if (context == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseOptions.Builder builder = new FirebaseOptions.Builder()
                    .setApiKey(API_KEY)
                    .setApplicationId(APPLICATION_ID)
                    .setProjectId(PROJECT_ID)
                    .setStorageBucket(STORAGE_BUCKET);

            if (!isBlank(DATABASE_URL)) {
                builder.setDatabaseUrl(DATABASE_URL);
            }

            FirebaseApp.initializeApp(appContext, builder.build());
        }
    }

    public static boolean isConfigured() {
        return !isBlank(API_KEY)
                && !isBlank(APPLICATION_ID)
                && !isBlank(PROJECT_ID);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}