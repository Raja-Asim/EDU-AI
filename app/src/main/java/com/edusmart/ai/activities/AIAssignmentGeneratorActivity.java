package com.edusmart.ai.activities;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.android.material.button.MaterialButton;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerativeBackend;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AIAssignmentGeneratorActivity extends AppCompatActivity {

    private android.widget.Spinner spinnerAICourse;
    private android.widget.Spinner spinnerAIAssignmentType;
    private android.widget.Spinner spinnerAIDifficulty;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private GenerativeModelFutures geminiModel;

    private ProgressBar progressAIAssignment;

    private final List<String> courseNames = new ArrayList<>();
    private final List<String> courseIds = new ArrayList<>();
    private final List<String> courseCodes = new ArrayList<>();
    private final List<String> courseTimetableIds = new ArrayList<>();

    private ArrayAdapter<String> courseAdapter;

    private EditText etAIAssignmentTopic;
    private EditText etAITotalMarks;
    private EditText etAINumberOfQuestions;
    private EditText etAIAdditionalInstructions;
    private EditText etAIGeneratedAssignment;

    private TextView tvSelectedDueDate;

    private MaterialButton btnSelectDueDate;
    private MaterialButton btnGenerateAIAssignment;
    private MaterialButton btnSaveAIAssignmentDraft;

    private Calendar selectedDueDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_assignment_generator);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initializeViews();

        try {
            GenerativeModel model = FirebaseAI
                    .getInstance(GenerativeBackend.googleAI())
                    .generativeModel("gemini-3.8-flash");

            geminiModel = GenerativeModelFutures.from(model);

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Unable to initialize Gemini: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }

        setupAssignmentTypeSpinner();
        setupDifficultySpinner();
        setupCourseSpinner();
        loadFacultyCourses();
    }

    private void initializeViews() {

        spinnerAICourse = findViewById(R.id.spinnerAICourse);
        spinnerAIAssignmentType = findViewById(R.id.spinnerAIAssignmentType);
        spinnerAIDifficulty = findViewById(R.id.spinnerAIDifficulty);

        etAIAssignmentTopic = findViewById(R.id.etAIAssignmentTopic);
        etAITotalMarks = findViewById(R.id.etAITotalMarks);
        etAINumberOfQuestions = findViewById(R.id.etAINumberOfQuestions);
        etAIAdditionalInstructions = findViewById(R.id.etAIAdditionalInstructions);
        etAIGeneratedAssignment = findViewById(R.id.etAIGeneratedAssignment);

        tvSelectedDueDate = findViewById(R.id.tvSelectedDueDate);

        btnSelectDueDate = findViewById(R.id.btnSelectDueDate);
        btnGenerateAIAssignment = findViewById(R.id.btnGenerateAIAssignment);
        btnSaveAIAssignmentDraft = findViewById(R.id.btnSaveAIAssignmentDraft);

        progressAIAssignment = findViewById(R.id.progressAIAssignment);
        progressAIAssignment.setVisibility(View.GONE);

        // The existing view ID is retained to avoid breaking XML references.
        btnSaveAIAssignmentDraft.setText("Publish Assignment");

        enablePreviewScrolling();

        btnSelectDueDate.setOnClickListener(v -> showDueDatePicker());

        btnGenerateAIAssignment.setOnClickListener(
                v -> validateAssignmentInputs()
        );

        btnSaveAIAssignmentDraft.setOnClickListener(
                v -> publishAssignment()
        );
    }

    // ---------------------------------------------------------
    // DUE DATE PICKER
    // ---------------------------------------------------------

    private void showDueDatePicker() {

        Calendar today = Calendar.getInstance();

        Calendar initialDate = selectedDueDate != null
                ? (Calendar) selectedDueDate.clone()
                : today;

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (datePicker, selectedYear, selectedMonth, selectedDay) -> {

                    Calendar chosenDate = Calendar.getInstance();

                    chosenDate.set(
                            selectedYear,
                            selectedMonth,
                            selectedDay,
                            23,
                            59,
                            59
                    );

                    chosenDate.set(Calendar.MILLISECOND, 999);

                    selectedDueDate = chosenDate;

                    SimpleDateFormat formatter =
                            new SimpleDateFormat(
                                    "EEEE, dd MMMM yyyy",
                                    Locale.getDefault()
                            );

                    tvSelectedDueDate.setText(
                            formatter.format(chosenDate.getTime())
                    );

                    tvSelectedDueDate.setTextColor(
                            Color.parseColor("#172B4D")
                    );

                    Toast.makeText(
                            this,
                            "Assignment deadline selected.",
                            Toast.LENGTH_SHORT
                    ).show();
                },
                initialDate.get(Calendar.YEAR),
                initialDate.get(Calendar.MONTH),
                initialDate.get(Calendar.DAY_OF_MONTH)
        );

        Calendar minimumDate = Calendar.getInstance();
        minimumDate.set(Calendar.HOUR_OF_DAY, 0);
        minimumDate.set(Calendar.MINUTE, 0);
        minimumDate.set(Calendar.SECOND, 0);
        minimumDate.set(Calendar.MILLISECOND, 0);

        dialog.getDatePicker().setMinDate(
                minimumDate.getTimeInMillis()
        );

        dialog.setTitle("Select Assignment Due Date");
        dialog.show();
    }

    private boolean validateDueDate() {

        if (selectedDueDate == null) {

            Toast.makeText(
                    this,
                    "Please select an assignment due date.",
                    Toast.LENGTH_SHORT
            ).show();

            return false;
        }

        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        Calendar deadline = (Calendar) selectedDueDate.clone();
        deadline.set(Calendar.HOUR_OF_DAY, 0);
        deadline.set(Calendar.MINUTE, 0);
        deadline.set(Calendar.SECOND, 0);
        deadline.set(Calendar.MILLISECOND, 0);

        if (deadline.before(today)) {

            Toast.makeText(
                    this,
                    "The due date cannot be in the past.",
                    Toast.LENGTH_SHORT
            ).show();

            return false;
        }

        return true;
    }

    private Date getDueDateTimestamp() {

        if (selectedDueDate == null) {
            return null;
        }

        return selectedDueDate.getTime();
    }

    // ---------------------------------------------------------
    // PREVIEW SCROLLING
    // ---------------------------------------------------------

    private void enablePreviewScrolling() {

        etAIGeneratedAssignment.setVerticalScrollBarEnabled(true);

        etAIGeneratedAssignment.setOverScrollMode(
                View.OVER_SCROLL_IF_CONTENT_SCROLLS
        );

        etAIGeneratedAssignment.setMovementMethod(
                android.text.method.ScrollingMovementMethod.getInstance()
        );

        etAIGeneratedAssignment.setOnTouchListener((view, event) -> {

            ViewParentHelper.requestDisallowIntercept(view, true);

            if (event.getAction() == MotionEvent.ACTION_UP
                    || event.getAction() == MotionEvent.ACTION_CANCEL) {

                ViewParentHelper.requestDisallowIntercept(view, false);
            }

            return false;
        });
    }

    private static class ViewParentHelper {

        static void requestDisallowIntercept(View view, boolean disallow) {

            android.view.ViewParent parent = view.getParent();

            while (parent != null) {
                parent.requestDisallowInterceptTouchEvent(disallow);
                parent = parent.getParent();
            }
        }
    }

    // ---------------------------------------------------------
    // PROFESSIONAL SPINNER ADAPTER
    // ---------------------------------------------------------


    private ArrayAdapter<String> createStyledSpinnerAdapter(
            List<String> items
    ) {

        return new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                items
        ) {

            @Override
            public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent
            ) {

                TextView textView = (TextView) super.getView(
                        position, convertView, parent
                );

                textView.setTextColor(Color.parseColor("#172B4D"));
                textView.setTextSize(14);
                textView.setTypeface(
                        android.graphics.Typeface.DEFAULT,
                        android.graphics.Typeface.BOLD
                );
                textView.setPadding(16, 12, 16, 12);
                textView.setSingleLine(true);
                textView.setEllipsize(android.text.TextUtils.TruncateAt.END);

                return textView;
            }

            @Override
            public View getDropDownView(
                    int position,
                    View convertView,
                    ViewGroup parent
            ) {

                TextView textView = (TextView) super.getDropDownView(
                        position, convertView, parent
                );

                textView.setTextColor(Color.parseColor("#172B4D"));
                textView.setTextSize(14);
                textView.setBackgroundColor(Color.WHITE);
                textView.setPadding(24, 16, 24, 16);
                textView.setMinHeight(52);

                return textView;
            }
        };
    }


    // ---------------------------------------------------------
    // ASSIGNMENT TYPE SPINNER
    // ---------------------------------------------------------

    private void setupAssignmentTypeSpinner() {

        List<String> assignmentTypes = Arrays.asList(
                "Select Assignment Type",
                "Theoretical",
                "Programming",
                "Practical / Lab",
                "Case Study"
        );

        spinnerAIAssignmentType.setAdapter(
                createStyledSpinnerAdapter(assignmentTypes)
        );
    }

    // ---------------------------------------------------------
    // DIFFICULTY SPINNER
    // ---------------------------------------------------------

    private void setupDifficultySpinner() {

        List<String> difficultyLevels = Arrays.asList(
                "Select Difficulty",
                "Easy",
                "Medium",
                "Hard",
                "Advanced"
        );

        spinnerAIDifficulty.setAdapter(
                createStyledSpinnerAdapter(difficultyLevels)
        );
    }

    // ---------------------------------------------------------
    // COURSE SPINNER
    // ---------------------------------------------------------

    private void setupCourseSpinner() {

        courseNames.clear();
        courseIds.clear();
        courseCodes.clear();
        courseTimetableIds.clear();

        courseNames.add("Loading your courses...");
        courseIds.add("");
        courseCodes.add("");
        courseTimetableIds.add("");

        courseAdapter = createStyledSpinnerAdapter(courseNames);
        spinnerAICourse.setAdapter(courseAdapter);
    }

    // ---------------------------------------------------------
    // LOAD FACULTY COURSES
    // ---------------------------------------------------------

    private void loadFacultyCourses() {

        if (auth.getCurrentUser() == null) {
            showCourseError("Please log in again.");
            return;
        }

        String facultyUid = auth.getCurrentUser().getUid();

        db.collection("timetable")
                .whereEqualTo("facultyId", facultyUid)
                .get()
                .addOnSuccessListener(snapshot -> {

                    courseNames.clear();
                    courseIds.clear();
                    courseCodes.clear();
                    courseTimetableIds.clear();

                    Set<String> loadedCourseIds = new HashSet<>();

                    courseNames.add("Select Your Course");
                    courseIds.add("");
                    courseCodes.add("");
                    courseTimetableIds.add("");

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        String courseId = document.getString("courseId");
                        String courseName = document.getString("courseName");
                        String courseCode = document.getString("courseCode");

                        if (courseId == null || courseId.trim().isEmpty()) {
                            continue;
                        }

                        if (!loadedCourseIds.add(courseId)) {
                            continue;
                        }

                        if (courseName == null || courseName.trim().isEmpty()) {
                            courseName = "Unnamed Course";
                        }

                        if (courseCode == null) {
                            courseCode = "";
                        }

                        String displayName = courseCode.isEmpty()
                                ? courseName
                                : courseCode + " - " + courseName;

                        courseIds.add(courseId);
                        courseNames.add(displayName);
                        courseCodes.add(courseCode);
                        courseTimetableIds.add(document.getId());
                    }

                    if (courseIds.size() == 1) {
                        courseNames.set(0, "No assigned courses found");
                    }

                    courseAdapter.notifyDataSetChanged();

                })
                .addOnFailureListener(error ->
                        showCourseError(
                                "Unable to load courses: " + error.getMessage()
                        )
                );
    }

    // ---------------------------------------------------------
    // VALIDATE INPUTS
    // ---------------------------------------------------------

    private void validateAssignmentInputs() {

        String courseId = getSelectedCourseId();

        String topic = etAIAssignmentTopic.getText().toString().trim();
        String marksText = etAITotalMarks.getText().toString().trim();
        String questionsText = etAINumberOfQuestions.getText().toString().trim();

        int typePosition = spinnerAIAssignmentType.getSelectedItemPosition();
        int difficultyPosition = spinnerAIDifficulty.getSelectedItemPosition();

        if (courseId.isEmpty()) {
            Toast.makeText(this, "Please select a course.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (getSelectedTimetableId().isEmpty()) {
            Toast.makeText(
                    this,
                    "Unable to identify the selected timetable.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (!validateDueDate()) {
            return;
        }

        if (topic.isEmpty()) {
            etAIAssignmentTopic.setError("Enter an assignment topic");
            etAIAssignmentTopic.requestFocus();
            return;
        }

        if (typePosition <= 0) {
            Toast.makeText(this, "Select an assignment type.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (difficultyPosition <= 0) {
            Toast.makeText(this, "Select a difficulty level.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (marksText.isEmpty()) {
            etAITotalMarks.setError("Enter total marks");
            etAITotalMarks.requestFocus();
            return;
        }

        if (questionsText.isEmpty()) {
            etAINumberOfQuestions.setError("Enter number of questions");
            etAINumberOfQuestions.requestFocus();
            return;
        }

        int marks;
        int questions;

        try {
            marks = Integer.parseInt(marksText);
            questions = Integer.parseInt(questionsText);

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter valid numbers.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (marks < 1 || marks > 500) {
            etAITotalMarks.setError("Marks must be between 1 and 500");
            etAITotalMarks.requestFocus();
            return;
        }

        if (questions < 1 || questions > 30) {
            etAINumberOfQuestions.setError("Questions must be between 1 and 30");
            etAINumberOfQuestions.requestFocus();
            return;
        }

        generateAssignmentWithGemini();
    }

    // ---------------------------------------------------------
    // GEMINI ASSIGNMENT GENERATION
    // ---------------------------------------------------------

    private void generateAssignmentWithGemini() {

        if (geminiModel == null) {
            Toast.makeText(
                    this,
                    "Gemini is not initialized. Please check your Firebase AI setup.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        String courseName = getSelectedCourseName();
        String courseCode = getSelectedCourseCode();

        String topic = etAIAssignmentTopic.getText().toString().trim();

        String assignmentType =
                spinnerAIAssignmentType.getSelectedItem().toString();

        String difficulty =
                spinnerAIDifficulty.getSelectedItem().toString();

        String marks = etAITotalMarks.getText().toString().trim();
        String questions = etAINumberOfQuestions.getText().toString().trim();

        String instructions =
                etAIAdditionalInstructions.getText().toString().trim();

        SimpleDateFormat dateFormatter =
                new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault());

        String dueDateText = dateFormatter.format(selectedDueDate.getTime());

        String prompt =
                "You are an experienced university lecturer and academic assessment designer. "
                        + "Create a complete, original university-level assignment using these details.\n\n"
                        + "COURSE: " + courseName + "\n"
                        + "COURSE CODE: " + courseCode + "\n"
                        + "TOPIC: " + topic + "\n"
                        + "ASSIGNMENT TYPE: " + assignmentType + "\n"
                        + "DIFFICULTY: " + difficulty + "\n"
                        + "TOTAL MARKS: " + marks + "\n"
                        + "NUMBER OF QUESTIONS: " + questions + "\n"
                        + "DUE DATE: " + dueDateText + "\n"
                        + "ADDITIONAL INSTRUCTIONS: " + instructions + "\n\n"
                        + "REQUIREMENTS:\n"
                        + "1. Give the assignment a professional title.\n"
                        + "2. Include course information, total marks and due date.\n"
                        + "3. Write a short, clear assignment overview.\n"
                        + "4. Include clear student instructions.\n"
                        + "5. Generate exactly " + questions + " numbered questions.\n"
                        + "6. Distribute marks across the questions so the total equals "
                        + marks + ".\n"
                        + "7. Match the requested assignment type and difficulty.\n"
                        + "8. Ensure questions are relevant to the selected topic and course.\n"
                        + "9. Avoid repetitive or ambiguous questions.\n"
                        + "10. Use clear academic language and readable formatting.\n"
                        + "11. Do not include answers or a marking solution unless explicitly "
                        + "requested in the additional instructions.\n\n"
                        + "Return the complete assignment as plain text with headings and numbered questions.";

        Content content = new Content.Builder()
                .addText(prompt)
                .build();

        setGenerationLoading(true);

        findViewById(R.id.cardAIGeneratedPreview)
                .setVisibility(View.VISIBLE);

        etAIGeneratedAssignment.setText("Generating your assignment...");
        btnSaveAIAssignmentDraft.setEnabled(false);

        ListenableFuture<GenerateContentResponse> future =
                geminiModel.generateContent(content);

        Futures.addCallback(
                future,
                new FutureCallback<GenerateContentResponse>() {

                    @Override
                    public void onSuccess(GenerateContentResponse response) {

                        runOnUiThread(() -> {

                            setGenerationLoading(false);

                            String generatedText = response.getText();

                            if (generatedText == null
                                    || generatedText.trim().isEmpty()) {

                                etAIGeneratedAssignment.setText("");

                                Toast.makeText(
                                        AIAssignmentGeneratorActivity.this,
                                        "Gemini returned an empty response. Please try again.",
                                        Toast.LENGTH_LONG
                                ).show();

                                return;
                            }

                            etAIGeneratedAssignment.setText(generatedText.trim());

                            etAIGeneratedAssignment.setSelection(0);
                            etAIGeneratedAssignment.scrollTo(0, 0);

                            btnSaveAIAssignmentDraft.setEnabled(true);

                            Toast.makeText(
                                    AIAssignmentGeneratorActivity.this,
                                    "Assignment generated successfully!",
                                    Toast.LENGTH_LONG
                            ).show();
                        });
                    }

                    @Override
                    public void onFailure(Throwable error) {

                        runOnUiThread(() -> {

                            setGenerationLoading(false);

                            etAIGeneratedAssignment.setText("");
                            btnSaveAIAssignmentDraft.setEnabled(false);

                            String msg = error != null ? error.getMessage() : "Unknown error";
                            if (msg != null && msg.contains("App attestation failed")) {
                                msg = "Firebase App Check attestation failed (403). Register your debug token from Logcat in Firebase Console -> App Check -> Apps -> Manage debug tokens.";
                            }

                            Toast.makeText(
                                    AIAssignmentGeneratorActivity.this,
                                    "Gemini generation failed: " + msg,
                                    Toast.LENGTH_LONG
                            ).show();
                        });
                    }

                },
                MoreExecutors.directExecutor()
        );
    }

    private void setGenerationLoading(boolean loading) {

        progressAIAssignment.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnGenerateAIAssignment.setEnabled(!loading);

        btnGenerateAIAssignment.setText(
                loading ? "Generating..." : "Generate Assignment"
        );
    }

    // ---------------------------------------------------------
    // PUBLISH ASSIGNMENT
    // ---------------------------------------------------------

    private void publishAssignment() {

        String courseId = getSelectedCourseId();
        String courseName = getSelectedCourseName();
        String courseCode = getSelectedCourseCode();
        String timetableId = getSelectedTimetableId();

        String topic = etAIAssignmentTopic.getText().toString().trim();
        String content = etAIGeneratedAssignment.getText().toString().trim();
        String instructions = etAIAdditionalInstructions.getText().toString().trim();

        int typePosition = spinnerAIAssignmentType.getSelectedItemPosition();
        int difficultyPosition = spinnerAIDifficulty.getSelectedItemPosition();

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (courseId.isEmpty() || timetableId.isEmpty()) {
            Toast.makeText(this, "Please select a valid course.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!validateDueDate()) {
            return;
        }

        if (topic.isEmpty()) {
            etAIAssignmentTopic.setError("Enter assignment topic");
            return;
        }

        if (content.isEmpty()
                || content.equals("Generating your assignment...")) {

            Toast.makeText(
                    this,
                    "Generate assignment content before publishing.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (typePosition <= 0 || difficultyPosition <= 0) {
            Toast.makeText(
                    this,
                    "Select assignment type and difficulty.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String marksText = etAITotalMarks.getText().toString().trim();
        String questionsText = etAINumberOfQuestions.getText().toString().trim();

        if (marksText.isEmpty() || questionsText.isEmpty()) {
            Toast.makeText(
                    this,
                    "Enter marks and question count.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        int marks;
        int questions;

        try {
            marks = Integer.parseInt(marksText);
            questions = Integer.parseInt(questionsText);

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Enter valid numeric values.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (marks < 1 || marks > 500) {
            etAITotalMarks.setError("Marks must be between 1 and 500");
            return;
        }

        if (questions < 1 || questions > 30) {
            etAINumberOfQuestions.setError("Questions must be between 1 and 30");
            return;
        }

        String facultyUid = auth.getCurrentUser().getUid();

        btnSaveAIAssignmentDraft.setEnabled(false);
        btnSaveAIAssignmentDraft.setText("Publishing...");

        db.collection("users")
                .document(facultyUid)
                .get()
                .addOnSuccessListener(userDocument -> {

                    if (!userDocument.exists()) {
                        resetPublishButton();

                        Toast.makeText(
                                this,
                                "Faculty profile not found.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    String facultyName = userDocument.getString("fullName");
                    String department = userDocument.getString("department");

                    if (facultyName == null || facultyName.trim().isEmpty()
                            || department == null || department.trim().isEmpty()) {

                        resetPublishButton();

                        Toast.makeText(
                                this,
                                "Your faculty profile is missing name or department.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    Map<String, Object> assignment = new HashMap<>();

                    assignment.put("courseId", courseId);
                    assignment.put("courseName", courseName);
                    assignment.put("courseCode", courseCode);
                    assignment.put("timetableId", timetableId);

                    assignment.put("facultyId", facultyUid);
                    assignment.put("facultyName", facultyName);
                    assignment.put("department", department);

                    assignment.put("title", topic);
                    assignment.put("topic", topic);

                    assignment.put(
                            "assignmentType",
                            spinnerAIAssignmentType.getSelectedItem().toString()
                    );

                    assignment.put(
                            "difficulty",
                            spinnerAIDifficulty.getSelectedItem().toString()
                    );

                    assignment.put("totalMarks", marks);
                    assignment.put("questionCount", questions);

                    assignment.put("instructions", instructions);
                    assignment.put("content", content);

                    assignment.put("dueDate", getDueDateTimestamp());

                    // Publish immediately instead of saving as draft.
                    assignment.put("status", "published");

                    assignment.put("createdAt", FieldValue.serverTimestamp());
                    assignment.put("updatedAt", FieldValue.serverTimestamp());

                    db.collection("assignments")
                            .add(assignment)
                            .addOnSuccessListener(documentReference -> {

                                Toast.makeText(
                                        this,
                                        "Assignment published successfully!",
                                        Toast.LENGTH_LONG
                                ).show();

                                finish();

                            })
                            .addOnFailureListener(error -> {

                                resetPublishButton();

                                Toast.makeText(
                                        this,
                                        "Unable to publish assignment: "
                                                + error.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();

                            });

                })
                .addOnFailureListener(error -> {

                    resetPublishButton();

                    Toast.makeText(
                            this,
                            "Unable to load faculty profile: "
                                    + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                });
    }

    private void resetPublishButton() {

        btnSaveAIAssignmentDraft.setEnabled(true);
        btnSaveAIAssignmentDraft.setText("Publish Assignment");
    }

    // ---------------------------------------------------------
    // COURSE ERROR HANDLING
    // ---------------------------------------------------------

    private void showCourseError(String message) {

        courseNames.clear();
        courseIds.clear();
        courseCodes.clear();
        courseTimetableIds.clear();

        courseNames.add("Unable to load courses");
        courseIds.add("");
        courseCodes.add("");
        courseTimetableIds.add("");

        if (courseAdapter != null) {
            courseAdapter.notifyDataSetChanged();
        }

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // ---------------------------------------------------------
    // SELECTED COURSE HELPERS
    // ---------------------------------------------------------

    public String getSelectedCourseId() {

        int position = spinnerAICourse.getSelectedItemPosition();

        if (position < 0 || position >= courseIds.size()) {
            return "";
        }

        return courseIds.get(position);
    }

    public String getSelectedCourseName() {

        int position = spinnerAICourse.getSelectedItemPosition();

        if (position <= 0 || position >= courseNames.size()) {
            return "";
        }

        String name = courseNames.get(position);
        String code = getSelectedCourseCode();

        if (!code.isEmpty() && name.startsWith(code + " - ")) {
            return name.substring((code + " - ").length());
        }

        return name;
    }

    public String getSelectedCourseCode() {

        int position = spinnerAICourse.getSelectedItemPosition();

        if (position < 0 || position >= courseCodes.size()) {
            return "";
        }

        return courseCodes.get(position);
    }

    public String getSelectedTimetableId() {

        int position = spinnerAICourse.getSelectedItemPosition();

        if (position < 0 || position >= courseTimetableIds.size()) {
            return "";
        }

        return courseTimetableIds.get(position);
    }
}
