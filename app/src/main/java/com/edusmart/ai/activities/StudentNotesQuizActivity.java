package com.edusmart.ai.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.edusmart.ai.services.GeminiAIService;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import io.noties.markwon.Markwon;

import java.util.HashMap;
import java.util.Map;

public class StudentNotesQuizActivity extends AppCompatActivity {

    private EditText etTopic;
    private Spinner spinnerContentType;
    private Spinner spinnerDifficulty;
    private Button btnGenerate;
    private ProgressBar progressBar;
    private TextView tvGeneratedContent;

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;
    private Markwon markwon;

    private String lastGeneratedContent = "";
    private String lastTopic = "";
    private String lastContentType = "";
    private String lastDifficulty = "";

    private Button btnSaveMaterial;
    private boolean isSaving = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_notes_quiz);

        initializeViews();

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        markwon = Markwon.create(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnSaveMaterial.setOnClickListener(v -> saveGeneratedMaterial());

        setupSpinners();

        btnGenerate.setOnClickListener(v -> generateStudyMaterial());
    }

    private void initializeViews() {

        etTopic = findViewById(R.id.etTopic);

        spinnerContentType = findViewById(R.id.spinnerContentType);

        spinnerDifficulty = findViewById(R.id.spinnerDifficulty);

        btnGenerate = findViewById(R.id.btnGenerate);

        progressBar = findViewById(R.id.progressBar);

        tvGeneratedContent = findViewById(R.id.tvGeneratedContent);

        btnSaveMaterial = findViewById(R.id.btnSaveMaterial);
    }

    private void setupSpinners() {

        String[] contentTypes = {
                "Study Notes",
                "Multiple Choice Quiz"
        };

        String[] difficulties = {
                "Easy",
                "Medium",
                "Hard"
        };

        ArrayAdapter<String> contentAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        contentTypes
                );

        contentAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerContentType.setAdapter(contentAdapter);

        ArrayAdapter<String> difficultyAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        difficulties
                );

        difficultyAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerDifficulty.setAdapter(difficultyAdapter);
    }

    private void generateStudyMaterial() {

        String topic = etTopic.getText().toString().trim();

        if (topic.isEmpty()) {

            etTopic.setError("Please enter a topic");

            etTopic.requestFocus();

            return;
        }

        String contentType =
                spinnerContentType.getSelectedItem().toString();

        String difficulty =
                spinnerDifficulty.getSelectedItem().toString();

        lastTopic = topic;
        lastContentType = contentType;
        lastDifficulty = difficulty;

        lastGeneratedContent = "";

        String prompt;

        if (contentType.equals("Study Notes")) {

            prompt = "Create clear, structured university-level study notes "
                    + "about: " + topic
                    + ". Difficulty level: " + difficulty
                    + ". Include an introduction, important concepts, "
                    + "examples, and a short summary. "
                    + "Use Markdown headings and bullet points.";

        } else {

            prompt = "Create 10 multiple-choice questions about: " + topic
                    + ". Difficulty level: " + difficulty
                    + ". Each question must have four options (A, B, C, D). "
                    + "Identify the correct answer and provide a short explanation. "
                    + "Use Markdown formatting and number all questions.";
        }

        setLoading(true);

        btnSaveMaterial.setVisibility(View.GONE);

        tvGeneratedContent.setText(
                "Generating your study material..."
        );

        GeminiAIService.getInstance().generateResponse(
                prompt,
                new GeminiAIService.AiCallback() {

                    @Override
                    public void onSuccess(String response) {

                        lastGeneratedContent =
                                response == null ? "" : response;

                        setLoading(false);

                        // Display formatted Markdown instead of raw symbols.
                        markwon.setMarkdown(
                                tvGeneratedContent,
                                lastGeneratedContent
                        );

                        btnSaveMaterial.setVisibility(View.VISIBLE);

                        btnSaveMaterial.setEnabled(true);
                    }

                    @Override
                    public void onError(String error) {

                        setLoading(false);

                        tvGeneratedContent.setText(
                                "Unable to generate study material."
                        );

                        Toast.makeText(
                                StudentNotesQuizActivity.this,
                                error,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    private void setLoading(boolean loading) {

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnGenerate.setEnabled(!loading);

        btnGenerate.setText(
                loading ? "Generating..." : "Generate Material"
        );
    }

    private void saveGeneratedMaterial() {

        if (isSaving) {
            return;
        }

        if (auth.getCurrentUser() == null) {

            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (lastGeneratedContent.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Generate study material first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        isSaving = true;

        btnSaveMaterial.setEnabled(false);

        btnSaveMaterial.setText("Saving...");

        Map<String, Object> history = new HashMap<>();

        history.put(
                "userId",
                auth.getCurrentUser().getUid()
        );

        history.put("topic", lastTopic);

        history.put("contentType", lastContentType);

        history.put("difficulty", lastDifficulty);

        // Save original Markdown in Firestore.
        history.put(
                "generatedContent",
                lastGeneratedContent
        );

        history.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        firestore.collection("ai_history")
                .add(history)
                .addOnSuccessListener(documentReference -> {

                    isSaving = false;

                    btnSaveMaterial.setEnabled(false);

                    btnSaveMaterial.setText(
                            "Saved Successfully"
                    );

                    Toast.makeText(
                            this,
                            "Study material saved successfully!",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(e -> {

                    isSaving = false;

                    btnSaveMaterial.setEnabled(true);

                    btnSaveMaterial.setText(
                            "Save Study Material"
                    );

                    Toast.makeText(
                            this,
                            "Save failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}
