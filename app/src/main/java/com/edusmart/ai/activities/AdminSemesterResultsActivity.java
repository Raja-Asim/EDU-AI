package com.edusmart.ai.activities;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.edusmart.ai.R;
import com.edusmart.ai.auth.LoginActivity;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;

public class AdminSemesterResultsActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private TextView tvTotalResults;
    private TextView tvPendingCount;
    private TextView tvApprovedCount;
    private TextView tvRejectedCount;
    private TextView tvPublishedCount;
    private TextView tvEmptyResults;

    private EditText etSearchResults;
    private Spinner spinnerResultStatus;
    private ProgressBar progressResults;
    private LinearLayout resultsContainer;
    private Button btnRefreshResults;
    private Button btnBack;

    private final List<DocumentSnapshot> allResults = new ArrayList<>();

    private String adminUid;

    private final String[] statusOptions = {
            "All Results",
            "Pending Review",
            "Approved",
            "Rejected",
            "Published"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_semester_results);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupFilters();

        if (auth.getCurrentUser() == null) {
            openLogin();
            return;
        }

        adminUid = auth.getCurrentUser().getUid();

        btnBack.setOnClickListener(v -> finish());
        btnRefreshResults.setOnClickListener(v -> loadResults());

        verifyAdmin();
    }

    private void initializeViews() {
        tvTotalResults = findViewById(R.id.tvTotalResults);
        tvPendingCount = findViewById(R.id.tvPendingCount);
        tvApprovedCount = findViewById(R.id.tvApprovedCount);
        tvRejectedCount = findViewById(R.id.tvRejectedCount);
        tvPublishedCount = findViewById(R.id.tvPublishedCount);

        etSearchResults = findViewById(R.id.etSearchResults);
        spinnerResultStatus = findViewById(R.id.spinnerResultStatus);

        progressResults = findViewById(R.id.progressResults);
        resultsContainer = findViewById(R.id.resultsContainer);
        tvEmptyResults = findViewById(R.id.tvEmptyResults);

        btnRefreshResults = findViewById(R.id.btnRefreshResults);
        btnBack = findViewById(R.id.btnBack);
    }

    private void setupFilters() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                statusOptions
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerResultStatus.setAdapter(adapter);

        spinnerResultStatus.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        renderFilteredResults();
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent
                    ) {
                    }
                }
        );

        etSearchResults.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count
            ) {
                renderFilteredResults();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void verifyAdmin() {
        progressResults.setVisibility(View.VISIBLE);

        db.collection("users")
                .document(adminUid)
                .get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()
                            || !"admin".equalsIgnoreCase(
                            document.getString("role")
                    )) {
                        Toast.makeText(
                                this,
                                "Administrator access required.",
                                Toast.LENGTH_LONG
                        ).show();

                        finish();
                        return;
                    }

                    loadResults();
                })
                .addOnFailureListener(e -> {
                    progressResults.setVisibility(View.GONE);

                    Toast.makeText(
                            this,
                            "Unable to verify administrator account.",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                });
    }

    private void loadResults() {
        progressResults.setVisibility(View.VISIBLE);
        tvEmptyResults.setVisibility(View.GONE);
        resultsContainer.removeAllViews();

        db.collection("semester_results")
                .get()
                .addOnSuccessListener(snapshot -> {
                    allResults.clear();
                    allResults.addAll(snapshot.getDocuments());

                    updateStatistics();
                    renderFilteredResults();

                    progressResults.setVisibility(View.GONE);
                })
                .addOnFailureListener(e -> {
                    progressResults.setVisibility(View.GONE);

                    Toast.makeText(
                            this,
                            "Unable to load semester results: "
                                    + e.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    tvEmptyResults.setText(
                            "Could not load results. Please refresh."
                    );
                    tvEmptyResults.setVisibility(View.VISIBLE);
                });
    }

    private void updateStatistics() {
        int pending = 0;
        int approved = 0;
        int rejected = 0;
        int published = 0;

        for (DocumentSnapshot document : allResults) {
            String status = document.getString("status");

            if (status == null) {
                continue;
            }

            switch (status.toLowerCase(Locale.ROOT)) {
                case "pending_review":
                    pending++;
                    break;

                case "approved":
                    approved++;
                    break;

                case "rejected":
                    rejected++;
                    break;

                case "published":
                    published++;
                    break;
            }
        }

        tvTotalResults.setText(String.valueOf(allResults.size()));
        tvPendingCount.setText(String.valueOf(pending));
        tvApprovedCount.setText(String.valueOf(approved));
        tvRejectedCount.setText(String.valueOf(rejected));
        tvPublishedCount.setText(String.valueOf(published));
    }

    private void renderFilteredResults() {
        if (resultsContainer == null) {
            return;
        }

        resultsContainer.removeAllViews();

        String search = etSearchResults.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        String selectedStatus = spinnerResultStatus.getSelectedItem() == null
                ? "All Results"
                : spinnerResultStatus.getSelectedItem().toString();

        int displayed = 0;

        for (DocumentSnapshot document : allResults) {
            String status = document.getString("status");
            if (status == null) {
                status = "";
            }

            if (!matchesStatus(status, selectedStatus)) {
                continue;
            }

            if (!matchesSearch(document, search)) {
                continue;
            }

            resultsContainer.addView(createResultCard(document));
            displayed++;
        }

        if (displayed == 0) {
            tvEmptyResults.setText(
                    allResults.isEmpty()
                            ? "No semester results have been submitted yet."
                            : "No results match your search or selected filter."
            );
            tvEmptyResults.setVisibility(View.VISIBLE);
        } else {
            tvEmptyResults.setVisibility(View.GONE);
        }
    }

    private boolean matchesStatus(String actual, String selected) {
        if ("All Results".equals(selected)) {
            return true;
        }

        String expected;

        switch (selected) {
            case "Pending Review":
                expected = "pending_review";
                break;

            case "Approved":
                expected = "approved";
                break;

            case "Rejected":
                expected = "rejected";
                break;

            case "Published":
                expected = "published";
                break;

            default:
                return true;
        }

        return expected.equalsIgnoreCase(actual);
    }

    private boolean matchesSearch(
            DocumentSnapshot document,
            String search
    ) {
        if (search.isEmpty()) {
            return true;
        }

        String searchable = safe(document.getString("studentName")) + " "
                + safe(document.getString("studentId")) + " "
                + safe(document.getString("courseName")) + " "
                + safe(document.getString("courseCode")) + " "
                + safe(document.getString("department")) + " "
                + safe(document.getString("semesterName")) + " "
                + safe(document.getString("academicSession")) + " "
                + safe(document.getString("facultyId"));

        return searchable.toLowerCase(Locale.ROOT).contains(search);
    }

    private View createResultCard(DocumentSnapshot document) {
        MaterialCardView card = new MaterialCardView(this);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, dp(14));

        card.setLayoutParams(cardParams);
        card.setRadius(dp(16));
        card.setCardElevation(dp(2));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.rgb(229, 234, 243));
        card.setCardBackgroundColor(Color.WHITE);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(16));

        card.addView(content);

        String studentName = safe(document.getString("studentName"));
        String registrationNumber = safe(document.getString("studentId"));
        String courseName = safe(document.getString("courseName"));
        String courseCode = safe(document.getString("courseCode"));
        String department = safe(document.getString("department"));
        String semesterName = safe(document.getString("semesterName"));
        String academicSession = safe(document.getString("academicSession"));
        String facultyId = safe(document.getString("facultyId"));
        String status = safe(document.getString("status"));

        addText(
                content,
                studentName.isEmpty() ? "Student" : studentName,
                18,
                Color.rgb(23, 43, 77),
                true
        );

        addText(
                content,
                "Registration No: " + valueOrDash(registrationNumber),
                13,
                Color.rgb(100, 116, 139),
                false
        );

        addDivider(content);

        addText(
                content,
                valueOrDash(courseName)
                        + (courseCode.isEmpty() ? "" : "  •  " + courseCode),
                15,
                Color.rgb(37, 99, 235),
                true
        );

        addText(
                content,
                "Department: " + valueOrDash(department),
                13,
                Color.rgb(71, 85, 105),
                false
        );

        addText(
                content,
                "Academic Term: "
                        + valueOrDash(semesterName)
                        + " • "
                        + valueOrDash(academicSession),
                13,
                Color.rgb(71, 85, 105),
                false
        );

        addDivider(content);

        double marks = getNumber(document, "marksObtained");
        double totalMarks = getNumber(document, "totalMarks");
        double gradePoints = getNumber(document, "gradePoints");

        String letterGrade = safe(document.getString("letterGrade"));

        addText(
                content,
                "Marks: " + formatNumber(marks)
                        + " / " + formatNumber(totalMarks),
                15,
                Color.rgb(23, 43, 77),
                true
        );

        addText(
                content,
                "Letter Grade: " + valueOrDash(letterGrade)
                        + "     Grade Points: " + formatNumber(gradePoints),
                14,
                Color.rgb(71, 85, 105),
                false
        );

        addText(
                content,
                "Faculty ID: " + valueOrDash(facultyId),
                12,
                Color.rgb(100, 116, 139),
                false
        );

        TextView statusView = new TextView(this);
        statusView.setText(formatStatus(status));
        statusView.setTextSize(12);
        statusView.setTypeface(null, Typeface.BOLD);
        statusView.setPadding(dp(12), dp(7), dp(12), dp(7));
        statusView.setGravity(Gravity.CENTER);
        statusView.setTextColor(statusColor(status));
        statusView.setBackgroundColor(statusBackground(status));

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        statusParams.topMargin = dp(12);
        statusView.setLayoutParams(statusParams);
        content.addView(statusView);

        addSubmittedDate(content, document);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        actions.setPadding(0, dp(14), 0, 0);

        content.addView(actions);

        if ("pending_review".equalsIgnoreCase(status)) {
            Button rejectButton = createActionButton(
                    "Reject",
                    Color.rgb(185, 28, 28)
            );

            Button approveButton = createActionButton(
                    "Approve",
                    Color.rgb(37, 99, 235)
            );

            actions.addView(rejectButton);
            actions.addView(approveButton);

            rejectButton.setOnClickListener(v ->
                    confirmResultAction(
                            document,
                            "rejected",
                            "Reject this result?"
                    )
            );

            approveButton.setOnClickListener(v ->
                    confirmResultAction(
                            document,
                            "approved",
                            "Approve this result?"
                    )
            );

        } else if ("approved".equalsIgnoreCase(status)) {
            Button publishButton = createActionButton(
                    "Publish Result",
                    Color.rgb(22, 101, 52)
            );

            actions.addView(publishButton);

            publishButton.setOnClickListener(v ->
                    confirmResultAction(
                            document,
                            "published",
                            "Publish this result for the student?"
                    )
            );

        } else {
            TextView finalLabel = new TextView(this);
            finalLabel.setText(
                    "published".equalsIgnoreCase(status)
                            ? "Visible to student"
                            : "Action completed"
            );
            finalLabel.setTextSize(12);
            finalLabel.setTextColor(Color.rgb(100, 116, 139));
            actions.addView(finalLabel);
        }

        return card;
    }

    private void confirmResultAction(
            DocumentSnapshot document,
            String newStatus,
            String message
    ) {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Action")
                .setMessage(message)
                .setPositiveButton("Continue", (dialog, which) ->
                        updateResultStatus(document, newStatus)
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateResultStatus(
            DocumentSnapshot document,
            String newStatus
    ) {
        String currentStatus = safe(document.getString("status"));

        if ("approved".equals(newStatus)
                && !"pending_review".equals(currentStatus)) {
            showMessage("Only pending results can be approved.");
            return;
        }

        if ("rejected".equals(newStatus)
                && !"pending_review".equals(currentStatus)) {
            showMessage("Only pending results can be rejected.");
            return;
        }

        if ("published".equals(newStatus)
                && !"approved".equals(currentStatus)) {
            showMessage("Only approved results can be published.");
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);

        if ("approved".equals(newStatus)
                || "rejected".equals(newStatus)) {
            updates.put("reviewedBy", adminUid);
            updates.put("reviewedAt", FieldValue.serverTimestamp());
        } else if ("published".equals(newStatus)) {
            updates.put("publishedBy", adminUid);
            updates.put("publishedAt", FieldValue.serverTimestamp());
        }

        db.collection("semester_results")
                .document(document.getId())
                .update(updates)
                .addOnSuccessListener(unused -> {
                    showMessage(
                            "Result " + newStatus.replace("_", " ")
                                    + " successfully."
                    );
                    loadResults();
                })
                .addOnFailureListener(e ->
                        showMessage(
                                "Could not update result: "
                                        + e.getLocalizedMessage()
                        )
                );
    }

    private void addSubmittedDate(
            LinearLayout parent,
            DocumentSnapshot document
    ) {
        Timestamp timestamp = document.getTimestamp("submittedAt");

        if (timestamp == null) {
            return;
        }

        String date = new SimpleDateFormat(
                "dd MMM yyyy, hh:mm a",
                Locale.getDefault()
        ).format(timestamp.toDate());

        addText(
                parent,
                "Submitted: " + date,
                12,
                Color.rgb(100, 116, 139),
                false
        );
    }

    private Button createActionButton(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(color)
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        dp(44)
                );

        params.setMargins(dp(6), 0, 0, 0);
        button.setLayoutParams(params);

        return button;
    }

    private void addText(
            LinearLayout parent,
            String value,
            float size,
            int color,
            boolean bold
    ) {
        TextView textView = new TextView(this);
        textView.setText(value);
        textView.setTextSize(size);
        textView.setTextColor(color);

        if (bold) {
            textView.setTypeface(null, Typeface.BOLD);
        }

        textView.setPadding(0, dp(4), 0, dp(4));
        parent.addView(textView);
    }

    private void addDivider(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(235, 239, 245));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(1)
                );

        params.setMargins(0, dp(10), 0, dp(10));
        divider.setLayoutParams(params);
        parent.addView(divider);
    }

    private int statusColor(String status) {
        switch (status.toLowerCase(Locale.ROOT)) {
            case "pending_review":
                return Color.rgb(180, 83, 9);
            case "approved":
                return Color.rgb(29, 78, 216);
            case "rejected":
                return Color.rgb(185, 28, 28);
            case "published":
                return Color.rgb(21, 128, 61);
            default:
                return Color.DKGRAY;
        }
    }

    private int statusBackground(String status) {
        switch (status.toLowerCase(Locale.ROOT)) {
            case "pending_review":
                return Color.rgb(255, 247, 237);
            case "approved":
                return Color.rgb(239, 246, 255);
            case "rejected":
                return Color.rgb(254, 242, 242);
            case "published":
                return Color.rgb(240, 253, 244);
            default:
                return Color.rgb(241, 245, 249);
        }
    }

    private String formatStatus(String status) {
        if (status == null || status.isEmpty()) {
            return "Unknown";
        }

        return status.replace("_", " ").toUpperCase(Locale.ROOT);
    }

    private double getNumber(
            DocumentSnapshot document,
            String field
    ) {
        Number number = (Number) document.get(field);
        return number == null ? 0 : number.doubleValue();
    }

    private String formatNumber(double number) {
        if (number == Math.floor(number)) {
            return String.format(Locale.getDefault(), "%.0f", number);
        }

        return String.format(Locale.getDefault(), "%.2f", number);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String valueOrDash(String value) {
        return value == null || value.trim().isEmpty()
                ? "—"
                : value;
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void openLogin() {
        Intent intent = new Intent(
                this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adminUid != null) {
            loadResults();
        }
    }
}