package com.edusmart.ai.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import com.edusmart.ai.activities.CourseDetailsActivity;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.CourseManagementAdapter;
import com.edusmart.ai.models.Course;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.google.firebase.firestore.QuerySnapshot;

public class CourseManagementActivity extends AppCompatActivity
        implements CourseManagementAdapter.OnCourseClickListener {

    private FirebaseFirestore db;

    private MaterialButton btnAddCourse;
    private EditText etSearchCourse;
    private Spinner spinnerCourseStatus;

    private TextView tvTotalCourses;
    private TextView tvActiveCourses;
    private TextView tvInactiveCourses;
    private TextView tvEmptyCourses;

    private RecyclerView rvCourses;

    private CourseManagementAdapter adapter;

    private final List<Course> courseList = new ArrayList<>();
    private final List<Course> filteredCourseList = new ArrayList<>();

    private ListenerRegistration courseListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_course_management);

        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupRecyclerView();
        setupListeners();
        loadCourses();
    }

    private void initializeViews() {

        btnAddCourse = findViewById(R.id.btnAddCourse);
        etSearchCourse = findViewById(R.id.etSearchCourse);
        spinnerCourseStatus = findViewById(R.id.spinnerCourseStatus);

        tvTotalCourses = findViewById(R.id.tvTotalCourses);
        tvActiveCourses = findViewById(R.id.tvActiveCourses);
        tvInactiveCourses = findViewById(R.id.tvInactiveCourses);
        tvEmptyCourses = findViewById(R.id.tvEmptyCourses);

        rvCourses = findViewById(R.id.rvCourses);
        String[] courseStatuses = {
                "All Courses",
                "Active",
                "Inactive"
        };

        android.widget.ArrayAdapter<String> statusAdapter =
                new android.widget.ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        courseStatuses
                );

        statusAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerCourseStatus.setAdapter(statusAdapter);
    }

    private void setupRecyclerView() {

        rvCourses.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new CourseManagementAdapter(
                filteredCourseList,
                this
        );

        rvCourses.setAdapter(adapter);
    }

    private void setupListeners() {

        btnAddCourse.setOnClickListener(v -> {

            Intent intent = new Intent(
                    CourseManagementActivity.this,
                    AddCourseActivity.class
            );

            startActivity(intent);
        });

        etSearchCourse.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                applyCourseFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        spinnerCourseStatus.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        applyCourseFilters();
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {
                    }
                }
        );
    }

    private void loadCourses() {

        courseListener = db.collection("courses")
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        Toast.makeText(
                                this,
                                "Unable to load courses: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    courseList.clear();

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        Course course = document.toObject(Course.class);

                        if (course != null) {
                            course.setId(document.getId());
                            courseList.add(course);
                        }
                    }

                    updateStatistics();
                    applyCourseFilters();
                });
    }

    private void updateStatistics() {

        int active = 0;
        int inactive = 0;

        for (Course course : courseList) {

            String status = course.getStatus() == null
                    ? ""
                    : course.getStatus();

            if (status.equalsIgnoreCase("Active")) {
                active++;
            } else if (status.equalsIgnoreCase("Inactive")) {
                inactive++;
            }
        }

        tvTotalCourses.setText(String.valueOf(courseList.size()));
        tvActiveCourses.setText(String.valueOf(active));
        tvInactiveCourses.setText(String.valueOf(inactive));
    }


    private void applyCourseFilters() {

        String searchQuery = etSearchCourse.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        String selectedStatus = "All Courses";

        if (spinnerCourseStatus.getSelectedItem() != null) {
            selectedStatus = spinnerCourseStatus.getSelectedItem()
                    .toString()
                    .trim();
        }

        filteredCourseList.clear();

        for (Course course : courseList) {

            String name = course.getCourseName() == null
                    ? ""
                    : course.getCourseName().toLowerCase(Locale.ROOT);

            String code = course.getCourseCode() == null
                    ? ""
                    : course.getCourseCode().toLowerCase(Locale.ROOT);

            String department = course.getDepartment() == null
                    ? ""
                    : course.getDepartment().toLowerCase(Locale.ROOT);

            String status = course.getStatus() == null
                    ? ""
                    : course.getStatus().trim();

            boolean matchesSearch =
                    name.contains(searchQuery)
                            || code.contains(searchQuery)
                            || department.contains(searchQuery);

            boolean matchesStatus =
                    selectedStatus.equalsIgnoreCase("All")
                            || selectedStatus.equalsIgnoreCase("All Courses")
                            || status.equalsIgnoreCase(selectedStatus);

            if (matchesSearch && matchesStatus) {
                filteredCourseList.add(course);
            }
        }

        adapter.notifyDataSetChanged();

        if (filteredCourseList.isEmpty()) {

            tvEmptyCourses.setVisibility(View.VISIBLE);
            rvCourses.setVisibility(View.GONE);

            tvEmptyCourses.setText(
                    courseList.isEmpty()
                            ? "No courses added yet."
                            : "No matching courses found."
            );

        } else {

            tvEmptyCourses.setVisibility(View.GONE);
            rvCourses.setVisibility(View.VISIBLE);
        }
    }


    @Override
    public void onCourseClick(Course course) {

        if (course == null || course.getId() == null) {
            Toast.makeText(this,
                    "Course information is unavailable",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(
                CourseManagementActivity.this,
                CourseDetailsActivity.class
        );

        intent.putExtra("courseId", course.getId());

        startActivity(intent);
    }

    @Override
    protected void onDestroy() {

        if (courseListener != null) {
            courseListener.remove();
        }

        super.onDestroy();
    }
}
