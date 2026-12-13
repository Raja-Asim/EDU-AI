package com.edusmart.ai.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.FacultySubmissionAdapter;
import com.edusmart.ai.models.StudentSubmission;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FacultySubmissionManagementActivity
        extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private RecyclerView recyclerView;

    private TextView tvTitle;
    private TextView tvCount;
    private TextView tvEmpty;
    private TextView tvSummary;

    private ProgressBar progressBar;

    private FacultySubmissionAdapter adapter;

    private String assignmentId;
    private String assignmentTitle;

    private int totalMarks;

    private final List<StudentSubmission> submissions =
            new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(
                R.layout.activity_faculty_submission_management
        );

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        assignmentId = getIntent().getStringExtra("assignmentId");
        assignmentTitle = getIntent().getStringExtra("assignmentTitle");

        totalMarks = getIntent().getIntExtra("totalMarks", 0);

        if (assignmentId == null
                || assignmentId.trim().isEmpty()
                || auth.getCurrentUser() == null) {

            finish();
            return;
        }

        initializeViews();
        setupRecyclerView();
        loadSubmissions();
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {

        recyclerView = findViewById(
                R.id.rvFacultySubmissions
        );

        tvTitle = findViewById(
                R.id.tvFacultySubmissionTitle
        );

        tvCount = findViewById(
                R.id.tvFacultySubmissionCount
        );

        tvEmpty = findViewById(
                R.id.tvFacultySubmissionEmpty
        );

        tvSummary = findViewById(
                R.id.tvFacultySubmissionSummary
        );

        progressBar = findViewById(
                R.id.facultySubmissionProgress
        );

        tvTitle.setText(
                assignmentTitle == null
                        ? "Assignment Submissions"
                        : assignmentTitle
        );

        tvSummary.setText(
                "Total marks: " + totalMarks
                        + ". Review answers and award marks."
        );
    }

    // ==========================================
    // RECYCLER VIEW
    // ==========================================

    private void setupRecyclerView() {

        adapter = new FacultySubmissionAdapter(
                this::showSubmissionDetails
        );

        recyclerView.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerView.setAdapter(adapter);
    }

    // ==========================================
    // LOAD SUBMISSIONS
    // ==========================================

    private void loadSubmissions() {

        progressBar.setVisibility(View.VISIBLE);

        recyclerView.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);

        db.collection("submissions")
                .whereEqualTo("assignmentId", assignmentId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (isFinishing() || isDestroyed()) return;

                    submissions.clear();

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

                        submissions.add(
                                StudentSubmission.fromDocument(document)
                        );
                    }

                    if (submissions.isEmpty()) {

                        progressBar.setVisibility(View.GONE);

                        adapter.setSubmissions(submissions);

                        tvCount.setText(
                                "0 submissions received"
                        );

                        tvEmpty.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);

                        return;
                    }

                    loadStudentNames();

                })
                .addOnFailureListener(e -> {

                    if (isFinishing() || isDestroyed()) return;

                    progressBar.setVisibility(View.GONE);

                    Toast.makeText(
                            this,
                            "Unable to load submissions: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // ==========================================
    // LOAD STUDENT NAMES FROM ENROLLMENTS
    // ==========================================

    private void loadStudentNames() {

        if (submissions.isEmpty()) return;

        final int total = submissions.size();

        final int[] completed = {0};

        for (StudentSubmission submission : submissions) {

            String studentId = submission.getStudentId();
            String courseId = submission.getCourseId();

            if (studentId == null
                    || studentId.trim().isEmpty()
                    || courseId == null
                    || courseId.trim().isEmpty()) {

                completed[0]++;

                finishNameLoading(
                        completed[0],
                        total
                );

                continue;
            }

            String enrollmentId =
                    studentId + "_" + courseId;

            db.collection("enrollments")
                    .document(enrollmentId)
                    .get()
                    .addOnSuccessListener(document -> {

                        if (document.exists()) {

                            String studentName =
                                    document.getString("studentName");

                            if (studentName != null
                                    && !studentName.trim().isEmpty()) {

                                submission.setStudentName(
                                        studentName
                                );
                            }
                        }

                        completed[0]++;

                        finishNameLoading(
                                completed[0],
                                total
                        );

                    })
                    .addOnFailureListener(e -> {

                        completed[0]++;

                        finishNameLoading(
                                completed[0],
                                total
                        );
                    });
        }
    }

    // ==========================================
    // FINISH NAME LOADING
    // ==========================================

    private void finishNameLoading(
            int completed,
            int total) {

        if (completed != total) return;

        if (isFinishing() || isDestroyed()) return;

        Collections.sort(
                submissions,
                (a, b) -> {

                    if (a.getSubmittedAt() == null) return 1;

                    if (b.getSubmittedAt() == null) return -1;

                    return b.getSubmittedAt().compareTo(
                            a.getSubmittedAt()
                    );
                }
        );

        adapter.setSubmissions(submissions);

        progressBar.setVisibility(View.GONE);

        tvCount.setText(
                total + " submissions received"
        );

        tvEmpty.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
    }

    // ==========================================
    // SHOW SUBMISSION DETAILS
    // ==========================================

    private void showSubmissionDetails(
            StudentSubmission submission) {

        if (submission == null) return;

        View dialogView = LayoutInflater.from(this).inflate(
                R.layout.dialog_faculty_review_submission,
                null
        );

        TextView tvStudent = dialogView.findViewById(
                R.id.tvReviewStudentId
        );

        TextView tvAnswer = dialogView.findViewById(
                R.id.tvReviewAnswer
        );

        TextView tvGradedInfo = dialogView.findViewById(
                R.id.tvReviewGradedInfo
        );

        TextInputLayout tilMarks = dialogView.findViewById(
                R.id.tilReviewMarks
        );

        TextInputLayout tilFeedback = dialogView.findViewById(
                R.id.tilReviewFeedback
        );

        EditText etMarks = dialogView.findViewById(
                R.id.etReviewMarks
        );

        EditText etFeedback = dialogView.findViewById(
                R.id.etReviewFeedback
        );

        String studentName = submission.getStudentName();

        tvStudent.setText(
                studentName != null
                        && !studentName.trim().isEmpty()
                        ? "Student: " + studentName
                        : "Student ID: " + submission.getStudentId()
        );

        tvAnswer.setText(
                submission.getAnswerText() == null
                        ? "No answer provided."
                        : submission.getAnswerText()
        );

        boolean isGraded = "graded".equalsIgnoreCase(
                submission.getStatus()
        );

        if (submission.getMarksObtained() != null) {

            etMarks.setText(
                    String.valueOf(
                            submission.getMarksObtained()
                    )
            );
        }

        if (submission.getFeedback() != null) {
            etFeedback.setText(
                    submission.getFeedback()
            );
        }

        if (isGraded) {

            etMarks.setEnabled(false);
            etFeedback.setEnabled(false);

            tilMarks.setEnabled(false);
            tilFeedback.setEnabled(false);

            tvGradedInfo.setVisibility(View.VISIBLE);
        }

        AlertDialog dialog =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(
                                isGraded
                                        ? "Submission Result"
                                        : "Review Submission"
                        )
                        .setView(dialogView)
                        .setNegativeButton("Close", null)
                        .setPositiveButton(
                                isGraded ? "Graded" : "Save Grade",
                                null
                        )
                        .create();

        dialog.setOnShowListener(unused -> {

            android.widget.Button positiveButton =
                    dialog.getButton(
                            AlertDialog.BUTTON_POSITIVE
                    );

            positiveButton.setTextColor(
                    getColor(R.color.blue_primary)
            );

            positiveButton.setEnabled(!isGraded);

            positiveButton.setOnClickListener(v -> {

                tilMarks.setError(null);

                String marksText = etMarks.getText()
                        .toString()
                        .trim();

                String feedback = etFeedback.getText()
                        .toString()
                        .trim();

                if (marksText.isEmpty()) {

                    tilMarks.setError(
                            "Please enter marks"
                    );

                    return;
                }

                int marks;

                try {
                    marks = Integer.parseInt(marksText);

                } catch (NumberFormatException e) {

                    tilMarks.setError(
                            "Enter a valid number"
                    );

                    return;
                }

                if (marks < 0 || marks > totalMarks) {

                    tilMarks.setError(
                            "Marks must be between 0 and "
                                    + totalMarks
                    );

                    return;
                }

                positiveButton.setEnabled(false);

                saveGrade(
                        submission,
                        marks,
                        feedback,
                        dialog
                );
            });
        });

        dialog.show();
    }

    // ==========================================
    // SAVE GRADE
    // ==========================================

    private void saveGrade(
            StudentSubmission submission,
            int marks,
            String feedback,
            AlertDialog dialog) {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Your session has expired. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        String facultyId = auth.getCurrentUser().getUid();

        Map<String, Object> updates = new HashMap<>();

        updates.put("marksObtained", marks);
        updates.put("feedback", feedback);
        updates.put("status", "graded");
        updates.put("gradedBy", facultyId);
        updates.put("gradedAt", FieldValue.serverTimestamp());

        db.collection("submissions")
                .document(submission.getDocumentId())
                .update(updates)
                .addOnSuccessListener(unused -> {

                    if (isFinishing() || isDestroyed()) return;

                    Toast.makeText(
                            this,
                            "Submission graded successfully.",
                            Toast.LENGTH_LONG
                    ).show();

                    dialog.dismiss();

                    loadSubmissions();
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "Unable to save grade: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    dialog.getButton(
                            AlertDialog.BUTTON_POSITIVE
                    ).setEnabled(true);
                });
    }
}
