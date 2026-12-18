
package com.edusmart.ai.activities;

import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Scope;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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

    private ActivityResultLauncher<IntentSenderRequest>
            driveAuthorizationLauncher;

    private String assignmentId;
    private String studentId;
    private String courseId;
    private String facultyId;

    private String studentName;
    private String registrationNumber;
    private String department;
    private String enrollmentId;

    private String driveAccessToken;
    private String driveFileId;
    private String driveWebViewLink;

    private long totalMarks = 0;
    private Timestamp assignmentDueDate;

    private boolean pdfUploadInProgress = false;
    private boolean alreadySubmitted = false;
    private boolean assignmentLoaded = false;
    private boolean submissionInProgress = false;

    private final ExecutorService driveUploadExecutor =
            Executors.newSingleThreadExecutor();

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

                    if (uri == null) {
                        return;
                    }

                    selectedPdfUri = uri;
                    selectedPdfName = getFileName(uri);

                    driveFileId = null;
                    driveWebViewLink = null;

                    tvSelectedPdfName.setText(selectedPdfName);
                    layoutSelectedPdf.setVisibility(View.VISIBLE);

                    requestDriveAuthorization();
                }
        );

        driveAuthorizationLauncher = registerForActivityResult(
                new ActivityResultContracts.StartIntentSenderForResult(),
                result -> {

                    if (result.getResultCode() != RESULT_OK
                            || result.getData() == null) {

                        showMessage(
                                "Google Drive authorization was cancelled."
                        );
                        return;
                    }

                    try {

                        AuthorizationResult authorizationResult =
                                Identity.getAuthorizationClient(this)
                                        .getAuthorizationResultFromIntent(
                                                result.getData()
                                        );

                        driveAccessToken =
                                authorizationResult.getAccessToken();

                        if (driveAccessToken != null
                                && !driveAccessToken.isEmpty()
                                && selectedPdfUri != null) {

                            uploadPdfToDrive(
                                    driveAccessToken,
                                    selectedPdfUri
                            );

                        } else {

                            showMessage(
                                    "Unable to obtain Google Drive access."
                            );
                        }

                    } catch (ApiException e) {

                        showMessage(
                                "Authorization failed: " + e.getMessage()
                        );
                    }
                }
        );

        btnSubmit.setOnClickListener(v -> submitAssignment());

        loadAssignment();
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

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
        cardGradingResult.setVisibility(View.GONE);

        btnAttachPdf.setOnClickListener(v -> {

            if (pdfUploadInProgress || submissionInProgress) {
                showMessage("Please wait for the current operation.");
                return;
            }

            pdfPickerLauncher.launch(
                    new String[]{"application/pdf"}
            );
        });

        btnRemovePdf.setOnClickListener(v -> {

            if (pdfUploadInProgress || submissionInProgress) {
                showMessage("Please wait for the current operation.");
                return;
            }

            selectedPdfUri = null;
            selectedPdfName = null;
            driveFileId = null;
            driveWebViewLink = null;

            layoutSelectedPdf.setVisibility(View.GONE);

            showMessage("PDF attachment removed.");
        });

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

                        showMessage(
                                "Assignment is no longer available."
                        );

                        finish();
                        return;
                    }

                    courseId = document.getString("courseId");
                    facultyId = document.getString("facultyId");

                    tvTitle.setText(
                            safeText(document.getString("title"))
                    );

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

                    tvMarks.setText(
                            "Total Marks: " + totalMarks
                    );

                    assignmentDueDate =
                            document.getTimestamp("dueDate");

                    displayDueDate();

                    assignmentLoaded = true;

                    checkExistingSubmission();

                })
                .addOnFailureListener(e -> {

                    progressBar.setVisibility(View.GONE);

                    showMessage(
                            "Unable to load assignment: " + e.getMessage()
                    );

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

            tvDueDate.setText(
                    "Deadline passed: " + formattedDate
            );

        } else {

            tvDueDate.setText(
                    "Due: " + formattedDate
            );
        }
    }

    private boolean isPastDeadline() {

        if (assignmentDueDate == null) {
            return false;
        }

        return Timestamp.now().compareTo(assignmentDueDate) > 0;
    }

    // ==========================================
    // FILE NAME
    // ==========================================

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

    private String getSubmissionDocumentId() {
        return studentId + "_" + assignmentId;
    }

    // ==========================================
    // CHECK EXISTING SUBMISSION
    // ==========================================

    private void checkExistingSubmission() {

        db.collection("submissions")
                .whereEqualTo("studentId", studentId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    DocumentSnapshot existingDocument = null;

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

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
    // GRADING RESULT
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

    // ==========================================
    // GOOGLE DRIVE AUTHORIZATION
    // ==========================================

    private void requestDriveAuthorization() {

        AuthorizationRequest request =
                AuthorizationRequest.builder()
                        .setRequestedScopes(
                                Arrays.asList(
                                        new Scope(
                                                "https://www.googleapis.com/auth/drive.file"
                                        )
                                )
                        )
                        .build();

        Identity.getAuthorizationClient(this)
                .authorize(request)
                .addOnSuccessListener(result -> {

                    if (result.hasResolution()) {

                        driveAuthorizationLauncher.launch(
                                new IntentSenderRequest.Builder(
                                        result.getPendingIntent()
                                                .getIntentSender()
                                ).build()
                        );

                    } else {

                        driveAccessToken = result.getAccessToken();

                        if (driveAccessToken != null
                                && !driveAccessToken.isEmpty()) {

                            uploadPdfToDrive(
                                    driveAccessToken,
                                    selectedPdfUri
                            );

                        } else {

                            showMessage(
                                    "Unable to obtain Google Drive access."
                            );
                        }
                    }
                })
                .addOnFailureListener(e ->
                        showMessage(
                                "Drive authorization failed: "
                                        + e.getMessage()
                        )
                );
    }

    // ==========================================
    // SUBMIT ASSIGNMENT
    // ==========================================

    private void submitAssignment() {

        if (!assignmentLoaded
                || submissionInProgress
                || alreadySubmitted) {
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

        if (pdfUploadInProgress) {

            showMessage(
                    "Please wait until the PDF upload finishes."
            );

            return;
        }

        if (selectedPdfUri != null
                && (driveFileId == null || driveFileId.trim().isEmpty())) {

            showMessage(
                    "Your PDF has not uploaded successfully. Please attach it again."
            );

            return;
        }

        String answer = etAnswer.getText().toString().trim();

        if (answer.isEmpty()
                && (driveFileId == null || driveFileId.trim().isEmpty())) {

            etAnswer.setError(
                    "Write an answer or attach a PDF"
            );

            etAnswer.requestFocus();
            return;
        }

        if (courseId == null || courseId.trim().isEmpty()) {

            showMessage("Course information is missing.");
            return;
        }

        if (totalMarks <= 0) {

            showMessage(
                    "Assignment marks are not configured correctly."
            );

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

                        failSubmission(
                                "Student profile was not found."
                        );

                        return;
                    }

                    String role = user.getString("role");
                    String status = user.getString("status");

                    studentName = user.getString("fullName");

                    registrationNumber =
                            user.getString("registrationNumber");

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
                                "Unable to load student profile: "
                                        + e.getMessage()
                        )
                );
    }

    // ==========================================
    // FIND APPROVED RANDOM-ID ENROLLMENT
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

                    DocumentSnapshot enrollment =
                            snapshot.getDocuments().get(0);

                    enrollmentId = enrollment.getId();

                    verifySubmissionBeforeSaving(answer);
                })
                .addOnFailureListener(e ->
                        failSubmission(
                                "Unable to verify course enrollment: "
                                        + e.getMessage()
                        )
                );
    }

    // ==========================================
    // CHECK DUPLICATE SUBMISSION
    // ==========================================

    private void verifySubmissionBeforeSaving(String answer) {

        db.collection("submissions")
                .whereEqualTo("studentId", studentId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    boolean found = false;

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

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

                        setSubmissionEnabled(false);

                        btnSubmit.setText("Deadline Passed");

                        showMessage(
                                "The submission deadline has passed."
                        );

                        return;
                    }

                    if (driveFileId != null
                            && !driveFileId.trim().isEmpty()) {

                        sharePdfWithFaculty(answer);

                    } else {

                        saveSubmission(answer);
                    }
                })
                .addOnFailureListener(e ->
                        failSubmission(
                                "Unable to verify submission: "
                                        + e.getMessage()
                        )
                );
    }

    // ==========================================
    // SHARE PDF WITH ASSIGNED FACULTY
    // ==========================================

    private void sharePdfWithFaculty(String answer) {

        if (facultyId == null || facultyId.trim().isEmpty()) {

            failSubmission(
                    "The assignment does not contain an assigned faculty ID."
            );

            return;
        }

        btnSubmit.setText("Verifying Faculty...");

        db.collection("users")
                .document(facultyId)
                .get()
                .addOnSuccessListener(faculty -> {

                    if (!faculty.exists()
                            || !"faculty".equalsIgnoreCase(
                            faculty.getString("role"))
                            || !"approved".equalsIgnoreCase(
                            faculty.getString("status"))) {

                        failSubmission(
                                "The assigned faculty profile is unavailable or not approved."
                        );

                        return;
                    }

                    String facultyEmail =
                            faculty.getString("email");

                    if (facultyEmail == null
                            || facultyEmail.trim().isEmpty()) {

                        failSubmission(
                                "The assigned faculty email is missing."
                        );

                        return;
                    }

                    if (driveAccessToken == null
                            || driveAccessToken.trim().isEmpty()) {

                        failSubmission(
                                "Google Drive authorization is unavailable. Please attach the PDF again."
                        );

                        return;
                    }

                    btnSubmit.setText(
                            "Sharing PDF with Faculty..."
                    );

                    driveUploadExecutor.execute(() -> {

                        HttpURLConnection connection = null;

                        try {

                            String encodedFileId =
                                    Uri.encode(driveFileId);

                            URL shareUrl = new URL(
                                    "https://www.googleapis.com/drive/v3/files/"
                                            + encodedFileId
                                            + "/permissions"
                                            + "?sendNotificationEmail=true"
                                            + "&fields=id,type,role,emailAddress"
                            );

                            connection =
                                    (HttpURLConnection) shareUrl.openConnection();

                            connection.setRequestMethod("POST");
                            connection.setDoOutput(true);
                            connection.setConnectTimeout(30000);
                            connection.setReadTimeout(60000);

                            connection.setRequestProperty(
                                    "Authorization",
                                    "Bearer " + driveAccessToken
                            );

                            connection.setRequestProperty(
                                    "Content-Type",
                                    "application/json; charset=UTF-8"
                            );

                            JSONObject permission = new JSONObject();

                            permission.put("type", "user");
                            permission.put("role", "reader");
                            permission.put(
                                    "emailAddress",
                                    facultyEmail.trim()
                            );

                            try (OutputStream output =
                                         connection.getOutputStream()) {

                                output.write(
                                        permission.toString()
                                                .getBytes("UTF-8")
                                );
                            }

                            int responseCode =
                                    connection.getResponseCode();

                            if (responseCode != HttpURLConnection.HTTP_OK
                                    && responseCode
                                    != HttpURLConnection.HTTP_CREATED) {

                                throw new IOException(
                                        "Google Drive sharing failed. HTTP "
                                                + responseCode
                                                + ": "
                                                + readConnectionError(connection)
                                );
                            }

                            runOnUiThread(
                                    () -> saveSubmission(answer)
                            );

                        } catch (Exception e) {

                            runOnUiThread(() ->
                                    failSubmission(
                                            "Unable to share PDF with faculty: "
                                                    + e.getMessage()
                                    )
                            );

                        } finally {

                            if (connection != null) {
                                connection.disconnect();
                            }
                        }
                    });
                })
                .addOnFailureListener(e ->
                        failSubmission(
                                "Unable to retrieve assigned faculty: "
                                        + e.getMessage()
                        )
                );
    }

    // ==========================================
    // SAVE SUBMISSION TO FIRESTORE
    // ==========================================

    private void saveSubmission(String answer) {

        if (facultyId == null || facultyId.trim().isEmpty()) {
            failSubmission("The assigned faculty information is missing. Please reopen the assignment and try again.");
            return;
        }

        Map<String, Object> submission = new HashMap<>();

        // Required for secure faculty-side submission queries.
        submission.put("facultyId", facultyId.trim());

        submission.put("studentId", studentId);
        submission.put("studentName", studentName);
        submission.put("registrationNumber", registrationNumber);
        submission.put("enrollmentId", enrollmentId);

        submission.put("assignmentId", assignmentId);
        submission.put("courseId", courseId);

        submission.put("answerText", answer);

        if (driveFileId != null
                && !driveFileId.trim().isEmpty()) {

            submission.put("driveFileId", driveFileId);

            submission.put(
                    "driveWebViewLink",
                    driveWebViewLink == null ? "" : driveWebViewLink
            );

            submission.put(
                    "pdfFileName",
                    selectedPdfName == null
                            ? "Attached PDF"
                            : selectedPdfName
            );
        }

        submission.put("status", "submitted");

        submission.put(
                "submittedAt",
                FieldValue.serverTimestamp()
        );

        btnSubmit.setText("Submitting...");

        db.collection("submissions")
                .document(getSubmissionDocumentId())
                .set(submission)
                .addOnSuccessListener(unused -> {

                    submissionInProgress = false;
                    alreadySubmitted = true;

                    etAnswer.setEnabled(false);

                    btnAttachPdf.setEnabled(false);
                    btnRemovePdf.setEnabled(false);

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

                    btnSubmit.setText(
                            "Submit Assignment"
                    );

                    showMessage(
                            "Submission failed: " + e.getMessage()
                    );
                });
    }

    // ==========================================
    // UPLOAD PDF TO GOOGLE DRIVE
    // ==========================================

    private void uploadPdfToDrive(
            String accessToken,
            Uri pdfUri
    ) {

        if (accessToken == null
                || accessToken.isEmpty()
                || pdfUri == null) {

            showMessage(
                    "Drive authorization or PDF is missing."
            );

            return;
        }

        pdfUploadInProgress = true;

        btnAttachPdf.setEnabled(false);
        btnRemovePdf.setEnabled(false);

        btnSubmit.setText("Uploading PDF...");

        driveUploadExecutor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                long fileSize = -1;

                try (AssetFileDescriptor afd =
                             getContentResolver()
                                     .openAssetFileDescriptor(pdfUri, "r")) {

                    if (afd != null) {
                        fileSize = afd.getLength();
                    }
                }

                JSONObject metadata = new JSONObject();

                metadata.put("name", selectedPdfName);
                metadata.put("mimeType", "application/pdf");

                URL uploadUrl = new URL(
                        "https://www.googleapis.com/upload/drive/v3/files"
                                + "?uploadType=resumable"
                                + "&fields=id,name,mimeType,webViewLink"
                );

                connection =
                        (HttpURLConnection) uploadUrl.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setConnectTimeout(30000);
                connection.setReadTimeout(120000);

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + accessToken
                );

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setRequestProperty(
                        "X-Upload-Content-Type",
                        "application/pdf"
                );

                if (fileSize >= 0) {

                    connection.setRequestProperty(
                            "X-Upload-Content-Length",
                            String.valueOf(fileSize)
                    );
                }

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(
                            metadata.toString().getBytes("UTF-8")
                    );
                }

                int startCode = connection.getResponseCode();

                if (startCode != HttpURLConnection.HTTP_OK) {

                    throw new IOException(
                            "Unable to start Drive upload. HTTP "
                                    + startCode
                                    + ": "
                                    + readConnectionError(connection)
                    );
                }

                String sessionUrl =
                        connection.getHeaderField("Location");

                connection.disconnect();
                connection = null;

                if (sessionUrl == null || sessionUrl.isEmpty()) {

                    throw new IOException(
                            "Drive upload session was not created."
                    );
                }

                URL sessionEndpoint = new URL(sessionUrl);

                connection =
                        (HttpURLConnection) sessionEndpoint.openConnection();

                connection.setRequestMethod("PUT");
                connection.setDoOutput(true);
                connection.setConnectTimeout(30000);
                connection.setReadTimeout(120000);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/pdf"
                );

                if (fileSize >= 0) {

                    connection.setFixedLengthStreamingMode(fileSize);

                } else {

                    connection.setChunkedStreamingMode(256 * 1024);
                }

                try (InputStream input =
                             getContentResolver().openInputStream(pdfUri);
                     OutputStream output =
                             connection.getOutputStream()) {

                    if (input == null) {

                        throw new IOException(
                                "Unable to read selected PDF."
                        );
                    }

                    byte[] buffer = new byte[64 * 1024];

                    int bytesRead;

                    while ((bytesRead = input.read(buffer)) != -1) {

                        output.write(buffer, 0, bytesRead);
                    }

                    output.flush();
                }

                int uploadCode = connection.getResponseCode();

                if (uploadCode != HttpURLConnection.HTTP_OK
                        && uploadCode != HttpURLConnection.HTTP_CREATED) {

                    throw new IOException(
                            "PDF upload failed. HTTP "
                                    + uploadCode
                                    + ": "
                                    + readConnectionError(connection)
                    );
                }

                StringBuilder response = new StringBuilder();

                try (InputStream input =
                             connection.getInputStream()) {

                    byte[] buffer = new byte[4096];

                    int count;

                    while ((count = input.read(buffer)) != -1) {

                        response.append(
                                new String(buffer, 0, count, "UTF-8")
                        );
                    }
                }

                JSONObject result =
                        new JSONObject(response.toString());

                String uploadedId = result.getString("id");
                String uploadedName = result.getString("name");

                String uploadedLink = result.optString(
                        "webViewLink",
                        "https://drive.google.com/file/d/"
                                + uploadedId
                                + "/view"
                );

                if (uploadedLink.trim().isEmpty()) {

                    uploadedLink =
                            "https://drive.google.com/file/d/"
                                    + uploadedId
                                    + "/view";
                }

                final String finalLink = uploadedLink;

                runOnUiThread(() -> {

                    driveFileId = uploadedId;
                    driveWebViewLink = finalLink;
                    selectedPdfName = uploadedName;

                    tvSelectedPdfName.setText(uploadedName);

                    pdfUploadInProgress = false;

                    btnAttachPdf.setEnabled(true);
                    btnRemovePdf.setEnabled(true);

                    if (!alreadySubmitted
                            && !submissionInProgress) {

                        btnSubmit.setText(
                                "Submit Assignment"
                        );
                    }

                    showMessage(
                            "PDF uploaded successfully. It will be shared with your assigned faculty when you submit."
                    );
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    pdfUploadInProgress = false;

                    driveFileId = null;
                    driveWebViewLink = null;

                    btnAttachPdf.setEnabled(true);
                    btnRemovePdf.setEnabled(true);

                    if (!alreadySubmitted
                            && !submissionInProgress) {

                        btnSubmit.setText(
                                "Submit Assignment"
                        );
                    }

                    showMessage(
                            "PDF upload failed: " + e.getMessage()
                    );
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // ==========================================
    // READ HTTP ERROR
    // ==========================================

    private String readConnectionError(
            HttpURLConnection connection
    ) {

        try (InputStream input = connection.getErrorStream()) {

            if (input == null) {
                return "No additional error details.";
            }

            ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

            byte[] buffer = new byte[4096];

            int count;

            while ((count = input.read(buffer)) != -1) {

                output.write(buffer, 0, count);
            }

            return output.toString("UTF-8");

        } catch (Exception ignored) {

            return "Unable to read error details.";
        }
    }

    // ==========================================
    // FAILURE HANDLING
    // ==========================================

    private void failSubmission(String message) {

        submissionInProgress = false;

        setSubmissionEnabled(true);

        btnSubmit.setText(
                "Submit Assignment"
        );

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

    @Override
    protected void onDestroy() {

        super.onDestroy();

        driveUploadExecutor.shutdown();
    }
}
