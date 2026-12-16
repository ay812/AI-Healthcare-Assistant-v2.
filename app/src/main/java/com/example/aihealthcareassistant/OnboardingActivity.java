package com.example.aihealthcareassistant;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class OnboardingActivity extends AppCompatActivity {

    private int step = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        TextView tvTitle = findViewById(R.id.tvOnboardTitle);
        TextView tvDesc = findViewById(R.id.tvOnboardDesc);
        Button btnNext = findViewById(R.id.btnNextOnboard);
        TextView tvSkip = findViewById(R.id.tvSkipOnboard);

        if (btnNext != null) {
            btnNext.setOnClickListener(v -> {
                step++;
                if (step == 1) {
                    if (tvTitle != null) tvTitle.setText("Smart AI\nSymptom Check");
                    if (tvDesc != null) tvDesc.setText("Select symptoms, duration, and severity to get instant guidance.");
                } else if (step == 2) {
                    if (tvTitle != null) tvTitle.setText("Book Specialists\nIn Seconds");
                    if (tvDesc != null) tvDesc.setText("Connect with verified specialists and track your appointments.");
                    btnNext.setText("Get Started  →");
                } else {
                    openHome();
                }
            });
        }

        if (tvSkip != null) {
            tvSkip.setOnClickListener(v -> openHome());
        }
    }

    private void openHome() {
        startActivity(new Intent(OnboardingActivity.this, LoginActivity.class));
        finish();
    }
}