package ru.superplushkin.sushishop.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import java.util.Objects;

import ru.superplushkin.sushishop.R;
import ru.superplushkin.sushishop.managers.AuthManager;

public class RegisterActivity extends AppCompatActivity {

    private AuthManager authManager;
    private TextInputEditText loginEditText;
    private TextInputEditText emailEditText;
    private TextInputEditText passwordEditText;
    private TextInputEditText confirmPasswordEditText;
    private Button registerButton;
    private TextView loginTextView;
    private ImageButton backButton;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        authManager = AuthManager.getInstance();

        initializeViews();
        setupListeners();
    }

    private void initializeViews() {
        loginEditText = findViewById(R.id.loginEditText);
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);
        registerButton = findViewById(R.id.registerButton);
        loginTextView = findViewById(R.id.loginTextView);
        backButton = findViewById(R.id.backButton);
    }

    private void setupListeners() {
        registerButton.setOnClickListener(v -> attemptRegister());
        loginTextView.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
        backButton.setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String login = Objects.requireNonNull(loginEditText.getText()).toString().trim();
        String email = Objects.requireNonNull(emailEditText.getText()).toString().trim();
        String password = Objects.requireNonNull(passwordEditText.getText()).toString().trim();
        String confirmPassword = Objects.requireNonNull(confirmPasswordEditText.getText()).toString().trim();

        boolean isValid = true;

        if (TextUtils.isEmpty(login)) {
            loginEditText.setError("Введите логин");
            isValid = false;
        } else if (login.length() < 3) {
            loginEditText.setError("Логин должен содержать минимум 3 символа");
            isValid = false;
        }

        if (TextUtils.isEmpty(email)) {
            emailEditText.setError("Введите email");
            isValid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError("Введите корректный email");
            isValid = false;
        }

        if (TextUtils.isEmpty(password)) {
            passwordEditText.setError("Введите пароль");
            isValid = false;
        } else if (password.length() < 6) {
            passwordEditText.setError("Пароль должен содержать минимум 6 символов");
            isValid = false;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordEditText.setError("Подтвердите пароль");
            isValid = false;
        } else if (!password.equals(confirmPassword)) {
            confirmPasswordEditText.setError("Пароли не совпадают");
            isValid = false;
        }

        if (!isValid)
            return;

        registerButton.setEnabled(false);
        registerButton.setText("Регистрация...");

        authManager.registerAttempt(login, email, password, new AuthManager.BaseCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    registerButton.setEnabled(true);
                    registerButton.setText("Зарегистрироваться");

                    Toast.makeText(RegisterActivity.this, "Подтвердите активацию аккаунта.\nВам придет сообщение на почту", Toast.LENGTH_LONG).show();

                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("registered_login", login);
                    setResult(RESULT_OK, resultIntent);
                    finish();
                });
            }

            @Override
            public void onError(String errorMessage) {
                runOnUiThread(() -> {
                    registerButton.setEnabled(true);
                    registerButton.setText("Зарегистрироваться");
                    Toast.makeText(RegisterActivity.this, "Ошибка регистрации: " + errorMessage, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}