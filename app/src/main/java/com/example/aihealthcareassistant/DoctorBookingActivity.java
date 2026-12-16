package com.example.aihealthcareassistant;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class DoctorBookingActivity extends AppCompatActivity {

    private AppointmentDbHelper dbHelper;
    private ArrayAdapter<String> historyAdapter;
    private final List<String> historyItems = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor_booking);

        dbHelper = new AppointmentDbHelper(this);

        ImageButton btnBackBooking = findViewById(R.id.btnBackBooking);
        if (btnBackBooking != null) {
            btnBackBooking.setOnClickListener(v -> finish());
        }

        TextView tvBookingSpecialist = findViewById(R.id.tvBookingSpecialist);
        EditText etPatientName = findViewById(R.id.etPatientName);
        EditText etPreferredDate = findViewById(R.id.etPreferredDate);
        EditText etPreferredTime = findViewById(R.id.etPreferredTime);
        Button btnConfirmBooking = findViewById(R.id.btnConfirmBooking);
        TextView tvBookingConfirmation = findViewById(R.id.tvBookingConfirmation);

        ListView lvHistory = attachHistoryListView(tvBookingConfirmation);
        historyAdapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_list_item_1,
                historyItems
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView rowText = view.findViewById(android.R.id.text1);
                if (rowText != null) {
                    rowText.setTextColor(Color.parseColor("#102A43"));
                    rowText.setTextSize(14f);
                }
                view.setBackgroundColor(Color.WHITE);
                return view;
            }
        };
        lvHistory.setAdapter(historyAdapter);

        Intent intent = getIntent();
        String specialist = null;
        if (intent != null) {
            specialist = intent.getStringExtra(AIResultActivity.EXTRA_SPECIALIST);
            if (specialist == null || specialist.trim().isEmpty()) {
                specialist = intent.getStringExtra("specialist");
            }
        }
        if (specialist == null || specialist.trim().isEmpty()) {
            specialist = "General Physician";
        }

        final String selectedSpecialist = specialist;

        if (tvBookingSpecialist != null) {
            tvBookingSpecialist.setText("Recommended Specialist: " + selectedSpecialist);
        }

        refreshHistoryList();

        if (btnConfirmBooking != null) {
            btnConfirmBooking.setOnClickListener(v -> {
                String name = etPatientName != null ? etPatientName.getText().toString().trim() : "";
                String date = etPreferredDate != null ? etPreferredDate.getText().toString().trim() : "";
                String time = etPreferredTime != null ? etPreferredTime.getText().toString().trim() : "";

                if (name.isEmpty() || date.isEmpty() || time.isEmpty()) {
                    Toast.makeText(this, "Please fill name, date, and time", Toast.LENGTH_SHORT).show();
                    return;
                }

                long insertedId = dbHelper.insertAppointment(
                        name,
                        selectedSpecialist,
                        date,
                        time,
                        "Confirmed"
                );

                if (insertedId != -1) {
                    String confirmationText = "Appointment #" + insertedId + " Confirmed!\n"
                            + "Patient: " + name + "\n"
                            + "Specialist: " + selectedSpecialist + "\n"
                            + "Date: " + date + "\n"
                            + "Time: " + time + "\n"
                            + "Status: Confirmed";

                    if (tvBookingConfirmation != null) {
                        tvBookingConfirmation.setText(confirmationText);
                    }

                    if (etPatientName != null) etPatientName.setText("");
                    if (etPreferredDate != null) etPreferredDate.setText("");
                    if (etPreferredTime != null) etPreferredTime.setText("");

                    refreshHistoryList();
                    Toast.makeText(this, "Saved to SQLite history (#" + insertedId + ")", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Failed to save appointment", Toast.LENGTH_SHORT).show();
                }
            });

            Button btnViewHistory = new Button(this);
            btnViewHistory.setText("View Appointment History");
            btnViewHistory.setAllCaps(false);
            btnViewHistory.setTextColor(Color.WHITE);
            btnViewHistory.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#334E68")));
            btnViewHistory.setOnClickListener(v -> {
                Intent historyIntent = new Intent(DoctorBookingActivity.this, AppointmentHistoryActivity.class);
                startActivity(historyIntent);
            });

            if (btnConfirmBooking.getParent() instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) btnConfirmBooking.getParent();
                int idx = parent.indexOfChild(btnConfirmBooking);
                parent.addView(btnViewHistory, idx + 1);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHistoryList();
    }

    private ListView attachHistoryListView(TextView anchorView) {
        ListView listView = new ListView(this);
        listView.setNestedScrollingEnabled(true);
        listView.setBackgroundColor(Color.WHITE);

        ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                520
        );
        listView.setLayoutParams(params);

        if (anchorView != null && anchorView.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) anchorView.getParent();
            int index = parent.indexOfChild(anchorView);
            parent.addView(listView, index + 1);
        } else {
            View root = findViewById(android.R.id.content);
            if (root instanceof ViewGroup) {
                ((ViewGroup) root).addView(listView);
            }
        }
        return listView;
    }

    private void refreshHistoryList() {
        historyItems.clear();
        List<String> dbRows = dbHelper.getAllAppointmentsFormatted();
        if (dbRows.isEmpty()) {
            historyItems.add("No appointments saved in SQLite yet.");
        } else {
            historyItems.addAll(dbRows);
        }
        if (historyAdapter != null) {
            historyAdapter.notifyDataSetChanged();
        }
    }

    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
    }
}