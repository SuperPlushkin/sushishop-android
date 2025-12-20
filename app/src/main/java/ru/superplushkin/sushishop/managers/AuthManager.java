package ru.superplushkin.sushishop.managers;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

public class AuthManager {

    private static AuthManager instance;
    private ApiManager apiManager;
    private SharedPreferences encryptedPrefs;

    private String tempLogin;
    private String tempPassword;


    public static synchronized AuthManager getInstance() {
        if (instance == null)
            instance = new AuthManager();
        return instance;
    }
    public void init(Context context) {

        Context appContext = context.getApplicationContext();
        this.apiManager = ApiManager.getInstance();

        try {
            MasterKey masterKey = new MasterKey.Builder(appContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();

            encryptedPrefs = EncryptedSharedPreferences.create(
                    appContext,
                "secure_auth_data",
                    masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );


        } catch (GeneralSecurityException | IOException e) {
            encryptedPrefs = appContext.getSharedPreferences("fallback_auth_data", Context.MODE_PRIVATE); // (менее безопасно)
        }
    }

    public void tryAutoLogin(AutoLoginCallback listener) {
        String login = getSavedLogin();
        String password = getSavedPassword();

        if (!isRememberMeEnabled() || login == null || password == null) {
            listener.onResult();
            logout();
            return;
        }

        apiManager.login(login, password, new ApiManager.AuthCallback() {
            @Override
            public void onSuccess(String token) {
                saveToken(token);
                listener.onResult();
            }

            @Override
            public void onError(String message) {
                listener.onResult();
            }
        });
    }
    public void loginAttempt(String login, String password, boolean rememberMe, BaseCallback listener) {
        apiManager.login(login, password, new ApiManager.AuthCallback() {
            @Override
            public void onSuccess(String token) {
                saveCredentials(login, password, rememberMe);
                listener.onSuccess();
            }

            @Override
            public void onError(String message) {
                listener.onError(message);
            }
        });
    }
    public void registerAttempt(String login, String email, String password, BaseCallback listener) {
        apiManager.register(login, email, password, new ApiManager.BaseCallback() {
            @Override
            public void onSuccess(String message) {
                listener.onSuccess();
            }

            @Override
            public void onError(String message) {
                listener.onError(message);
            }
        });
    }

    public void saveCredentials(String login, String password, boolean rememberMe) {
        if (rememberMe) {
            encryptedPrefs.edit()
                .putString("login", login)
                .putString("password", password)
                .putBoolean("remember_me", true)
                .putLong("saved_time", System.currentTimeMillis())
                .apply();

            tempLogin = null;
            tempPassword = null;
        } else {
            tempLogin = login;
            tempPassword = password;

            clearCredentialsFromPrefs();
        }
    }

    public boolean isRememberMeEnabled() {
        return encryptedPrefs.getBoolean("remember_me", false);
    }
    public String getSavedLogin() {
        if (encryptedPrefs.getBoolean("remember_me", false)) {
            return encryptedPrefs.getString("login", null);
        } else {
            return tempLogin;
        }
    }
    public String getSavedPassword() {
        if (encryptedPrefs.getBoolean("remember_me", false)) {
            return encryptedPrefs.getString("password", null);
        } else {
            return tempPassword;
        }
    }

    public String getToken() {
        return encryptedPrefs.getString("jwt_token", null);
    }
    public void saveToken(String token) {
        encryptedPrefs.edit().putString("jwt_token", token).apply();
    }

    public boolean isLoggedIn() {
        return getSavedLogin() != null && getSavedPassword() != null && getToken() != null;
    }
    public void logout() {
        clearCredentials();
        encryptedPrefs.edit().remove("jwt_token").apply();
    }

    public void clearCredentialsFromPrefs() {
        encryptedPrefs.edit()
                .remove("login")
                .remove("password")
                .remove("remember_me")
                .remove("saved_time")
                .apply();
    }
    public void clearCredentials() {
        clearCredentialsFromPrefs();

        tempLogin = null;
        tempPassword = null;
    }

    public interface AutoLoginCallback {
        void onResult();
    }
    public interface BaseCallback {
        void onSuccess();
        void onError(String message);
    }
}