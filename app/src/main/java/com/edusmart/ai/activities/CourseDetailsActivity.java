package com.edusmart.ai.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.edusmart.ai.models.Course;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.edusmart.ai.activities.EditCourseActivity;

public class CourseDetailsActivity extends AppCompatActivity {

    private TextView tvCourseName, tvCourseCode;
    private TextView tvDepartment, tvCreditHours;
    private TextView tvCourseStatus, tvDescription;

    private MaterialButton btnEditCourse, btnDeleteCourse;

    private FirebaseFirestore db;

    private String courseId;
    private Course course;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_course_details);

        db = FirebaseFirestore.getInstance();

        initializeViews();

        courseId = getIntent().getStringExtra("courseId");

        if (courseId == null || courseId.trim().isEmpty()) {
            Toast.makeText(this, "Course ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadCourseDetails();

        btnEditCourse.setOnClickListener(v -> {

            Intent intent = new Intent(
                    CourseDetailsActivity.this,
                    EditCourseActivity.class
            );

            intent.putExtra("courseId", courseId);

            startActivity(intent);
        });

        btnDeleteCourse.setOnClickListener(v ->
                showDeleteConfirmation()
        );
    }

    private void initializeViews() {

        tvCourseName = findViewById(R.id.tvDetailCourseName);
        tvCourseCode = findViewById(R.id.tvDetailCourseCode);
        tvDepartment = findViewById(R.id.tvDetailDepartment);
        tvCreditHours = findViewById(R.id.tvDetailCreditHours);
        tvCourseStatus = findViewById(R.id.tvDetailCourseStatus);
        tvDescription = findViewById(R.id.tvDetailDescription);

        btnEditCourse = findViewById(R.id.btnEditCourse);
        btnDeleteCourse = findViewById(R.id.btnDeleteCourse);
    }

    private void loadCourseDetails() {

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

                    course = document.toObject(Course.class);

                    if (course == null) {
                        Toast.makeText(this,
                                "Unable to load course details",
                                Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    course.setId(document.getId());

                    displayCourseDetails();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Error: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    private void displayCourseDetails() {

        tvCourseName.setText(course.getCourseName());
        tvCourseCode.setText(course.getCourseCode());
        tvDepartment.setText(course.getDepartment());
        tvCreditHours.setText(course.getCreditHours() + " Credit Hours");

        tvDescription.setText(
                course.getDescription() == null ||
                        course.getDescription().trim().isEmpty()
                        ? "No description available."
                        : course.getDescription()
        );

        String status = course.getStatus() == null
                ? "Inactive"
                : course.getStatus();

        tvCourseStatus.setText(status);

        if (status.equalsIgnoreCase("active")) {
            tvCourseStatus.setBackgroundColor(0xFFDCFCE7);
            tvCourseStatus.setTextColor(0xFF15803D);
        } else {
            tvCourseStatus.setBackgroundColor(0xFFFEF3C7);
            tvCourseStatus.setTextColor(0xFFB45309);
        }
    }

    private void showDeleteConfirmation() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Course")
                .setMessage("Are you sure you want to permanently delete this course?")
                .setNegativeButton("Cancel", (dialog, which) ->
                        dialog.dismiss())
                .setPositiveButton("Delete", (dialog, which) ->
                        deleteCourse())
                .show();
    }

    private void deleteCourse() {

        btnDeleteCourse.setEnabled(false);

        db.collection("courses")
                .document(courseId)
                .delete()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                            "Course deleted successfully",
                            Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnDeleteCourse.setEnabled(true);

                    Toast.makeText(this,
                            "Delete failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
    @Override
    protected void onResume() {
        super.onResume();

        if (db != null && courseId != null) {
            loadCourseDetails();
        }
    }

}