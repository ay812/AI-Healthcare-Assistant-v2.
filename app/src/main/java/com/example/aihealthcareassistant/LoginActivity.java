package com.example.aihealthcareassistant;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private boolean isPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        EditText etEmail = findViewById(R.id.etLoginEmail);
        EditText etPassword = findViewById(R.id.etLoginPassword);
        TextView tvTogglePassword = findViewById(R.id.tvTogglePassword);
        Button btnSignIn = findViewById(R.id.btnSignIn);
        Button btnQuickDemo = findViewById(R.id.btnQuickDemo);

        if (tvTogglePassword != null && etPassword != null) {
            tvTogglePassword.setOnClickListener(v -> {
                isPasswordVisible = !isPasswordVisible;
                if (isPasswordVisible) {
                    etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                    tvTogglePassword.setText("Hide");
                } else {
                    etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                    tvTogglePassword.setText("Show");
                }
                etPassword.setSelection(etPassword.getText().length());
            });
        }

        if (btnSignIn != null) {
            btnSignIn.setOnClickListener(v -> {
                String email = etEmail != null ? etEmail.getText().toString().trim() : "";
                String password = etPassword != null ? etPassword.getText().toString().trim() : "";

                if (email.isEmpty()) {
                    if (etEmail != null) etEmail.setError("Please enter email or username");
                    return;
                }
                if (password.isEmpty()) {
                    if (etPassword != null) etPassword.setError("Please enter password");
                    return;
                }

                saveUserSession(email);
                Toast.makeText(this, "Signed in successfully", Toast.LENGTH_SHORT).show();
                openNextScreen();
            });
        }

        if (btnQuickDemo != null) {
            btnQuickDemo.setOnClickListener(v -> {
                saveUserSession("Aymen");
                Toast.makeText(this, "Welcome, Aymen!", Toast.LENGTH_SHORT).show();
                openNextScreen();
            });
        }
    }

    private void saveUserSession(String identifier) {
        SharedPreferences prefs = getSharedPreferences("PatientSession", MODE_PRIVATE);
        prefs.edit()
                .putString("user_identifier", identifier)
                .putBoolean("is_logged_in", true)
                .apply();
    }

    private void openNextScreen() {
        // Agar aapka home/dashboard screen MainActivity hai to usay rakhein,
        // ya SymptomCheckerActivity par bhejna ho to MainActivity.class ki jagah SymptomCheckerActivity.class likh dein.
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}