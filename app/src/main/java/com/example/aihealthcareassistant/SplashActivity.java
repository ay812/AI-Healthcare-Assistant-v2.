package com.example.aihealthcareassistant;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable goNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        goNext = () -> {
            if (!isFinishing() && !isDestroyed()) {
                startActivity(new Intent(SplashActivity.this, OnboardingActivity.class));
                finish();
            }
        };
        handler.postDelayed(goNext, 1800);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (goNext != null) {
            handler.removeCallbacks(goNext);
        }
    }
}