
package com.edusmart.ai.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.net.Uri;
import android.content.Intent;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.content.Intent;
import android.util.Log;

import androidx.activity.result.IntentSenderRequest;

import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Scope;

import java.util.Collections;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.Arrays;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.common.api.Scope;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class StudentAssignmentSubmissionActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private TextView tvTitle, tvCourse, tvInstructions, tvContent;
    private TextView tvMarks, tvDueDate, tvSubmissionStatus;

    private TextView tvResultMarks, tvResultFeedback, tvResultGradedAt;
    private View cardGradingResult;

    private EditText etAnswer;
    private MaterialButton btnSubmit;
    private ProgressBar progressBar;
    private MaterialButton btnAttachPdf;
    private MaterialButton btnRemovePdf;
    private View layoutSelectedPdf;
    private TextView tvSelectedPdfName;

    private Uri selectedPdfUri;
    private String selectedPdfName;

    private ActivityResultLauncher<String[]> pdfPickerLauncher;

    private String assignmentId;
    private String studentId;
    private String courseId;

    private String studentName;
    private String registrationNumber;
    private String department;
    private String enrollmentId;
    private String driveAccessToken;
    private ActivityResultLauncher<IntentSenderRequest>
            driveAuthorizationLauncher;

    private long totalMarks = 0;
    private Timestamp assignmentDueDate;

    private boolean alreadySubmitted = false;
    private boolean assignmentLoaded = false;
    private boolean submissionInProgress = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_assignment_submission);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        assignmentId = getIntent().getStringExtra("assignmentId");

        if (auth.getCurrentUser() == null
                || assignmentId == null
                || assignmentId.trim().isEmpty()) {
            finish();
            return;
        }

        studentId = auth.getCurrentUser().getUid();

        initializeViews();
        pdfPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        selectedPdfUri = uri;
                        selectedPdfName = getFileName(uri);

                        tvSelectedPdfName.setText(selectedPdfName);
                        layoutSelectedPdf.setVisibility(View.VISIBLE);

                        requestDriveAuthorization();
                    }
                }
        );

        driveAuthorizationLauncher = registerForActivityResult(
                new ActivityResultContracts.StartIntentSenderForResult(),
                result -> {
                    if (result.getResultCode() != RESULT_OK
                            || result.getData() == null) {
                        showMessage("Google Drive authorization was cancelled.");
                        return;
                    }

                    try {
                        AuthorizationResult authorizationResult =
                                Identity.getAuthorizationClient(this)
                                        .getAuthorizationResultFromIntent(
                                                result.getData()
                                        );

                        driveAccessToken = authorizationResult.getAccessToken();

                        if (driveAccessToken != null && !driveAccessToken.isEmpty()) {
                            showMessage("Google Drive authorization successful!");
                        } else {
                            showMessage("Unable to obtain Google Drive access.");
                        }

                    } catch (ApiException e) {
                        showMessage("Authorization failed: " + e.getMessage());
                    }
                }
        );

        btnSubmit.setOnClickListener(v -> submitAssignment());

        loadAssignment();
    }

    private void initializeViews() {

        tvTitle = findViewById(R.id.tvSubmissionTitle);
        tvCourse = findViewById(R.id.tvSubmissionCourse);
        tvInstructions = findViewById(R.id.tvSubmissionInstructions);
        tvContent = findViewById(R.id.tvSubmissionContent);

        tvMarks = findViewById(R.id.tvSubmissionMarks);
        tvDueDate = findViewById(R.id.tvSubmissionDueDate);
        tvSubmissionStatus = findViewById(R.id.tvSubmissionStatus);

        tvResultMarks = findViewById(R.id.tvResultMarks);
        tvResultFeedback = findViewById(R.id.tvResultFeedback);
        tvResultGradedAt = findViewById(R.id.tvResultGradedAt);

        cardGradingResult = findViewById(R.id.cardGradingResult);

        etAnswer = findViewById(R.id.etStudentAnswer);
        btnSubmit = findViewById(R.id.btnSubmitAssignment);
        progressBar = findViewById(R.id.submissionProgressBar);
        btnAttachPdf = findViewById(R.id.btnAttachPdf);
        btnRemovePdf = findViewById(R.id.btnRemovePdf);
        layoutSelectedPdf = findViewById(R.id.layoutSelectedPdf);
        tvSelectedPdfName = findViewById(R.id.tvSelectedPdfName);

        layoutSelectedPdf.setVisibility(View.GONE);

        btnAttachPdf.setOnClickListener(v ->
                pdfPickerLauncher.launch(new String[]{"application/pdf"})
        );

        btnRemovePdf.setOnClickListener(v -> {
            selectedPdfUri = null;
            selectedPdfName = null;
            layoutSelectedPdf.setVisibility(View.GONE);
        });

        cardGradingResult.setVisibility(View.GONE);

        setSubmissionEnabled(false);
    }

    // ==========================================
    // LOAD ASSIGNMENT
    // ==========================================

    private void loadAssignment() {

        progressBar.setVisibility(View.VISIBLE);
        btnSubmit.setText("Loading Assignment...");

        db.collection("assignments")
                .document(assignmentId)
                .get()
                .addOnSuccessListener(document -> {

                    progressBar.setVisibility(View.GONE);

                    if (!document.exists()
                            || !"published".equalsIgnoreCase(
                            document.getString("status"))) {

                        showMessage("Assignment is no longer available.");
                        finish();
                        return;
                    }

                    courseId = document.getString("courseId");

                    tvTitle.setText(safeText(document.getString("title")));

                    tvCourse.setText(
                            safeText(document.getString("courseName"))
                                    + " • "
                                    + safeText(document.getString("courseCode"))
                    );

                    tvInstructions.setText(
                            safeText(document.getString("instructions"))
                    );

                    tvContent.setText(
                            safeText(document.getString("content"))
                    );

                    Long marks = document.getLong("totalMarks");
                    totalMarks = marks == null ? 0 : marks;

                    tvMarks.setText("Total Marks: " + totalMarks);

                    assignmentDueDate = document.getTimestamp("dueDate");

                    displayDueDate();

                    assignmentLoaded = true;

                    checkExistingSubmission();

                })
                .addOnFailureListener(e -> {

                    progressBar.setVisibility(View.GONE);

                    showMessage("Unable to load assignment: " + e.getMessage());
                    finish();
                });
    }

    // ==========================================
    // DEADLINE
    // ==========================================

    private void displayDueDate() {

        if (assignmentDueDate == null) {
            tvDueDate.setText("Due date: Not specified");
            return;
        }

        String formattedDate = new SimpleDateFormat(
                "dd MMM yyyy, hh:mm a",
                Locale.getDefault()
        ).format(assignmentDueDate.toDate());

        if (isPastDeadline()) {
            tvDueDate.setText("Deadline passed: " + formattedDate);
        } else {
            tvDueDate.setText("Due: " + formattedDate);
        }
    }

    private boolean isPastDeadline() {

        if (assignmentDueDate == null) {
            return false;
        }

        return Timestamp.now().compareTo(assignmentDueDate) > 0;
    }

    // ==========================================
    // EXISTING SUBMISSION
    // ==========================================

    private String getSubmissionDocumentId() {
        return studentId + "_" + assignmentId;
    }
    private String getFileName(Uri uri) {

        String fileName = "Attached PDF";

        try (Cursor cursor = getContentResolver().query(
                uri,
                null,
                null,
                null,
                null
        )) {

            if (cursor != null && cursor.moveToFirst()) {

                int nameIndex = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                );

                if (nameIndex != -1) {
                    String name = cursor.getString(nameIndex);

                    if (name != null && !name.trim().isEmpty()) {
                        fileName = name;
                    }
                }
            }

        } catch (Exception e) {
            showMessage("Unable to read PDF filename.");
        }

        return fileName;
    }


    private void checkExistingSubmission() {

        db.collection("submissions")
                .whereEqualTo("studentId", studentId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    DocumentSnapshot existingDocument = null;

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        String savedAssignmentId =
                                document.getString("assignmentId");

                        if (assignmentId.equals(savedAssignmentId)) {
                            existingDocument = document;
                            break;
                        }
                    }

                    if (existingDocument != null) {

                        alreadySubmitted = true;

                        String savedAnswer =
                                existingDocument.getString("answerText");

                        etAnswer.setText(
                                savedAnswer == null ? "" : savedAnswer
                        );

                        etAnswer.setEnabled(false);

                        btnSubmit.setEnabled(false);
                        btnSubmit.setText("Already Submitted");

                        String status =
                                existingDocument.getString("status");

                        tvSubmissionStatus.setText(
                                "Status: " + safeText(status)
                        );

                        loadGradingResult(existingDocument);

                    } else {

                        alreadySubmitted = false;

                        cardGradingResult.setVisibility(View.GONE);

                        if (isPastDeadline()) {

                            tvSubmissionStatus.setText(
                                    "Status: Submission Deadline Passed"
                            );

                            etAnswer.setEnabled(false);
                            setSubmissionEnabled(false);
                            btnSubmit.setText("Deadline Passed");

                        } else {

                            tvSubmissionStatus.setText(
                                    "Status: Not Submitted"
                            );

                            etAnswer.setEnabled(true);
                            setSubmissionEnabled(true);
                            btnSubmit.setText("Submit Assignment");
                        }
                    }
                })
                .addOnFailureListener(e -> {

                    setSubmissionEnabled(false);

                    showMessage(
                            "Unable to check submission: " + e.getMessage()
                    );
                });
    }
    // ==========================================
    // DISPLAY GRADING RESULT
    // ==========================================

    private void loadGradingResult(DocumentSnapshot document) {

        String status = document.getString("status");

        cardGradingResult.setVisibility(View.VISIBLE);

        if (!"graded".equalsIgnoreCase(status)) {

            tvResultMarks.setText(
                    "Your result is not available yet."
            );

            tvResultFeedback.setText(
                    "Faculty feedback will appear here after grading."
            );

            tvResultGradedAt.setText(
                    "Grading date: Pending"
            );

            return;
        }

        Long marksObtained = document.getLong("marksObtained");

        String feedback = document.getString("feedback");

        Timestamp gradedAt = document.getTimestamp("gradedAt");

        String marksText = marksObtained == null
                ? "Marks: Not available"
                : "Marks Obtained: " + marksObtained + " / " + totalMarks;

        tvResultMarks.setText(marksText);

        tvResultFeedback.setText(
                feedback == null || feedback.trim().isEmpty()
                        ? "No feedback provided."
                        : feedback
        );

        if (gradedAt != null) {

            tvResultGradedAt.setText(
                    "Graded on: " + new SimpleDateFormat(
                            "dd MMM yyyy, hh:mm a",
                            Locale.getDefault()
                    ).format(gradedAt.toDate())
            );

        } else {

            tvResultGradedAt.setText(
                    "Grading date not available"
            );
        }
    }
    private void requestDriveAuthorization() {

        AuthorizationRequest request = AuthorizationRequest.builder()
                .setRequestedScopes(
                        Arrays.asList(
                                new Scope("https://www.googleapis.com/auth/drive.file")
                        )
                )
                .build();

        Identity.getAuthorizationClient(this)
                .authorize(request)
                .addOnSuccessListener(result -> {

                    if (result.hasResolution()) {

                        driveAuthorizationLauncher.launch(
                                new IntentSenderRequest.Builder(
                                        result.getPendingIntent().getIntentSender()
                                ).build()
                        );

                    } else {

                        driveAccessToken = result.getAccessToken();

                        if (driveAccessToken != null && !driveAccessToken.isEmpty()) {
                            showMessage("Google Drive authorization successful!");
                        } else {
                            showMessage("Unable to obtain Google Drive access.");
                        }
                    }
                })
                .addOnFailureListener(e ->
                        showMessage("Drive authorization failed: " + e.getMessage())
                );
    }

    // ==========================================
    // SUBMIT ASSIGNMENT
    // ==========================================

    private void submitAssignment() {

        if (!assignmentLoaded || submissionInProgress || alreadySubmitted) {
            return;
        }

        if (isPastDeadline()) {

            tvSubmissionStatus.setText(
                    "Status: Submission Deadline Passed"
            );

            etAnswer.setEnabled(false);
            setSubmissionEnabled(false);
            btnSubmit.setText("Deadline Passed");

            showMessage(
                    "Submission is closed because the deadline has passed."
            );

            return;
        }

        String answer = etAnswer.getText().toString().trim();

        if (answer.isEmpty()) {

            etAnswer.setError("Please write your answer");
            etAnswer.requestFocus();
            return;
        }

        if (courseId == null || courseId.trim().isEmpty()) {

            showMessage("Course information is missing.");
            return;
        }

        if (totalMarks <= 0) {

            showMessage("Assignment marks are not configured correctly.");
            return;
        }

        submissionInProgress = true;

        setSubmissionEnabled(false);
        btnSubmit.setText("Verifying Enrollment...");

        loadStudentProfile(answer);
    }

    // ==========================================
    // LOAD STUDENT PROFILE
    // ==========================================

    private void loadStudentProfile(String answer) {

        db.collection("users")
                .document(studentId)
                .get()
                .addOnSuccessListener(user -> {

                    if (!user.exists()) {

                        failSubmission("Student profile was not found.");
                        return;
                    }

                    String role = user.getString("role");
                    String status = user.getString("status");

                    studentName = user.getString("fullName");
                    registrationNumber = user.getString("registrationNumber");
                    department = user.getString("department");

                    if (!"student".equalsIgnoreCase(role)
                            || !"approved".equalsIgnoreCase(status)) {

                        failSubmission(
                                "Only approved students can submit assignments."
                        );
                        return;
                    }

                    if (studentName == null
                            || studentName.trim().isEmpty()
                            || registrationNumber == null
                            || registrationNumber.trim().isEmpty()
                            || department == null
                            || department.trim().isEmpty()) {

                        failSubmission(
                                "Your student profile is incomplete. Contact the administrator."
                        );
                        return;
                    }

                    studentName = studentName.trim();
                    registrationNumber = registrationNumber.trim();
                    department = department.trim();

                    findApprovedEnrollment(answer);
                })
                .addOnFailureListener(e ->
                        failSubmission(
                                "Unable to load student profile: " + e.getMessage()
                        )
                );
    }

    // ==========================================
    // FIND ACTUAL RANDOM-ID ENROLLMENT
    // ==========================================

    private void findApprovedEnrollment(String answer) {

        btnSubmit.setText("Checking Course Enrollment...");

        db.collection("enrollments")
                .whereEqualTo("studentId", registrationNumber)
                .whereEqualTo("courseId", courseId)
                .whereEqualTo("department", department)
                .whereEqualTo("status", "approved")
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (snapshot.isEmpty()) {

                        failSubmission(
                                "You do not have an approved enrollment in this course."
                        );
                        return;
                    }

                    // Enrollment documents use random Firestore IDs.
                    // Save the real document ID, not UID_courseId.

                    DocumentSnapshot enrollment =
                            snapshot.getDocuments().get(0);

                    enrollmentId = enrollment.getId();

                    verifySubmissionBeforeSaving(answer);
                })
                .addOnFailureListener(e ->
                        failSubmission(
                                "Unable to verify course enrollment: " + e.getMessage()
                        )
                );
    }

    // ==========================================
    // VERIFY DUPLICATE AND DEADLINE
    // ==========================================

    private void verifySubmissionBeforeSaving(String answer) {

        db.collection("submissions")
                .whereEqualTo("studentId", studentId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    boolean found = false;

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        String savedAssignmentId =
                                document.getString("assignmentId");

                        if (assignmentId.equals(savedAssignmentId)) {
                            found = true;
                            break;
                        }
                    }

                    if (found) {

                        submissionInProgress = false;
                        alreadySubmitted = true;

                        checkExistingSubmission();

                        showMessage(
                                "A submission for this assignment already exists."
                        );

                        return;
                    }

                    if (isPastDeadline()) {

                        submissionInProgress = false;

                        showMessage(
                                "The submission deadline has passed."
                        );

                        return;
                    }

                    saveSubmission(answer);
                })
                .addOnFailureListener(e -> {

                    failSubmission(
                            "Unable to verify submission: " + e.getMessage()
                    );
                });
    }
    // ==========================================
    // SAVE SUBMISSION
    // ==========================================

    private void saveSubmission(String answer) {

        Map<String, Object> submission = new HashMap<>();

        submission.put("studentId", studentId);
        submission.put("studentName", studentName);
        submission.put("registrationNumber", registrationNumber);
        submission.put("enrollmentId", enrollmentId);

        submission.put("assignmentId", assignmentId);
        submission.put("courseId", courseId);

        submission.put("answerText", answer);
        submission.put("status", "submitted");

        submission.put("submittedAt", FieldValue.serverTimestamp());

        btnSubmit.setText("Submitting...");

        db.collection("submissions")
                .document(getSubmissionDocumentId())
                .set(submission)
                .addOnSuccessListener(unused -> {

                    submissionInProgress = false;
                    alreadySubmitted = true;

                    etAnswer.setEnabled(false);

                    tvSubmissionStatus.setText(
                            "Status: Submitted"
                    );

                    btnSubmit.setEnabled(false);
                    btnSubmit.setText("Submitted");

                    showMessage(
                            "Assignment submitted successfully!"
                    );

                    checkExistingSubmission();
                })
                .addOnFailureListener(e -> {

                    submissionInProgress = false;

                    setSubmissionEnabled(true);
                    btnSubmit.setText("Submit Assignment");

                    showMessage(
                            "Submission failed: " + e.getMessage()
                    );
                });
    }

    // ==========================================
    // FAILURE HANDLING
    // ==========================================

    private void failSubmission(String message) {

        submissionInProgress = false;

        setSubmissionEnabled(true);
        btnSubmit.setText("Submit Assignment");

        showMessage(message);
    }

    // ==========================================
    // UTILITIES
    // ==========================================

    private void setSubmissionEnabled(boolean enabled) {
        btnSubmit.setEnabled(enabled);
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private String safeText(String value) {

        return value == null || value.trim().isEmpty()
                ? "Not provided"
                : value.trim();
    }
}
