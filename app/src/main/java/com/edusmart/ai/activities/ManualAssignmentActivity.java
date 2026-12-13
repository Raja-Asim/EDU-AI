package com.edusmart.ai.activities;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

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

public class ManualAssignmentActivity extends AppCompatActivity {

    private Spinner spinnerCourse;
    private Spinner spinnerAssignmentType;
    private Spinner spinnerDifficulty;

    private EditText etTitle;
    private EditText etTopic;
    private EditText etMarks;
    private EditText etQuestions;
    private EditText etInstructions;
    private EditText etContent;

    private TextView tvSelectedDueDate;

    private MaterialButton btnSelectDueDate;
    private MaterialButton btnSaveDraft;
    private MaterialButton btnPublish;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private Calendar selectedDueDate;

    private final List<String> courseNames = new ArrayList<>();
    private final List<String> courseIds = new ArrayList<>();
    private final List<String> courseCodes = new ArrayList<>();
    private final List<String> timetableIds = new ArrayList<>();

    private ArrayAdapter<String> courseAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual_assignment);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initializeViews();
        setupSpinners();
        loadFacultyCourses();
    }

    private void initializeViews() {

        spinnerCourse = findViewById(R.id.spinnerManualCourse);
        spinnerAssignmentType = findViewById(R.id.spinnerManualType);
        spinnerDifficulty = findViewById(R.id.spinnerManualDifficulty);

        etTitle = findViewById(R.id.etManualTitle);
        etTopic = findViewById(R.id.etManualTopic);
        etMarks = findViewById(R.id.etManualMarks);
        etQuestions = findViewById(R.id.etManualQuestions);
        etInstructions = findViewById(R.id.etManualInstructions);
        etContent = findViewById(R.id.etManualContent);

        tvSelectedDueDate = findViewById(R.id.tvManualDueDate);

        btnSelectDueDate = findViewById(R.id.btnManualSelectDueDate);
        btnSaveDraft = findViewById(R.id.btnManualSaveDraft);
        btnPublish = findViewById(R.id.btnManualPublish);

        btnSelectDueDate.setOnClickListener(v -> showDueDatePicker());

        btnSaveDraft.setOnClickListener(v -> saveAssignment("draft"));

        btnPublish.setOnClickListener(v -> saveAssignment("published"));
    }

    private void setupSpinners() {

        List<String> types = Arrays.asList(
                "Select Assignment Type",
                "Theoretical",
                "Programming",
                "Practical / Lab",
                "Case Study"
        );

        List<String> difficulties = Arrays.asList(
                "Select Difficulty",
                "Easy",
                "Medium",
                "Hard",
                "Advanced"
        );

        spinnerAssignmentType.setAdapter(createAdapter(types));
        spinnerDifficulty.setAdapter(createAdapter(difficulties));

        courseNames.add("Loading courses...");
        courseIds.add("");
        courseCodes.add("");
        timetableIds.add("");

        courseAdapter = createAdapter(courseNames);
        spinnerCourse.setAdapter(courseAdapter);
    }

    private ArrayAdapter<String> createAdapter(List<String> items) {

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

                TextView text = (TextView) super.getView(
                        position, convertView, parent
                );

                text.setTextColor(Color.parseColor("#172B4D"));
                text.setTextSize(14);
                text.setPadding(16, 12, 16, 12);

                return text;
            }

            @Override
            public View getDropDownView(
                    int position,
                    View convertView,
                    ViewGroup parent
            ) {

                TextView text = (TextView) super.getDropDownView(
                        position, convertView, parent
                );

                text.setTextColor(Color.parseColor("#172B4D"));
                text.setBackgroundColor(Color.WHITE);
                text.setPadding(24, 18, 24, 18);

                return text;
            }
        };
    }

    private void loadFacultyCourses() {

        if (auth.getCurrentUser() == null) {
            showMessage("Please log in again.");
            finish();
            return;
        }

        String facultyId = auth.getCurrentUser().getUid();

        db.collection("timetable")
                .whereEqualTo("facultyId", facultyId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    courseNames.clear();
                    courseIds.clear();
                    courseCodes.clear();
                    timetableIds.clear();

                    courseNames.add("Select Your Course");
                    courseIds.add("");
                    courseCodes.add("");
                    timetableIds.add("");

                    Set<String> loaded = new HashSet<>();

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        String courseId = document.getString("courseId");

                        if (courseId == null || courseId.trim().isEmpty()
                                || !loaded.add(courseId)) {
                            continue;
                        }

                        String courseName = document.getString("courseName");
                        String courseCode = document.getString("courseCode");

                        if (courseName == null) {
                            courseName = "Unnamed Course";
                        }

                        if (courseCode == null) {
                            courseCode = "";
                        }

                        String displayName = courseCode.isEmpty()
                                ? courseName
                                : courseCode + " - " + courseName;

                        courseNames.add(displayName);
                        courseIds.add(courseId);
                        courseCodes.add(courseCode);
                        timetableIds.add(document.getId());
                    }

                    if (courseIds.size() == 1) {
                        courseNames.set(0, "No assigned courses found");
                    }

                    courseAdapter.notifyDataSetChanged();

                })
                .addOnFailureListener(error ->
                        showMessage("Unable to load courses: " + error.getMessage())
                );
    }

    private void showDueDatePicker() {

        Calendar initial = selectedDueDate != null
                ? (Calendar) selectedDueDate.clone()
                : Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (picker, year, month, day) -> {

                    selectedDueDate = Calendar.getInstance();

                    selectedDueDate.set(
                            year, month, day, 23, 59, 59
                    );

                    selectedDueDate.set(Calendar.MILLISECOND, 999);

                    SimpleDateFormat format =
                            new SimpleDateFormat(
                                    "EEEE, dd MMMM yyyy",
                                    Locale.getDefault()
                            );

                    tvSelectedDueDate.setText(
                            format.format(selectedDueDate.getTime())
                    );
                },
                initial.get(Calendar.YEAR),
                initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH)
        );

        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        dialog.getDatePicker().setMinDate(today.getTimeInMillis());
        dialog.setTitle("Select Assignment Due Date");
        dialog.show();
    }

    private void saveAssignment(String status) {

        if (auth.getCurrentUser() == null) {
            showMessage("Please log in again.");
            return;
        }

        int position = spinnerCourse.getSelectedItemPosition();

        if (position <= 0 || position >= courseIds.size()) {
            showMessage("Please select a valid course.");
            return;
        }

        if (selectedDueDate == null) {
            showMessage("Please select a due date.");
            return;
        }

        if (selectedDueDate.getTimeInMillis() < System.currentTimeMillis()
                && !isToday(selectedDueDate)) {
            showMessage("The due date cannot be in the past.");
            return;
        }

        String title = etTitle.getText().toString().trim();
        String topic = etTopic.getText().toString().trim();
        String marksText = etMarks.getText().toString().trim();
        String questionsText = etQuestions.getText().toString().trim();
        String instructions = etInstructions.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        if (title.isEmpty()) {
            etTitle.setError("Enter assignment title");
            etTitle.requestFocus();
            return;
        }

        if (topic.isEmpty()) {
            etTopic.setError("Enter assignment topic");
            etTopic.requestFocus();
            return;
        }

        if (spinnerAssignmentType.getSelectedItemPosition() <= 0
                || spinnerDifficulty.getSelectedItemPosition() <= 0) {
            showMessage("Select assignment type and difficulty.");
            return;
        }

        if (marksText.isEmpty() || questionsText.isEmpty()) {
            showMessage("Enter total marks and question count.");
            return;
        }

        if (content.isEmpty()) {
            etContent.setError("Enter assignment questions/content");
            etContent.requestFocus();
            return;
        }

        int marks;
        int questions;

        try {
            marks = Integer.parseInt(marksText);
            questions = Integer.parseInt(questionsText);
        } catch (NumberFormatException e) {
            showMessage("Enter valid numeric values.");
            return;
        }

        if (marks < 1 || marks > 500) {
            etMarks.setError("Marks must be between 1 and 500");
            return;
        }

        if (questions < 1 || questions > 30) {
            etQuestions.setError("Questions must be between 1 and 30");
            return;
        }

        String facultyId = auth.getCurrentUser().getUid();

        btnSaveDraft.setEnabled(false);
        btnPublish.setEnabled(false);

        db.collection("users")
                .document(facultyId)
                .get()
                .addOnSuccessListener(user -> {

                    if (!user.exists()) {
                        resetButtons();
                        showMessage("Faculty profile not found.");
                        return;
                    }

                    String facultyName = user.getString("fullName");
                    String department = user.getString("department");

                    if (facultyName == null || facultyName.trim().isEmpty()
                            || department == null || department.trim().isEmpty()) {
                        resetButtons();
                        showMessage("Faculty name or department is missing.");
                        return;
                    }

                    Map<String, Object> assignment = new HashMap<>();

                    assignment.put("title", title);
                    assignment.put("courseId", courseIds.get(position));
                    assignment.put("courseName", getCourseName(position));
                    assignment.put("courseCode", courseCodes.get(position));
                    assignment.put("timetableId", timetableIds.get(position));

                    assignment.put("facultyId", facultyId);
                    assignment.put("facultyName", facultyName);
                    assignment.put("department", department);

                    assignment.put("topic", topic);
                    assignment.put(
                            "assignmentType",
                            spinnerAssignmentType.getSelectedItem().toString()
                    );
                    assignment.put(
                            "difficulty",
                            spinnerDifficulty.getSelectedItem().toString()
                    );

                    assignment.put("totalMarks", marks);
                    assignment.put("questionCount", questions);
                    assignment.put("instructions", instructions);
                    assignment.put("content", content);
                    assignment.put("dueDate", selectedDueDate.getTime());
                    assignment.put("status", status);
                    assignment.put("createdAt", FieldValue.serverTimestamp());
                    assignment.put("updatedAt", FieldValue.serverTimestamp());

                    db.collection("assignments")
                            .add(assignment)
                            .addOnSuccessListener(reference -> {

                                resetButtons();

                                showMessage(
                                        status.equals("published")
                                                ? "Assignment published successfully!"
                                                : "Assignment saved as draft!"
                                );

                                finish();
                            })
                            .addOnFailureListener(error -> {
                                resetButtons();
                                showMessage("Unable to save: " + error.getMessage());
                            });

                })
                .addOnFailureListener(error -> {
                    resetButtons();
                    showMessage("Unable to load faculty profile: "
                            + error.getMessage());
                });
    }

    private String getCourseName(int position) {

        String displayName = courseNames.get(position);
        String code = courseCodes.get(position);

        if (!code.isEmpty() && displayName.startsWith(code + " - ")) {
            return displayName.substring((code + " - ").length());
        }

        return displayName;
    }

    private boolean isToday(Calendar date) {

        Calendar today = Calendar.getInstance();

        return date.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                && date.get(Calendar.DAY_OF_YEAR)
                == today.get(Calendar.DAY_OF_YEAR);
    }

    private void resetButtons() {
        btnSaveDraft.setEnabled(true);
        btnPublish.setEnabled(true);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
