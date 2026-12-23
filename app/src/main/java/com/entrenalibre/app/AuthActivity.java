package com.entrenalibre.app;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import net.openid.appauth.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** OIDC Authorization Code + PKCE login for the optional cloud connector. */
public class AuthActivity extends Activity {
    static final String REDIRECT_URI = "com.superhevy.app:/oauth2redirect";
    static final String CLIENT_ID = "superhevy-android";
    static final String PREFS = "superhevy_auth";
    static final String AUTH_STATE = "auth_state";
    private AuthorizationService service;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        service = new AuthorizationService(this);
        if (getIntent() != null && (AuthorizationResponse.fromIntent(getIntent()) != null || AuthorizationException.fromIntent(getIntent()) != null)) handleRedirect(getIntent());
        else discoverAndAuthorize();
    }

    private void discoverAndAuthorize() {
        AuthorizationServiceConfiguration.fetchFromIssuer(
            android.net.Uri.parse(BuildConfig.OIDC_ISSUER),
            (config, ex) -> {
                if (ex != null || config == null) { fail("No se pudo descubrir el proveedor OIDC"); return; }
                AuthorizationRequest request = new AuthorizationRequest.Builder(
                    config, CLIENT_ID, ResponseTypeValues.CODE, android.net.Uri.parse(REDIRECT_URI))
                    .setScope("openid profile email superhevy-api")
                    .setCodeVerifier(CodeVerifierUtil.generateRandomCodeVerifier())
                    .build();
                service.performAuthorizationRequest(request,
                    PendingIntent.getActivity(this, 0, new Intent(this, AuthActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE),
                    PendingIntent.getActivity(this, 1, new Intent(this, AuthActivity.class)
                        .putExtra("auth_cancelled", true), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            });
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && (AuthorizationResponse.fromIntent(intent) != null || AuthorizationException.fromIntent(intent) != null)) handleRedirect(intent);
    }

    private void handleRedirect(Intent intent) {
        AuthorizationResponse response = AuthorizationResponse.fromIntent(intent);
        AuthorizationException error = AuthorizationException.fromIntent(intent);
        if (response == null) { fail(error == null ? "Autenticación cancelada" : error.errorDescription); return; }
        AuthorizationServiceConfiguration config = response.request.configuration;
        TokenRequest tokenRequest = response.createTokenExchangeRequest();
        service.performTokenRequest(tokenRequest, (tokens, ex) -> {
            if (ex != null || tokens == null) { fail("No se pudo obtener el token"); return; }
            AuthState authState = new AuthState(config);
            authState.update(response, null);
            authState.update(tokens, null);
            try {
                MasterKey key = new MasterKey.Builder(this).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
                EncryptedSharedPreferences.create(this, PREFS, key,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
                    .edit().putString(AUTH_STATE, authState.jsonSerializeString()).apply();
                setResult(RESULT_OK);
                Toast.makeText(this, "Cuenta conectada", Toast.LENGTH_SHORT).show();
                finish();
            } catch (Exception e) { fail("No se pudo guardar la sesión segura"); }
        });
    }

    private void fail(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        setResult(RESULT_CANCELED);
        finish();
    }

    @Override protected void onDestroy() {
        if (service != null) service.dispose();
        super.onDestroy();
    }
}
