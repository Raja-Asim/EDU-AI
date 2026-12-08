package com.edusmart.ai.activities;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class EditCourseActivity extends AppCompatActivity {

    private EditText etCourseName;
    private EditText etCourseCode;
    private EditText etDepartment;
    private EditText etCreditHours;
    private EditText etDescription;

    private Spinner spinnerStatus;

    private MaterialButton btnUpdateCourse;

    private FirebaseFirestore db;

    private String courseId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_course);

        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupStatusSpinner();

        courseId = getIntent().getStringExtra("courseId");

        if (courseId == null || courseId.trim().isEmpty()) {
            Toast.makeText(this,
                    "Course ID not found",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadCourseData();

        btnUpdateCourse.setOnClickListener(v -> updateCourse());
    }

    private void initializeViews() {

        etCourseName = findViewById(R.id.etEditCourseName);
        etCourseCode = findViewById(R.id.etEditCourseCode);
        etDepartment = findViewById(R.id.etEditCourseDepartment);
        etCreditHours = findViewById(R.id.etEditCourseCreditHours);
        etDescription = findViewById(R.id.etEditCourseDescription);

        spinnerStatus = findViewById(R.id.spinnerEditCourseStatus);

        btnUpdateCourse = findViewById(R.id.btnUpdateCourse);
    }

    private void setupStatusSpinner() {

        String[] statuses = {"Active", "Inactive"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                statuses
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerStatus.setAdapter(adapter);
    }

    private void loadCourseData() {

        db.collection("courses")
                .document(courseId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {
                        Toast.makeText(this,
                                "Course not found",
                                Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    etCourseName.setText(
                            document.getString("courseName"));

                    etCourseCode.setText(
                            document.getString("courseCode"));

                    etDepartment.setText(
                            document.getString("department"));

                    Long creditHours =
                            document.getLong("creditHours");

                    etCreditHours.setText(
                            creditHours == null
                                    ? ""
                                    : String.valueOf(creditHours));

                    etDescription.setText(
                            document.getString("description"));

                    String status = document.getString("status");

                    int selectedPosition =
                            "Inactive".equalsIgnoreCase(status) ? 1 : 0;

                    spinnerStatus.setSelection(selectedPosition);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Unable to load course: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    private void updateCourse() {

        String name = etCourseName.getText().toString().trim();
        String code = etCourseCode.getText().toString().trim();
        String department = etDepartment.getText().toString().trim();
        String creditText = etCreditHours.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        if (name.isEmpty() || code.isEmpty()
                || department.isEmpty() || creditText.isEmpty()) {

            Toast.makeText(this,
                    "Please complete all required fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int creditHours;

        try {
            creditHours = Integer.parseInt(creditText);
        } catch (NumberFormatException e) {
            Toast.makeText(this,
                    "Enter valid credit hours",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (creditHours < 1 || creditHours > 6) {
            Toast.makeText(this,
                    "Credit hours must be between 1 and 6",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String status = spinnerStatus.getSelectedItem().toString();

        Map<String, Object> updates = new HashMap<>();

        updates.put("courseName", name);
        updates.put("courseCode", code);
        updates.put("department", department);
        updates.put("creditHours", creditHours);
        updates.put("description", description);
        updates.put("status", status);
        updates.put("updatedAt", FieldValue.serverTimestamp());

        btnUpdateCourse.setEnabled(false);
        btnUpdateCourse.setText("Updating...");

        db.collection("courses")
                .document(courseId)
                .update(updates)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(this,
                            "Course updated successfully",
                            Toast.LENGTH_SHORT).show();

                    finish();
                })
                .addOnFailureListener(e -> {

                    btnUpdateCourse.setEnabled(true);
                    btnUpdateCourse.setText("Update Course");

                    Toast.makeText(this,
                            "Update failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}