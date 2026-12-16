package com.example.aihealthcareassistant;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AppointmentHistoryActivity extends AppCompatActivity {

    private AppointmentDbHelper dbHelper;
    private ArrayAdapter<String> adapter;
    private final List<String> historyList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_appointment_history);

        dbHelper = new AppointmentDbHelper(this);

        Button btnBack = findViewById(R.id.btnBackHistory);
        ListView lvHistory = findViewById(R.id.lvAppointmentHistory);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_list_item_1,
                historyList
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView rowText = view.findViewById(android.R.id.text1);
                if (rowText != null) {
                    rowText.setTextColor(Color.parseColor("#0F1E3A"));
                    rowText.setTextSize(14f);
                }
                view.setBackgroundColor(Color.WHITE);
                return view;
            }
        };

        if (lvHistory != null) {
            lvHistory.setAdapter(adapter);
            lvHistory.setOnItemClickListener((parent, view, position, id) -> {
                String selectedItem = historyList.get(position);
                int appointmentId = extractAppointmentId(selectedItem);

                if (appointmentId == -1) {
                    Toast.makeText(this, "No saved appointment to cancel", Toast.LENGTH_SHORT).show();
                    return;
                }

                new AlertDialog.Builder(this)
                        .setTitle("Cancel Appointment #" + appointmentId)
                        .setMessage("Are you sure you want to remove this appointment from history?")
                        .setPositiveButton("Cancel / Delete", (dialog, which) -> {
                            if (dbHelper.deleteAppointmentById(appointmentId)) {
                                Toast.makeText(this, "Appointment #" + appointmentId + " removed", Toast.LENGTH_SHORT).show();
                                loadHistory();
                            } else {
                                Toast.makeText(this, "Could not delete appointment", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton("Keep", null)
                        .show();
            });
        }

        loadHistory();
    }

    private int extractAppointmentId(String itemText) {
        Matcher matcher = Pattern.compile("#(\\d+)").matcher(itemText);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException ignored) {
                return -1;
            }
        }
        return -1;
    }

    private void loadHistory() {
        historyList.clear();
        List<String> rows = dbHelper.getAllAppointmentsFormatted();
        if (rows.isEmpty()) {
            historyList.add("No appointments saved in SQLite yet.");
        } else {
            historyList.addAll(rows);
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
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