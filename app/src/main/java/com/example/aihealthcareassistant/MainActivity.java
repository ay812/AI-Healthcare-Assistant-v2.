package com.example.aihealthcareassistant;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NestedScrollView scrollView = findViewById(R.id.nestedScrollMain);

        View quickAiCard = findViewById(R.id.cardQuickCheckup);
        if (quickAiCard != null) {
            quickAiCard.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, SymptomCheckerActivity.class);
                startActivity(intent);
            });
        }

        bindCategory(R.id.cardCardiologist, "Cardiologist");
        bindCategory(R.id.cardDermatologist, "Dermatologist");
        bindCategory(R.id.cardNeurologist, "Neurologist");
        bindCategory(R.id.cardPediatrician, "Pediatrician");
        bindCategory(R.id.cardGeneralPhysician, "General Physician");
        bindCategory(R.id.cardGynecologist, "Gynecologist");

        View navMenu = findViewById(R.id.btnNavMenu);
        if (navMenu != null) {
            navMenu.setOnClickListener(v ->
                    Toast.makeText(this, "HealthAI Dashboard", Toast.LENGTH_SHORT).show());
        }

        View notificationsBtn = findViewById(R.id.btnNotifications);
        if (notificationsBtn != null) {
            notificationsBtn.setOnClickListener(v ->
                    Toast.makeText(this, "Upcoming: Mon, Dec 8 • 10:30 AM", Toast.LENGTH_SHORT).show());
        }

        View seeAllBtn = findViewById(R.id.tvSeeAllSpecialists);
        if (seeAllBtn != null) {
            seeAllBtn.setOnClickListener(v -> openDoctorBooking("All Specialists"));
        }

        View appointmentCard = findViewById(R.id.cardUpcomingAppointment);
        if (appointmentCard != null) {
            appointmentCard.setOnClickListener(v -> openDoctorBooking("Dr. Sarah Khan"));
        }

        View avatarCard = findViewById(R.id.cardAvatar);
        if (avatarCard != null) {
            avatarCard.setOnClickListener(v -> showProfileDialog());
        }

        View historyOne = findViewById(R.id.cardHistoryItemOne);
        if (historyOne != null) {
            historyOne.setOnClickListener(v -> showHistoryDetailDialog(
                    "Dr. Bilal Ahmed • General Physician",
                    "Nov 24 • Routine AI & Clinic Checkup",
                    "General Physician"
            ));
        }

        View historyTwo = findViewById(R.id.cardHistoryItemTwo);
        if (historyTwo != null) {
            historyTwo.setOnClickListener(v -> showHistoryDetailDialog(
                    "Dr. Ayesha Tariq • Dermatologist",
                    "Nov 10 • Skin Screening Follow-up",
                    "Dermatologist"
            ));
        }

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavView);
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_home) {
                    if (scrollView != null) {
                        scrollView.smoothScrollTo(0, 0);
                    }
                    return true;
                } else if (id == R.id.nav_appointments) {
                    openDoctorBooking("General Physician");
                    return true;
                } else if (id == R.id.nav_history) {
                    View historyCard = findViewById(R.id.cardHistoryItemOne);
                    if (scrollView != null && historyCard != null) {
                        scrollView.post(() -> scrollView.smoothScrollTo(0, historyCard.getTop()));
                    }
                    Toast.makeText(this, "Showing Appointment History", Toast.LENGTH_SHORT).show();
                    return true;
                } else if (id == R.id.nav_profile) {
                    showProfileDialog();
                    return true;
                }
                return false;
            });
        }
    }

    private void bindCategory(int viewId, String specialist) {
        View categoryView = findViewById(viewId);
        if (categoryView != null) {
            categoryView.setOnClickListener(v -> openDoctorBooking(specialist));
        }
    }

    private void openDoctorBooking(String specialist) {
        try {
            Intent intent = new Intent(MainActivity.this, DoctorBookingActivity.class);
            intent.putExtra(AIResultActivity.EXTRA_SPECIALIST, specialist);
            intent.putExtra("specialist", specialist);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Opening booking for " + specialist, Toast.LENGTH_SHORT).show();
        }
    }

    private void showHistoryDetailDialog(String doctorAndRole, String visitInfo, String specialist) {
        new AlertDialog.Builder(this)
                .setTitle("Completed Visit (Done)")
                .setMessage(doctorAndRole + "\n" + visitInfo + "\nStatus: Completed")
                .setPositiveButton("Book Follow-up", (dialog, which) -> openDoctorBooking(specialist))
                .setNegativeButton("Close", null)
                .show();
    }

    private void showProfileDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Patient Profile")
                .setMessage("Name: Aymen\nApp: HealthAI Assistant\nCompleted Checkups: 2")
                .setPositiveButton("AI Checkup", (dialog, which) ->
                        startActivity(new Intent(MainActivity.this, SymptomCheckerActivity.class)))
                .setNegativeButton("Close", null)
                .show();
    }
}