package com.example.aihealthcareassistant;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class AppointmentDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "healthcare_appointments.db";
    private static final int DATABASE_VERSION = 2;

    // Table 1: Appointments
    public static final String TABLE_APPOINTMENTS = "appointments";
    public static final String COL_ID = "id";
    public static final String COL_PATIENT = "patient_name";
    public static final String COL_SPECIALIST = "specialist";
    public static final String COL_DATE = "appointment_date";
    public static final String COL_TIME = "appointment_time";
    public static final String COL_STATUS = "status";

    // Table 2: AI Symptom History
    public static final String TABLE_SYMPTOM_HISTORY = "symptom_history";
    public static final String COL_SYM_ID = "id";
    public static final String COL_SYM_INPUT = "symptom_text";
    public static final String COL_SYM_CONDITION = "predicted_condition";
    public static final String COL_SYM_SPECIALIST = "recommended_specialist";
    public static final String COL_SYM_URGENCY = "urgency_level";
    public static final String COL_SYM_DATE = "checked_at";

    public AppointmentDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE IF NOT EXISTS " + TABLE_APPOINTMENTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_PATIENT + " TEXT NOT NULL, "
                + COL_SPECIALIST + " TEXT NOT NULL, "
                + COL_DATE + " TEXT NOT NULL, "
                + COL_TIME + " TEXT NOT NULL, "
                + COL_STATUS + " TEXT NOT NULL"
                + ")";
        db.execSQL(createTableQuery);

        String createSymptomTableQuery = "CREATE TABLE IF NOT EXISTS " + TABLE_SYMPTOM_HISTORY + " ("
                + COL_SYM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_SYM_INPUT + " TEXT NOT NULL, "
                + COL_SYM_CONDITION + " TEXT NOT NULL, "
                + COL_SYM_SPECIALIST + " TEXT NOT NULL, "
                + COL_SYM_URGENCY + " TEXT NOT NULL, "
                + COL_SYM_DATE + " TEXT NOT NULL"
                + ")";
        db.execSQL(createSymptomTableQuery);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        onCreate(db);
    }

    // --- APPOINTMENTS METHODS ---

    public long insertAppointment(String patientName, String specialist, String date, String time, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_PATIENT, patientName);
        values.put(COL_SPECIALIST, specialist);
        values.put(COL_DATE, date);
        values.put(COL_TIME, time);
        values.put(COL_STATUS, status);

        long rowId = db.insert(TABLE_APPOINTMENTS, null, values);
        db.close();
        return rowId;
    }

    public List<String> getAllAppointmentsFormatted() {
        List<String> rows = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_APPOINTMENTS,
                null,
                null,
                null,
                null,
                null,
                COL_ID + " DESC"
        );

        if (cursor != null) {
            try {
                while (cursor.moveToNext()) {
                    int id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID));
                    String patient = cursor.getString(cursor.getColumnIndexOrThrow(COL_PATIENT));
                    String specialist = cursor.getString(cursor.getColumnIndexOrThrow(COL_SPECIALIST));
                    String date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE));
                    String time = cursor.getString(cursor.getColumnIndexOrThrow(COL_TIME));
                    String status = cursor.getString(cursor.getColumnIndexOrThrow(COL_STATUS));

                    String formattedRow = "#" + id + " | " + specialist + "\n"
                            + "Patient: " + patient + " • " + date + " (" + time + ")\n"
                            + "Status: " + status;
                    rows.add(formattedRow);
                }
            } finally {
                cursor.close();
            }
        }

        db.close();
        return rows;
    }

    public boolean deleteAppointmentById(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int deletedRows = db.delete(
                TABLE_APPOINTMENTS,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
        db.close();
        return deletedRows > 0;
    }

    // --- AI SYMPTOM HISTORY METHODS ---

    public long insertSymptomHistory(String symptomText, String predictedCondition, String specialist, String urgency, String checkedAt) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_SYM_INPUT, symptomText);
        values.put(COL_SYM_CONDITION, predictedCondition);
        values.put(COL_SYM_SPECIALIST, specialist);
        values.put(COL_SYM_URGENCY, urgency);
        values.put(COL_SYM_DATE, checkedAt);

        long rowId = db.insert(TABLE_SYMPTOM_HISTORY, null, values);
        db.close();
        return rowId;
    }

    public List<String> getAllSymptomHistoryFormatted() {
        List<String> rows = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_SYMPTOM_HISTORY,
                null,
                null,
                null,
                null,
                null,
                COL_SYM_ID + " DESC"
        );

        if (cursor != null) {
            try {
                while (cursor.moveToNext()) {
                    int id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_SYM_ID));
                    String input = cursor.getString(cursor.getColumnIndexOrThrow(COL_SYM_INPUT));
                    String condition = cursor.getString(cursor.getColumnIndexOrThrow(COL_SYM_CONDITION));
                    String specialist = cursor.getString(cursor.getColumnIndexOrThrow(COL_SYM_SPECIALIST));
                    String urgency = cursor.getString(cursor.getColumnIndexOrThrow(COL_SYM_URGENCY));
                    String checkedAt = cursor.getString(cursor.getColumnIndexOrThrow(COL_SYM_DATE));

                    String formattedRow = "AI Check #" + id + " | " + condition + "\n"
                            + "Symptoms: " + input + "\n"
                            + "Specialist: " + specialist + " • Urgency: " + urgency + " (" + checkedAt + ")";
                    rows.add(formattedRow);
                }
            } finally {
                cursor.close();
            }
        }

        db.close();
        return rows;
    }
}