package ru.superplushkin.sushishop.managers;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

public class AuthManager {

    private static AuthManager instance;
    private ApiManager apiManager;
    private SharedPreferences encryptedPrefs;
    private Context appContext;

    private String tempLogin;
    private String tempPassword;


    public static synchronized AuthManager getInstance() {
        if (instance == null)
            instance = new AuthManager();
        return instance;
    }
    public void init(Context context) {
        try {
            this.appContext = context.getApplicationContext();
            this.apiManager = ApiManager.getInstance();

            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            encryptedPrefs = EncryptedSharedPreferences.create(
                    "secure_auth_data",
                    masterKeyAlias,
                    appContext,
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
            String encryptedPassword = encrypt(password);
            encryptedPrefs.edit()
                .putString("login", login)
                .putString("password", encryptedPassword)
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
            String encrypted = encryptedPrefs.getString("password", null);
            return encrypted != null ? decrypt(encrypted) : null;
        } else {
            return tempPassword;
        }
    }
    public long getSavedTime() {
        return encryptedPrefs.getLong("saved_time", 0);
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


    // Простое шифрование (Base64 для примера, в продакшене используй AES)
    private String encrypt(String data) {
        try {
            return Base64.encodeToString(data.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
        } catch (Exception e) {
            return data; // Fallback
        }
    }
    private String decrypt(String encrypted) {
        try {
            byte[] decoded = Base64.decode(encrypted, Base64.NO_WRAP);
            return new String(decoded, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return encrypted; // Fallback
        }
    }

    public boolean isDataTooOld(long maxAgeDays) {
        long savedTime = getSavedTime();
        if (savedTime == 0) return false;

        long maxAgeMillis = maxAgeDays * 24 * 60 * 60 * 1000L;
        return (System.currentTimeMillis() - savedTime) > maxAgeMillis;
    }

    public interface AutoLoginCallback {
        void onResult();
    }
    public interface BaseCallback {
        void onSuccess();
        void onError(String message);
    }
}