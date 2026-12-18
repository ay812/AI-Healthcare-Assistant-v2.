package com.example.aihealthcareassistant;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AIResultActivity extends AppCompatActivity {

    public static final String EXTRA_SYMPTOMS = "extra_symptoms";
    public static final String EXTRA_CONDITION = "extra_condition";
    public static final String EXTRA_SPECIALIST = "extra_specialist";
    public static final String EXTRA_CONFIDENCE = "extra_confidence";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_result);

        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        TextView tvCondition = findViewById(R.id.tvPredictedCondition);
        TextView tvSubtext = findViewById(R.id.tvConditionDesc);
        TextView tvUrgency = findViewById(R.id.tvUrgencyLevel);
        TextView tvSpecialist = findViewById(R.id.tvSpecialistName);
        View doctorCard = findViewById(R.id.cardSpecialist);
        View bookButton = findViewById(R.id.btnBookAppointment);

        Intent incoming = getIntent();

        String symptoms = incoming != null ? incoming.getStringExtra(EXTRA_SYMPTOMS) : null;
        if ((symptoms == null || symptoms.trim().isEmpty()) && incoming != null) {
            symptoms = incoming.getStringExtra("symptoms");
        }
        if (symptoms == null || symptoms.trim().isEmpty()) {
            symptoms = "Symptom check via AI";
        }

        String condition = incoming != null ? incoming.getStringExtra(EXTRA_CONDITION) : null;
        if (condition == null && incoming != null) {
            condition = incoming.getStringExtra("condition");
        }

        String urgency = incoming != null ? incoming.getStringExtra("extra_urgency") : null;
        if (urgency == null && incoming != null) {
            urgency = incoming.getStringExtra("urgency");
        }

        String specialist = incoming != null ? incoming.getStringExtra(EXTRA_SPECIALIST) : null;
        if (specialist == null && incoming != null) {
            specialist = incoming.getStringExtra("specialist");
        }

        String summary = incoming != null ? incoming.getStringExtra("extra_summary") : null;

        String confidence = incoming != null ? incoming.getStringExtra(EXTRA_CONFIDENCE) : null;
        if (confidence == null || confidence.trim().isEmpty()) {
            confidence = "N/A";
        }

        Log.d("AIResultDebug", "cond=" + condition + " | spec=" + specialist + " | conf=" + confidence);

        if (tvCondition != null && condition != null && !condition.trim().isEmpty()) {
            tvCondition.setText(condition);
        }
        if (tvSubtext != null && summary != null && !summary.trim().isEmpty()) {
            tvSubtext.setText(summary);
        }
        if (tvUrgency != null && urgency != null && !urgency.trim().isEmpty()) {
            tvUrgency.setText(getString(R.string.urgency_level_format, urgency));
        }
        if (tvSpecialist != null && specialist != null && !specialist.trim().isEmpty()) {
            tvSpecialist.setText(specialist);
        }

        String finalCondition = (condition != null && !condition.trim().isEmpty())
                ? condition
                : (tvCondition != null ? tvCondition.getText().toString() : "General Check");
        String finalSpecialist = (specialist != null && !specialist.trim().isEmpty())
                ? specialist
                : (tvSpecialist != null ? tvSpecialist.getText().toString() : "General Physician");
        String finalUrgency = (urgency != null && !urgency.trim().isEmpty())
                ? urgency
                : "Moderate";
        String checkedAt = new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(new Date());

        AppointmentDbHelper dbHelper = new AppointmentDbHelper(this);
        dbHelper.insertSymptomHistory(symptoms, finalCondition, finalSpecialist, finalUrgency, checkedAt);
        dbHelper.close();

        View.OnClickListener openBookingListener = v -> {
            String targetSpecialist = (tvSpecialist != null && !tvSpecialist.getText().toString().trim().isEmpty())
                    ? tvSpecialist.getText().toString()
                    : "General Physician";
            try {
                Intent intent = new Intent(AIResultActivity.this, DoctorBookingActivity.class);
                intent.putExtra(EXTRA_SPECIALIST, targetSpecialist);
                intent.putExtra("specialist", targetSpecialist);
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, "Booking with " + targetSpecialist, Toast.LENGTH_SHORT).show();
            }
        };

        if (doctorCard != null) {
            doctorCard.setOnClickListener(openBookingListener);
        }
        if (bookButton != null) {
            bookButton.setOnClickListener(openBookingListener);
        }
    }
}