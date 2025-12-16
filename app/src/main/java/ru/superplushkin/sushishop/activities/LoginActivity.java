package ru.superplushkin.sushishop.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import java.util.Objects;

import ru.superplushkin.sushishop.R;
import ru.superplushkin.sushishop.managers.AuthManager;

public class LoginActivity extends AppCompatActivity {

    private AuthManager authManager;

    private TextInputEditText loginEditText;
    private TextInputEditText passwordEditText;
    private Button loginButton;
    private TextView registerTextView;
    private TextView forgotPasswordTextView;
    private CheckBox rememberMeCheckbox;
    private ImageButton backButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        authManager = AuthManager.getInstance();

        setupActivityResultLaunchers();
        initializeViews();
        setupListeners();
    }

    private void initializeViews() {
        loginEditText = findViewById(R.id.loginEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);
        registerTextView = findViewById(R.id.registerTextView);
        forgotPasswordTextView = findViewById(R.id.forgotPasswordTextView);
        rememberMeCheckbox = findViewById(R.id.rememberMeCheckbox);
        backButton = findViewById(R.id.backButton);
    }

    private void setupListeners() {
        loginButton.setOnClickListener(v -> attemptLogin());

        registerTextView.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        forgotPasswordTextView.setOnClickListener(v -> {
            Toast.makeText(LoginActivity.this, "Восстановление пароля (в разработке)", Toast.LENGTH_SHORT).show();
        });

        backButton.setOnClickListener(v -> finish());
    }
    private void setupActivityResultLaunchers() {
        registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    if (data.hasExtra("registered_login")) {
                        String registeredLogin = data.getStringExtra("registered_login");
                        loginEditText.setText(registeredLogin);
                        loginEditText.setSelection(registeredLogin != null ? registeredLogin.length() : 0);
                    }
                }
            }
        );
    }

    private void attemptLogin() {
        String login = Objects.requireNonNull(loginEditText.getText()).toString().trim();
        String password = Objects.requireNonNull(passwordEditText.getText()).toString().trim();

        boolean isValid = true;

        if (TextUtils.isEmpty(login)) {
            loginEditText.setError("Введите логин");
            isValid = false;
        } else if (login.length() < 3) {
            loginEditText.setError("Логин должен содержать минимум 3 символа");
            isValid = false;
        }

        if (TextUtils.isEmpty(password)) {
            passwordEditText.setError("Введите пароль");
            isValid = false;
        } else if (password.length() < 6) {
            passwordEditText.setError("Пароль должен содержать минимум 6 символов");
            isValid = false;
        }

        if (!isValid)
            return;

        boolean rememberMe = rememberMeCheckbox != null && rememberMeCheckbox.isChecked();

        loginButton.setEnabled(false);
        loginButton.setText("Вход...");

        authManager.loginAttempt(login, password, rememberMe, new AuthManager.BaseCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    Toast.makeText(LoginActivity.this, "Вход выполнен успешно!", Toast.LENGTH_SHORT).show();

                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("user_login", login);
                    setResult(RESULT_OK, resultIntent);
                    finish();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    loginButton.setEnabled(true);
                    loginButton.setText("Войти");
                    Toast.makeText(LoginActivity.this, "Ошибка входа: " + message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}