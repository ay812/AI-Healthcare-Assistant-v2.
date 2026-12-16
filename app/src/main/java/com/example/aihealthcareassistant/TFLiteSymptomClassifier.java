package com.example.aihealthcareassistant;

import android.content.Context;
import android.content.res.AssetFileDescriptor;

import org.json.JSONArray;
import org.json.JSONObject;
import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TFLiteSymptomClassifier {

    public static class ClassificationResult {
        public final String condition;
        public final String specialist;
        public final float confidence;

        public ClassificationResult(String condition, String specialist, float confidence) {
            this.condition = condition;
            this.specialist = specialist;
            this.confidence = confidence;
        }
    }

    private final Interpreter interpreter;
    private final Map<String, Integer> vocab = new HashMap<>();
    private final float[] idf;
    private final List<String> classes = new ArrayList<>();
    private final int inputSize;

    public TFLiteSymptomClassifier(Context context) throws Exception {
        JSONObject meta = new JSONObject(loadAssetAsString(context, "model_metadata.json"));

        JSONObject vocabObj = meta.getJSONObject("vocabulary");
        JSONArray keys = vocabObj.names();
        if (keys != null) {
            for (int i = 0; i < keys.length(); i++) {
                String term = keys.getString(i);
                vocab.put(term, vocabObj.getInt(term));
            }
        }

        JSONArray idfArr = meta.getJSONArray("idf");
        this.inputSize = idfArr.length();
        this.idf = new float[inputSize];
        for (int i = 0; i < inputSize; i++) {
            this.idf[i] = (float) idfArr.getDouble(i);
        }

        JSONArray clsArr = meta.getJSONArray("classes");
        for (int i = 0; i < clsArr.length(); i++) {
            classes.add(clsArr.getString(i));
        }

        interpreter = new Interpreter(loadModelFile(context, "smart_symptom_model.tflite"));
    }

    public ClassificationResult predict(String rawText) {
        float[] vector = buildTfIdfVector(rawText);
        float[][] input = new float[1][inputSize];
        input[0] = vector;

        float[][] output = new float[1][classes.size()];
        interpreter.run(input, output);

        float[] probs = output[0];
        int bestIdx = 0;
        float bestProb = probs[0];
        for (int i = 1; i < probs.length; i++) {
            if (probs[i] > bestProb) {
                bestProb = probs[i];
                bestIdx = i;
            }
        }

        String rawLabel = (bestIdx < classes.size())
                ? classes.get(bestIdx)
                : "General Checkup | General Physician";

        String condition = rawLabel;
        String specialist = "General Physician";

        if (rawLabel.contains("|")) {
            String[] parts = rawLabel.split("\\|");
            condition = parts[0].trim();
            specialist = parts[1].trim();
        }

        return new ClassificationResult(condition, specialist, bestProb * 100f);
    }

    private float[] buildTfIdfVector(String text) {
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9\\s]", " ").trim();
        String[] tokens = cleaned.isEmpty() ? new String[0] : cleaned.split("\\s+");

        Map<Integer, Integer> counts = new HashMap<>();
        int totalTerms = 0;

        for (String tok : tokens) {
            Integer idx = vocab.get(tok);
            if (idx != null) {
                counts.put(idx, counts.getOrDefault(idx, 0) + 1);
                totalTerms++;
            }
        }

        for (int i = 0; i < tokens.length - 1; i++) {
            String bigram = tokens[i] + " " + tokens[i + 1];
            Integer idx = vocab.get(bigram);
            if (idx != null) {
                counts.put(idx, counts.getOrDefault(idx, 0) + 1);
                totalTerms++;
            }
        }

        float[] vec = new float[inputSize];
        if (totalTerms == 0) {
            return vec;
        }

        double normSq = 0.0;
        for (Map.Entry<Integer, Integer> entry : counts.entrySet()) {
            int idx = entry.getKey();
            float tf = (float) entry.getValue() / (float) totalTerms;
            float val = tf * idf[idx];
            vec[idx] = val;
            normSq += val * val;
        }

        if (normSq > 0.0) {
            float norm = (float) Math.sqrt(normSq);
            for (int i = 0; i < inputSize; i++) {
                vec[i] = vec[i] / norm;
            }
        }
        return vec;
    }

    private MappedByteBuffer loadModelFile(Context context, String fileName) throws IOException {
        AssetFileDescriptor fileDescriptor = context.getAssets().openFd(fileName);
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    private String loadAssetAsString(Context context, String fileName) throws IOException {
        InputStream is = context.getAssets().open(fileName);
        int size = is.available();
        byte[] buffer = new byte[size];
        int read = is.read(buffer);
        is.close();
        return new String(buffer, 0, Math.max(0, read), StandardCharsets.UTF_8);
    }

    public void close() {
        interpreter.close();
    }
}