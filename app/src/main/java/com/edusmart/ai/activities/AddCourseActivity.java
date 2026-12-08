package com.edusmart.ai.activities;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AddCourseActivity extends AppCompatActivity {

    private EditText etCourseName, etCourseCode;
    private EditText etCourseDepartment, etCourseCreditHours;
    private EditText etCourseDescription;

    private Spinner spinnerAddCourseStatus;
    private Button btnSaveCourse;

    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_course);

        db = FirebaseFirestore.getInstance();

        etCourseName = findViewById(R.id.etCourseName);
        etCourseCode = findViewById(R.id.etCourseCode);
        etCourseDepartment = findViewById(R.id.etCourseDepartment);
        etCourseCreditHours = findViewById(R.id.etCourseCreditHours);
        etCourseDescription = findViewById(R.id.etCourseDescription);

        spinnerAddCourseStatus = findViewById(R.id.spinnerAddCourseStatus);
        btnSaveCourse = findViewById(R.id.btnSaveCourse);

        setupStatusSpinner();

        btnSaveCourse.setOnClickListener(v -> saveCourse());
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

        spinnerAddCourseStatus.setAdapter(adapter);
    }

    private void saveCourse() {

        String courseName = etCourseName.getText().toString().trim();
        String courseCode = etCourseCode.getText().toString()
                .trim().toUpperCase();

        String department = etCourseDepartment.getText()
                .toString().trim();

        String creditHoursText = etCourseCreditHours.getText()
                .toString().trim();

        String description = etCourseDescription.getText()
                .toString().trim();

        String status = spinnerAddCourseStatus.getSelectedItem()
                .toString();

        if (courseName.isEmpty()) {
            etCourseName.setError("Enter course name");
            etCourseName.requestFocus();
            return;
        }

        if (courseCode.isEmpty()) {
            etCourseCode.setError("Enter course code");
            etCourseCode.requestFocus();
            return;
        }

        if (department.isEmpty()) {
            etCourseDepartment.setError("Enter department");
            etCourseDepartment.requestFocus();
            return;
        }

        if (creditHoursText.isEmpty()) {
            etCourseCreditHours.setError("Enter credit hours");
            etCourseCreditHours.requestFocus();
            return;
        }

        int creditHours;

        try {
            creditHours = Integer.parseInt(creditHoursText);

            if (creditHours < 1 || creditHours > 6) {
                etCourseCreditHours.setError(
                        "Credit hours must be between 1 and 6"
                );
                etCourseCreditHours.requestFocus();
                return;
            }

        } catch (NumberFormatException e) {
            etCourseCreditHours.setError("Enter a valid number");
            etCourseCreditHours.requestFocus();
            return;
        }

        btnSaveCourse.setEnabled(false);
        btnSaveCourse.setText("Saving...");

        Map<String, Object> course = new HashMap<>();

        course.put("courseName", courseName);
        course.put("courseCode", courseCode);
        course.put("department", department);
        course.put("creditHours", creditHours);
        course.put("description", description);
        course.put("status", status);
        course.put("createdAt",
                com.google.firebase.firestore.FieldValue.serverTimestamp());

        db.collection("courses")
                .add(course)
                .addOnSuccessListener(documentReference -> {

                    Toast.makeText(
                            AddCourseActivity.this,
                            "Course added successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();
                })
                .addOnFailureListener(e -> {

                    btnSaveCourse.setEnabled(true);
                    btnSaveCourse.setText("Save Course");

                    Toast.makeText(
                            AddCourseActivity.this,
                            "Failed to add course: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}
