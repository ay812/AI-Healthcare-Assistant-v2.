package com.example.aihealthcareassistant;

import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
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

    private static final String TAG = "SymptomCheckerDebug";

    private Interpreter tflite;
    private List<String> vocabList = new ArrayList<>();
    private Map<String, Integer> vocabIndexMap = new HashMap<>();
    private List<String> labelsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_symptom_checker);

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
        if (tflite == null || vocabList.isEmpty() || labelsList.isEmpty()) {
            return fallbackEvaluate(query);
        }

        try {
            float[][] input = new float[1][vocabList.size()];
            String cleaned = query.toLowerCase().replaceAll("[^a-z\\s]", " ");
            String[] tokens = cleaned.trim().split("\\s+");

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

            String condition = labelsList.get(bestIdx);
            int confidencePercent = Math.round(bestProb * 100f);
            String confidenceStr = confidencePercent + "%";

            return mapConditionDetails(condition, confidenceStr);
        } catch (Exception e) {
            Log.e(TAG, "TFLite inference error", e);
            Toast.makeText(this, "Inference fallback: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return fallbackEvaluate(query);
        }
    }

    private String[] mapConditionDetails(String condition, String confidence) {
        switch (condition) {
            case "Cardiac Strain / Chest Discomfort":
                return new String[]{
                        condition,
                        "High",
                        "Cardiologist",
                        "Chest discomfort or breathing changes should be evaluated promptly by a heart specialist.",
                        confidence
                };
            case "Dermatological Irritation / Rash":
                return new String[]{
                        condition,
                        "Low",
                        "Dermatologist",
                        "Skin irritation or rashes are commonly assessed for allergic, environmental, or surface causes.",
                        confidence
                };
            case "Tension Headache / Migraine":
                return new String[]{
                        condition,
                        "Moderate",
                        "Neurologist",
                        "Headaches or dizziness may relate to stress, dehydration, or neurological triggers.",
                        confidence
                };
            case "Pediatric Symptom Check":
                return new String[]{
                        condition,
                        "Moderate",
                        "Pediatrician",
                        "Children's symptoms benefit from timely pediatric review, rest, and fluid monitoring.",
                        confidence
                };
            case "Gynecological Symptom Review":
                return new String[]{
                        condition,
                        "Moderate",
                        "Gynecologist",
                        "Hormonal or pelvic symptoms can be reviewed with a specialist for personalized guidance.",
                        confidence
                };
            default:
                return new String[]{
                        "Viral Infection / Flu",
                        "Low",
                        "General Physician",
                        "This is usually caused by a virus and gets better in a few days with rest and fluids.",
                        confidence
                };
        }
    }

    private String[] fallbackEvaluate(String inputText) {
        String q = (inputText == null) ? "" : inputText.toLowerCase();
        if (q.contains("chest") || q.contains("heart") || q.contains("breath")) {
            return mapConditionDetails("Cardiac Strain / Chest Discomfort", "80%");
        } else if (q.contains("skin") || q.contains("rash") || q.contains("itch")) {
            return mapConditionDetails("Dermatological Irritation / Rash", "80%");
        } else if (q.contains("headache") || q.contains("migraine") || q.contains("dizzy")) {
            return mapConditionDetails("Tension Headache / Migraine", "80%");
        } else if (q.contains("child") || q.contains("baby") || q.contains("kid")) {
            return mapConditionDetails("Pediatric Symptom Check", "80%");
        } else if (q.contains("period") || q.contains("cramp") || q.contains("pelvic")) {
            return mapConditionDetails("Gynecological Symptom Review", "80%");
        }
        return mapConditionDetails("Viral Infection / Flu", "80%");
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