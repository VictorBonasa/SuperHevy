package com.entrenalibre.app;

import android.content.Context;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import net.openid.appauth.*;
import org.json.JSONObject;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Explicit, user-triggered upload. SQLite remains the offline source of truth. */
public final class ConnectorSync {
    public interface Callback { void onResult(boolean success, String message); }
    private ConnectorSync() {}

    public static void upload(Context context, Db db, Callback callback) {
        try {
            MasterKey key = new MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
            String serialized = EncryptedSharedPreferences.create(context, AuthActivity.PREFS, key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
                .getString(AuthActivity.AUTH_STATE, null);
            if (serialized == null) { callback.onResult(false, "Inicia sesión antes de sincronizar"); return; }
            AuthState state = AuthState.jsonDeserialize(serialized);
            AuthorizationService auth = new AuthorizationService(context);
            state.performActionWithFreshTokens(auth, (accessToken, idToken, ex) -> {
                try {
                    EncryptedSharedPreferences.create(context, AuthActivity.PREFS, key,
                        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
                        .edit().putString(AuthActivity.AUTH_STATE, state.jsonSerializeString()).apply();
                } catch (Exception ignored) { }
                if (ex != null || accessToken == null) {
                    auth.dispose(); callback.onResult(false, "Sesión caducada. Vuelve a iniciar sesión."); return;
                }
                new Thread(() -> {
                    HttpURLConnection connection = null;
                    try {
                        JSONObject snapshot = ConnectorData.exportSnapshot(db);
                        connection = (HttpURLConnection) new URL(BuildConfig.SYNC_API_BASE_URL + "/api/v1/sync/snapshot").openConnection();
                        connection.setRequestMethod("PUT");
                        connection.setConnectTimeout(15000);
                        connection.setReadTimeout(20000);
                        connection.setDoOutput(true);
                        connection.setRequestProperty("Authorization", "Bearer " + accessToken);
                        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                        byte[] bytes = snapshot.toString().getBytes(StandardCharsets.UTF_8);
                        connection.setFixedLengthStreamingMode(bytes.length);
                        try (OutputStream out = connection.getOutputStream()) { out.write(bytes); }
                        int code = connection.getResponseCode();
                        callback.onResult(code >= 200 && code < 300,
                            code >= 200 && code < 300 ? "Copia de entrenamiento sincronizada" : "Error del servidor: HTTP " + code);
                    } catch (Exception e) { callback.onResult(false, "No se pudo conectar: " + e.getMessage()); }
                    finally { if (connection != null) connection.disconnect(); auth.dispose(); }
                }).start();
            });
        } catch (Exception e) { callback.onResult(false, "Error de autenticación segura: " + e.getMessage()); }
    }

    public static boolean isSignedIn(Context context) {
        try {
            MasterKey key = new MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
            String value = EncryptedSharedPreferences.create(context, AuthActivity.PREFS, key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
                .getString(AuthActivity.AUTH_STATE, null);
            return value != null && AuthState.jsonDeserialize(value).isAuthorized();
        } catch (Exception e) { return false; }
    }

    public static void signOut(Context context) {
        try {
            MasterKey key = new MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
            EncryptedSharedPreferences.create(context, AuthActivity.PREFS, key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM).edit().clear().apply();
        } catch (Exception ignored) { }
    }
}
