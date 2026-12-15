
package com.edusmart.ai.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.edusmart.ai.R;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AcademicTermManagementActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private LinearLayout termsContainer;
    private TextView tvTermCount, tvActiveCount;
    private TextView tvUpcomingCount, tvCompletedCount;
    private TextView tvEmpty;
    private ProgressBar progressBar;

    private final String[] semesterNames = {
            "1st Semester", "2nd Semester", "3rd Semester",
            "4th Semester", "5th Semester", "6th Semester",
            "7th Semester", "8th Semester"
    };

    private final String[] sessionTypes = {"Fall", "Spring"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_academic_term_management);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initializeViews();
        setupListeners();
        verifyAdministrator();
    }

    private void initializeViews() {
        termsContainer = findViewById(R.id.termsContainer);
        tvTermCount = findViewById(R.id.tvTermCount);
        tvActiveCount = findViewById(R.id.tvActiveCount);
        tvUpcomingCount = findViewById(R.id.tvUpcomingCount);
        tvCompletedCount = findViewById(R.id.tvCompletedCount);
        tvEmpty = findViewById(R.id.tvEmptyTerms);
        progressBar = findViewById(R.id.progressTerms);
    }

    private void setupListeners() {
        findViewById(R.id.btnAddTerm).setOnClickListener(v -> showAddTermDialog());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    private void verifyAdministrator() {
        if (auth.getCurrentUser() == null) {
            finish();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("users").document(uid).get()
                .addOnSuccessListener(document -> {
                    String role = document.getString("role");

                    if (!"admin".equalsIgnoreCase(role)) {
                        Toast.makeText(this,
                                "Administrator access required.",
                                Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    loadAcademicTerms();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this,
                            "Unable to verify administrator access.",
                            Toast.LENGTH_LONG).show();
                    finish();
                });
    }

    private void loadAcademicTerms() {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        termsContainer.removeAllViews();

        db.collection("academic_terms")
                .orderBy("sessionYear")
                .get()
                .addOnSuccessListener(snapshot -> {
                    progressBar.setVisibility(View.GONE);
                    termsContainer.removeAllViews();

                    int active = 0;
                    int upcoming = 0;
                    int completed = 0;

                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        String status = document.getString("status");

                        if ("active".equals(status)) active++;
                        else if ("completed".equals(status)) completed++;
                        else upcoming++;

                        addTermCard(document);
                    }

                    tvTermCount.setText(String.valueOf(snapshot.size()));
                    tvActiveCount.setText(String.valueOf(active));
                    tvUpcomingCount.setText(String.valueOf(upcoming));
                    tvCompletedCount.setText(String.valueOf(completed));

                    tvEmpty.setVisibility(
                            snapshot.isEmpty() ? View.VISIBLE : View.GONE
                    );
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this,
                            "Unable to load academic terms: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void showAddTermDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(45, 20, 45, 10);

        TextView semesterLabel = createDialogLabel("Semester");
        Spinner semesterSpinner = new Spinner(this);

        ArrayAdapter<String> semesterAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                semesterNames
        );
        semesterAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        semesterSpinner.setAdapter(semesterAdapter);

        TextView sessionLabel = createDialogLabel("Academic Session");
        Spinner sessionSpinner = new Spinner(this);

        ArrayAdapter<String> sessionAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                sessionTypes
        );
        sessionAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        sessionSpinner.setAdapter(sessionAdapter);

        TextView yearLabel = createDialogLabel("Session Year");
        EditText etYear = new EditText(this);
        etYear.setSingleLine(true);
        etYear.setInputType(InputType.TYPE_CLASS_NUMBER);
        etYear.setHint("Example: 2026");
        etYear.setText(String.valueOf(
                java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        ));

        layout.addView(semesterLabel);
        layout.addView(semesterSpinner);
        layout.addView(sessionLabel);
        layout.addView(sessionSpinner);
        layout.addView(yearLabel);
        layout.addView(etYear);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Create Academic Term")
                .setMessage("Select the semester and academic session.")
                .setView(layout)
                .setPositiveButton("Create", null)
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .create();

        dialog.setOnShowListener(ignored ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(v -> {
                            String yearText = etYear.getText().toString().trim();

                            if (yearText.length() != 4) {
                                etYear.setError("Enter a valid four-digit year");
                                return;
                            }

                            int year;
                            try {
                                year = Integer.parseInt(yearText);
                            } catch (NumberFormatException e) {
                                etYear.setError("Invalid year");
                                return;
                            }

                            if (year < 2000 || year > 2100) {
                                etYear.setError("Enter a year between 2000 and 2100");
                                return;
                            }

                            int semesterNumber = semesterSpinner.getSelectedItemPosition() + 1;
                            String semesterName = semesterNames[semesterNumber - 1];
                            String sessionType = sessionSpinner.getSelectedItem().toString();

                            createAcademicTerm(
                                    semesterNumber,
                                    semesterName,
                                    sessionType,
                                    year
                            );

                            dialog.dismiss();
                        })
        );

        dialog.show();
    }

    private TextView createDialogLabel(String value) {
        TextView textView = new TextView(this);
        textView.setText(value);
        textView.setTextColor(android.graphics.Color.BLACK);
        textView.setTextSize(14);
        textView.setPadding(0, 14, 0, 4);
        return textView;
    }

    private void createAcademicTerm(
            int semesterNumber,
            String semesterName,
            String sessionType,
            int year
    ) {
        if (auth.getCurrentUser() == null) return;

        String session = sessionType + " " + year;

        // Deterministic ID prevents duplicate semester/session combinations.
        String termId = "semester_" + semesterNumber + "_"
                + sessionType.toLowerCase(Locale.ROOT) + "_" + year;

        Map<String, Object> term = new HashMap<>();
        term.put("termId", termId);
        term.put("semesterNumber", semesterNumber);
        term.put("semesterName", semesterName);
        term.put("academicSession", session);
        term.put("sessionType", sessionType);
        term.put("sessionYear", year);
        term.put("status", "upcoming");
        term.put("createdBy", auth.getCurrentUser().getUid());
        term.put("createdAt", FieldValue.serverTimestamp());

        db.collection("academic_terms").document(termId).get()
                .addOnSuccessListener(existing -> {
                    if (existing.exists()) {
                        Toast.makeText(this,
                                "This semester already exists for " + session + ".",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    db.collection("academic_terms").document(termId)
                            .set(term)
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this,
                                        "Academic term created successfully.",
                                        Toast.LENGTH_SHORT).show();
                                loadAcademicTerms();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this,
                                            "Could not create term: " + e.getMessage(),
                                            Toast.LENGTH_LONG).show()
                            );
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Unable to check for duplicates: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    private void addTermCard(DocumentSnapshot document) {
        String termId = document.getId();
        String semesterName = document.getString("semesterName");
        String academicSession = document.getString("academicSession");
        String status = document.getString("status");

        if (semesterName == null) semesterName = "Semester";
        if (academicSession == null) academicSession = "Academic session";
        if (status == null) status = "upcoming";

        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, 18);
        card.setLayoutParams(cardParams);
        card.setRadius(22);
        card.setCardElevation(2);
        card.setStrokeWidth(1);
        card.setStrokeColor(0xFFE3EBF7);
        card.setCardBackgroundColor(0xFFFFFFFF);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(22, 20, 22, 20);

        TextView title = new TextView(this);
        title.setText(semesterName);
        title.setTextColor(0xFF172B4D);
        title.setTextSize(18);
        title.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView session = new TextView(this);
        session.setText(academicSession);
        session.setTextColor(0xFF64748B);
        session.setTextSize(14);
        session.setPadding(0, 6, 0, 10);

        TextView statusView = new TextView(this);
        statusView.setText(status.toUpperCase(Locale.ROOT));
        statusView.setTextSize(11);
        statusView.setTypeface(null, android.graphics.Typeface.BOLD);
        statusView.setPadding(14, 8, 14, 8);
        statusView.setGravity(Gravity.CENTER);
        statusView.setBackgroundColor(getStatusBackground(status));

        content.addView(title);
        content.addView(session);
        content.addView(statusView);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        actions.setPadding(0, 16, 0, 0);

        if ("upcoming".equals(status)) {
            Button activate = createActionButton("Activate");
            activate.setOnClickListener(v ->
                    confirmStatusChange(termId, "active", "Activate this academic term?")
            );
            actions.addView(activate);
        } else if ("active".equals(status)) {
            Button complete = createActionButton("Mark Completed");
            complete.setOnClickListener(v ->
                    confirmStatusChange(termId, "completed",
                            "Mark this academic term as completed?")
            );
            actions.addView(complete);
        }

        if (actions.getChildCount() > 0) {
            content.addView(actions);
        }

        card.addView(content);
        termsContainer.addView(card);
    }

    private Button createActionButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(12);
        button.setAllCaps(false);
        return button;
    }

    private int getStatusBackground(String status) {
        switch (status) {
            case "active":
                return 0xFFDDF7EB;
            case "completed":
                return 0xFFE8EAF0;
            default:
                return 0xFFFFF2D6;
        }
    }

    private void confirmStatusChange(
            String termId,
            String newStatus,
            String message
    ) {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Status Change")
                .setMessage(message)
                .setPositiveButton("Confirm", (dialog, which) ->
                        updateTermStatus(termId, newStatus))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateTermStatus(String termId, String newStatus) {
        if (auth.getCurrentUser() == null) return;

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("updatedBy", auth.getCurrentUser().getUid());
        updates.put("updatedAt", FieldValue.serverTimestamp());

        db.collection("academic_terms").document(termId)
                .update(updates)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                            "Academic term updated.",
                            Toast.LENGTH_SHORT).show();
                    loadAcademicTerms();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Unable to update term: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }
}
