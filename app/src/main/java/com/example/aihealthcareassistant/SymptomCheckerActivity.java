package com.example.aihealthcareassistant;

import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SymptomCheckerActivity extends AppCompatActivity {

    public static final String EXTRA_CATEGORY = "extra_category";
    private static final String TAG = "SymptomCheckerDebug";

    private Interpreter tflite;
    private List<String> vocabList = new ArrayList<>();
    private Map<String, Integer> vocabIndexMap = new HashMap<>();
    private List<String> labelsList = new ArrayList<>();
    private String selectedCategory = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_symptom_checker);

        Intent incomingIntent = getIntent();
        if (incomingIntent != null) {
            String cat = incomingIntent.getStringExtra(EXTRA_CATEGORY);
            if (cat == null || cat.trim().isEmpty()) {
                cat = incomingIntent.getStringExtra("selected_category");
            }
            if (cat != null) {
                selectedCategory = normalizeCategory(cat.trim());
            }
        }

        int categoryViewId = getResources().getIdentifier("tvSelectedCategory", "id", getPackageName());
        if (categoryViewId != 0) {
            View vCat = findViewById(categoryViewId);
            if (vCat instanceof TextView && !selectedCategory.isEmpty()) {
                ((TextView) vCat).setText("Category: " + selectedCategory);
            }
        }

        initModelResources();

        View btnBack = findViewById(R.id.btnBackSymptom);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        EditText etSymptoms = findViewById(R.id.etSymptoms);
        View btnCheck = findViewById(R.id.btnCheckSymptoms);

        if (btnCheck != null) {
            btnCheck.setOnClickListener(v -> {
                String query = (etSymptoms != null)
                        ? etSymptoms.getText().toString().trim()
                        : "";

                if (query.isEmpty()) {
                    Toast.makeText(this, "Please enter your symptoms first", Toast.LENGTH_SHORT).show();
                    return;
                }

                String[] result = predictWithTflite(query);

                try {
                    Intent intent = new Intent(SymptomCheckerActivity.this, AIResultActivity.class);
                    intent.putExtra(AIResultActivity.EXTRA_SYMPTOMS, query);
                    intent.putExtra(AIResultActivity.EXTRA_CONDITION, result[0]);
                    intent.putExtra("extra_urgency", result[1]);
                    intent.putExtra(AIResultActivity.EXTRA_SPECIALIST, result[2]);
                    intent.putExtra("extra_summary", result[3]);
                    intent.putExtra(AIResultActivity.EXTRA_CONFIDENCE, result[4]);
                    intent.putExtra(EXTRA_CATEGORY, selectedCategory);

                    Log.d(TAG, "cat=" + selectedCategory
                            + " | q=" + query
                            + " | cond=" + result[0]
                            + " | spec=" + result[2]
                            + " | conf=" + result[4]);

                    startActivity(intent);
                } catch (Exception e) {
                    Log.e(TAG, "Failed to open AIResultActivity", e);
                    Toast.makeText(this, "Error opening result screen: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        } else {
            Toast.makeText(this, "Analyze button not found in layout", Toast.LENGTH_SHORT).show();
        }
    }

    private void initModelResources() {
        try {
            vocabList = readAssetLines("vocab.txt");
            vocabIndexMap.clear();
            for (int i = 0; i < vocabList.size(); i++) {
                vocabIndexMap.put(vocabList.get(i).toLowerCase(), i);
            }

            labelsList = readAssetLines("labels.txt");
            tflite = new Interpreter(loadModelFile("smart_symptom_model.tflite"));
            Log.d(TAG, "TFLite loaded. Vocab: " + vocabList.size() + ", Labels: " + labelsList.size());
        } catch (Exception e) {
            Log.e(TAG, "Error initializing TFLite model", e);
            Toast.makeText(this, "TFLite init fallback: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private List<String> readAssetLines(String fileName) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(getAssets().open(fileName)))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    lines.add(trimmed);
                }
            }
        }
        return lines;
    }

    private MappedByteBuffer loadModelFile(String modelName) throws IOException {
        AssetFileDescriptor fileDescriptor = getAssets().openFd(modelName);
        try (FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor())) {
            FileChannel fileChannel = inputStream.getChannel();
            long startOffset = fileDescriptor.getStartOffset();
            long declaredLength = fileDescriptor.getDeclaredLength();
            return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
        }
    }

    private String[] predictWithTflite(String query) {
        String cleaned = query.toLowerCase().replaceAll("[^a-z\\s]", " ").replaceAll("\\s+", " ").trim();

        if (tflite == null || vocabList.isEmpty() || labelsList.isEmpty()) {
            return fallbackEvaluate(cleaned);
        }

        try {
            float[][] input = new float[1][vocabList.size()];
            String[] tokens = cleaned.isEmpty() ? new String[0] : cleaned.split("\\s+");

            for (String token : tokens) {
                Integer idx = vocabIndexMap.get(token);
                if (idx != null && idx >= 0 && idx < vocabList.size()) {
                    input[0][idx] = 1.0f;
                }
            }

            float[][] output = new float[1][labelsList.size()];
            tflite.run(input, output);

            int bestIdx = 0;
            float bestProb = output[0][0];
            for (int i = 1; i < output[0].length; i++) {
                if (output[0][i] > bestProb) {
                    bestProb = output[0][i];
                    bestIdx = i;
                }
            }

            String rawLabel = labelsList.get(bestIdx);
            String targetCategory = normalizeCategory(rawLabel);

            boolean isCardiacEmergency = hasAny(cleaned,
                    "chest pain", "shortness of breath", "heart attack", "radiating", "seene mein dard");

            if (!selectedCategory.isEmpty() && !isCardiacEmergency) {
                boolean keywordsMatch = matchesCategoryKeywords(selectedCategory, cleaned);
                if (keywordsMatch || (!targetCategory.equals(selectedCategory) && bestProb < 0.70f)) {
                    targetCategory = selectedCategory;
                }
            }

            int confidencePercent = Math.max(1, Math.min(99, Math.round(bestProb * 100f)));
            String confidenceStr = confidencePercent + "%";

            String subCondition = refineSubCondition(targetCategory, cleaned);
            return buildDetailsForCategory(targetCategory, subCondition, confidenceStr, cleaned);
        } catch (Exception e) {
            Log.e(TAG, "TFLite inference error", e);
            Toast.makeText(this, "Inference fallback: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return fallbackEvaluate(cleaned);
        }
    }

    private String refineSubCondition(String category, String text) {
        switch (category) {
            case "Cardiologist":
                if (hasAny(text, "bp", "blood pressure", "hypertension")) {
                    return "Elevated Blood Pressure / Hypertension";
                }
                if (hasAny(text, "heartbeat", "palpitation", "skipping", "fast heart")) {
                    return "Palpitations / Heart Rhythm Check";
                }
                if (hasAny(text, "shortness of breath", "breathless", "sans phool")) {
                    return "Exertional Dyspnea / Cardiac Check";
                }
                return "Cardiac Strain / Chest Discomfort";

            case "Dermatologist":
                if (hasAny(text, "acne", "pimple", "dane")) {
                    return "Acne / Follicular Inflammation";
                }
                if (hasAny(text, "eczema", "dry", "cracked")) {
                    return "Eczema / Dry Dermatitis";
                }
                if (hasAny(text, "hives", "bumps", "ringworm")) {
                    return "Urticaria / Fungal Patch Check";
                }
                return "Dermatological Irritation / Rash";

            case "Neurologist":
                if (hasAny(text, "migraine", "light sensitivity", "blurred")) {
                    return "Migraine Episode";
                }
                if (hasAny(text, "numb", "tingling", "balance", "spinning")) {
                    return "Neurological Sensory / Vertigo Check";
                }
                return "Tension Headache / Migraine";

            case "Pediatrician":
                if (hasAny(text, "vomit", "diarrhea", "dehydration", "ulti")) {
                    return "Pediatric GI / Hydration Check";
                }
                if (hasAny(text, "wheezing", "cough", "ear pain")) {
                    return "Pediatric Respiratory / ENT Check";
                }
                return "Pediatric Symptom Check";

            case "Gynecologist":
                if (hasAny(text, "bleeding", "irregular", "period")) {
                    return "Menstrual Cycle Irregularity";
                }
                if (hasAny(text, "discharge", "itching")) {
                    return "Gynecological Infection / Irritation";
                }
                return "Gynecological Symptom Review";

            default:
                if (hasAny(text, "throat", "runny nose", "cough", "gala")) {
                    return "Upper Respiratory Viral Symptoms";
                }
                if (hasAny(text, "stomach", "nausea", "upset")) {
                    return "Acute Gastritis / Viral GI";
                }
                return "Viral Infection / Flu";
        }
    }

    private String[] buildDetailsForCategory(String category, String condition, String confidence, String text) {
        switch (category) {
            case "Cardiologist":
                String urgency = hasAny(text, "chest pain", "radiating", "shortness of breath", "heart attack")
                        ? "High" : "Moderate";
                String summary = condition.contains("Blood Pressure")
                        ? "High BP with dizziness needs regular BP monitoring and cardiac evaluation."
                        : "Chest discomfort, rhythm changes, or breathing issues should be checked promptly by a cardiologist.";
                return new String[]{condition, urgency, "Cardiologist", summary, confidence};

            case "Dermatologist":
                return new String[]{
                        condition,
                        "Low",
                        "Dermatologist",
                        "Skin symptoms vary by trigger; avoid scratching and get an in-person skin exam.",
                        confidence
                };

            case "Neurologist":
                String neuroUrgency = hasAny(text, "numb", "tingling", "balance") ? "High" : "Moderate";
                return new String[]{
                        condition,
                        neuroUrgency,
                        "Neurologist",
                        "Headaches, dizziness, or sensory changes warrant neurological assessment.",
                        confidence
                };

            case "Pediatrician":
                String pedUrgency = hasAny(text, "dehydration", "wheezing", "breath") ? "High" : "Moderate";
                return new String[]{
                        condition,
                        pedUrgency,
                        "Pediatrician",
                        "Monitor fluids, temperature, and breathing closely; consult a pediatrician.",
                        confidence
                };

            case "Gynecologist":
                return new String[]{
                        condition,
                        "Moderate",
                        "Gynecologist",
                        "Pelvic or cycle-related symptoms are best reviewed with a gynecologist.",
                        confidence
                };

            default:
                return new String[]{
                        condition,
                        "Low",
                        "General Physician",
                        "Rest, hydration, and symptom tracking help; see a physician if fever persists.",
                        confidence
                };
        }
    }

    private String normalizeCategory(String cat) {
        if (cat == null) return "";
        String c = cat.toLowerCase().trim();
        if (c.contains("gyne")) return "Gynecologist";
        if (c.contains("derm") || c.contains("skin")) return "Dermatologist";
        if (c.contains("cardio") || c.contains("heart")) return "Cardiologist";
        if (c.contains("neuro") || c.contains("brain")) return "Neurologist";
        if (c.contains("pedia") || c.contains("child")) return "Pediatrician";
        if (c.contains("general") || c.contains("physician")) return "General Physician";
        return cat.trim();
    }

    private boolean matchesCategoryKeywords(String category, String text) {
        switch (category) {
            case "Gynecologist":
                return hasAny(text, "cramps", "cramp", "period", "pelvic", "bleeding", "pregnancy", "discharge");
            case "Dermatologist":
                return hasAny(text, "rash", "itch", "itching", "skin", "acne", "redness", "dry", "dane", "khujli");
            case "Cardiologist":
                return hasAny(text, "chest", "heart", "heartbeat", "palpitation", "bp", "pressure", "seene");
            case "Neurologist":
                return hasAny(text, "headache", "migraine", "dizzy", "dizziness", "numb", "tingling", "chakkar");
            case "Pediatrician":
                return hasAny(text, "child", "baby", "infant", "kid", "ear pain", "bachay", "ulti");
            case "General Physician":
                return hasAny(text, "fever", "cough", "cold", "throat", "flu", "fatigue", "body ache", "bukhar");
            default:
                return false;
        }
    }

    private boolean hasAny(String text, String... words) {
        for (String w : words) {
            if (text.contains(w)) return true;
        }
        return false;
    }

    private String[] fallbackEvaluate(String q) {
        String cat = "General Physician";
        if (hasAny(q, "chest", "heart", "breath", "bp", "pressure")) cat = "Cardiologist";
        else if (hasAny(q, "skin", "rash", "itch", "acne")) cat = "Dermatologist";
        else if (hasAny(q, "headache", "migraine", "dizzy", "numb")) cat = "Neurologist";
        else if (hasAny(q, "child", "baby", "kid")) cat = "Pediatrician";
        else if (hasAny(q, "period", "cramp", "pelvic")) cat = "Gynecologist";

        String sub = refineSubCondition(cat, q);
        return buildDetailsForCategory(cat, sub, "80%", q);
    }

    @Override
    protected void onDestroy() {
        if (tflite != null) {
            tflite.close();
            tflite = null;
        }
        super.onDestroy();
    }
}