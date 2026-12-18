package com.edusmart.ai.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.AttendanceStudentAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TakeAttendanceActivity extends AppCompatActivity {

    private MaterialAutoCompleteTextView actvSelectCourse;

    private TextView tvSelectedCourseCode;
    private TextView tvAttendanceDate;
    private TextView tvStudentTotal;
    private TextView tvMarkedCount;

    private ProgressBar progressAttendance;
    private MaterialCardView cardNoStudents;
    private RecyclerView rvAttendanceStudents;
    private MaterialButton btnSaveAttendance;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private AttendanceStudentAdapter adapter;

    private final List<CourseInfo> courses = new ArrayList<>();
    private final List<DocumentSnapshot> students = new ArrayList<>();

    private CourseInfo selectedCourse;

    private String facultyUid;
    private String facultyDepartment;
    private String sessionDate;

    private boolean isLoadingStudents = false;
    private boolean isSaving = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_take_attendance);

        initializeViews();

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        facultyUid = auth.getCurrentUser().getUid();

        sessionDate = new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.getDefault()
        ).format(new Date());

        String displayDate = new SimpleDateFormat(
                "EEEE, dd MMMM yyyy",
                Locale.getDefault()
        ).format(new Date());

        tvAttendanceDate.setText(displayDate);

        setupRecyclerView();
        setupCourseSelection();

        loadFacultyProfile();
    }

    private void initializeViews() {

        actvSelectCourse = findViewById(R.id.actvSelectCourse);

        tvSelectedCourseCode =
                findViewById(R.id.tvSelectedCourseCode);

        tvAttendanceDate =
                findViewById(R.id.tvAttendanceDate);

        tvStudentTotal =
                findViewById(R.id.tvStudentTotal);

        tvMarkedCount =
                findViewById(R.id.tvMarkedCount);

        progressAttendance =
                findViewById(R.id.progressAttendance);

        cardNoStudents =
                findViewById(R.id.cardNoStudents);

        rvAttendanceStudents =
                findViewById(R.id.rvAttendanceStudents);

        btnSaveAttendance =
                findViewById(R.id.btnSaveAttendance);

        btnSaveAttendance.setOnClickListener(v -> saveAttendance());
    }

    private void setupRecyclerView() {

        adapter = new AttendanceStudentAdapter(
                (studentId, status) -> updateMarkedCount()
        );

        rvAttendanceStudents.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rvAttendanceStudents.setAdapter(adapter);
        rvAttendanceStudents.setNestedScrollingEnabled(false);
    }

    private void setupCourseSelection() {

        actvSelectCourse.setOnItemClickListener(
                (parent, view, position, id) -> {

                    if (position < 0 || position >= courses.size()) {
                        return;
                    }

                    selectedCourse = courses.get(position);

                    tvSelectedCourseCode.setText(
                            selectedCourse.courseCode
                    );

                    loadApprovedStudents();
                }
        );
    }


    private void loadFacultyProfile() {

        showLoading(true);

        db.collection("users")
                .document(facultyUid)
                .get()
                .addOnSuccessListener(document -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (!document.exists()) {

                        showLoading(false);

                        Toast.makeText(
                                this,
                                "Faculty profile not found.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    facultyDepartment =
                            document.getString("department");

                    if (facultyDepartment == null ||
                            facultyDepartment.trim().isEmpty()) {

                        showLoading(false);

                        Toast.makeText(
                                this,
                                "Department is missing in your faculty profile.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    facultyDepartment = facultyDepartment.trim();

                    // Department is now loaded. Fetch assigned courses.
                    loadFacultyCourses();

                })
                .addOnFailureListener(error -> {

                    showLoading(false);

                    Toast.makeText(
                            this,
                            "Unable to load faculty profile: "
                                    + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }


    // ==========================================
    // LOAD FACULTY ASSIGNED COURSES
    // ==========================================

    private void loadFacultyCourses() {

        showLoading(true);

        db.collection("timetable")
                .whereEqualTo("facultyId", facultyUid)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    courses.clear();

                    Map<String, CourseInfo> uniqueCourses =
                            new LinkedHashMap<>();

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

                        String courseId =
                                document.getString("courseId");

                        if (courseId == null ||
                                courseId.trim().isEmpty()) {
                            continue;
                        }

                        String courseName =
                                document.getString("courseName");

                        String courseCode =
                                document.getString("courseCode");

                        String department =
                                document.getString("department");

                        if (courseName == null) {
                            courseName = "Unnamed Course";
                        }

                        if (courseCode == null) {
                            courseCode = "";
                        }

                        if (!uniqueCourses.containsKey(courseId)) {

                            uniqueCourses.put(
                                    courseId,
                                    new CourseInfo(
                                            document.getId(),
                                            courseId,
                                            courseName,
                                            courseCode,
                                            department
                                    )
                            );
                        }
                    }

                    courses.addAll(uniqueCourses.values());

                    List<String> courseNames = new ArrayList<>();

                    for (CourseInfo course : courses) {

                        courseNames.add(
                                course.courseName
                                        + " (" + course.courseCode + ")"
                        );
                    }

                    ArrayAdapter<String> courseAdapter =
                            new ArrayAdapter<>(
                                    this,
                                    android.R.layout.simple_dropdown_item_1line,
                                    courseNames
                            );

                    actvSelectCourse.setAdapter(courseAdapter);

                    showLoading(false);

                    if (courses.isEmpty()) {

                        tvSelectedCourseCode.setText(
                                "No assigned courses found."
                        );

                        showEmptyState();
                    }

                })
                .addOnFailureListener(error -> {

                    showLoading(false);

                    Toast.makeText(
                            this,
                            "Unable to load courses: "
                                    + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // ==========================================
    // LOAD APPROVED ENROLLMENTS
    // ==========================================



    private void loadApprovedStudents() {

        if (selectedCourse == null || isLoadingStudents) {
            return;
        }

        if (facultyDepartment == null ||
                facultyDepartment.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Faculty department is missing. Please reload your profile.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        isLoadingStudents = true;
        showLoading(true);

        students.clear();
        adapter.setStudents(new ArrayList<>());

        tvStudentTotal.setText("Loading students...");
        tvMarkedCount.setText("0 marked");

        btnSaveAttendance.setVisibility(View.GONE);

        db.collection("enrollments")
                .whereEqualTo("courseId", selectedCourse.courseId)
                .whereEqualTo("status", "approved")
                .whereEqualTo("department", facultyDepartment.trim())
                .get()
                .addOnSuccessListener(snapshot -> {

                    isLoadingStudents = false;

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    adapter.setStudents(snapshot.getDocuments());

                    students.clear();
                    students.addAll(adapter.getUniqueStudents());

                    tvStudentTotal.setText(
                            students.size() +
                                    (students.size() == 1
                                            ? " approved student"
                                            : " approved students")
                    );

                    showLoading(false);

                    if (students.isEmpty()) {
                        showEmptyState();
                    } else {
                        cardNoStudents.setVisibility(View.GONE);
                        rvAttendanceStudents.setVisibility(View.VISIBLE);
                        btnSaveAttendance.setVisibility(View.VISIBLE);
                        updateMarkedCount();
                    }

                })
                .addOnFailureListener(error -> {

                    isLoadingStudents = false;
                    showLoading(false);
                    showEmptyState();

                    Toast.makeText(
                            this,
                            "Unable to load students: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }



    // ==========================================
    // ATTENDANCE COUNTER
    // ==========================================


    private void updateMarkedCount() {

        int marked = adapter.getMarkedCount();
        int total = students.size();

        tvMarkedCount.setText(
                marked + " / " + total + " marked"
        );

        // Allow saving even if some students are unchecked.
        btnSaveAttendance.setEnabled(
                total > 0 && !isSaving
        );

        btnSaveAttendance.setAlpha(
                total > 0 && !isSaving ? 1f : 0.55f
        );
    }


    // ==========================================
    // SAVE ATTENDANCE
    // ==========================================


    private void saveAttendance() {

        if (isSaving || selectedCourse == null || students.isEmpty()) {
            return;
        }

        Map<String, String> statuses =
                adapter.getAttendanceStatuses();

        isSaving = true;

        btnSaveAttendance.setEnabled(false);
        btnSaveAttendance.setText("Saving Attendance...");

        WriteBatch batch = db.batch();

        for (DocumentSnapshot student : students) {

            String studentId = student.getString("studentId");

            if (studentId == null || studentId.trim().isEmpty()) {
                studentId = student.getString("registrationNumber");
            }

            if (studentId == null || studentId.trim().isEmpty()) {
                continue;
            }

            studentId = studentId.trim();

            String studentName = student.getString("studentName");

            if (studentName == null || studentName.trim().isEmpty()) {
                studentName = "Unnamed Student";
            }

            // Unchecked students are automatically marked Absent.
            String status = statuses.get(studentId);

            if (status == null) {
                status = "Absent";
            }

            String enrollmentId = adapter.getEnrollmentId(studentId);

            if (enrollmentId == null || enrollmentId.trim().isEmpty()) {

                isSaving = false;

                btnSaveAttendance.setText("Save Attendance");
                updateMarkedCount();

                Toast.makeText(
                        this,
                        "Enrollment record missing for student: " + studentId,
                        Toast.LENGTH_LONG
                ).show();

                return;
            }

            String documentId =
                    selectedCourse.courseId
                            + "_" + studentId
                            + "_" + sessionDate;

            Map<String, Object> attendanceData = new HashMap<>();

            attendanceData.put("timetableId", selectedCourse.timetableId);
            attendanceData.put("enrollmentId", enrollmentId);

            attendanceData.put("studentId", studentId);
            attendanceData.put("studentName", studentName);

            attendanceData.put("courseId", selectedCourse.courseId);
            attendanceData.put("courseName", selectedCourse.courseName);
            attendanceData.put("courseCode", selectedCourse.courseCode);

            attendanceData.put("department", facultyDepartment);
            attendanceData.put("facultyId", facultyUid);

            attendanceData.put("status", status);
            attendanceData.put("sessionDate", sessionDate);

            attendanceData.put("markedAt", FieldValue.serverTimestamp());
            attendanceData.put("updatedAt", FieldValue.serverTimestamp());

            batch.set(
                    db.collection("attendance").document(documentId),
                    attendanceData
            );
        }

        batch.commit()
                .addOnSuccessListener(unused -> {

                    isSaving = false;

                    btnSaveAttendance.setText("Attendance Saved");
                    btnSaveAttendance.setEnabled(false);
                    btnSaveAttendance.setAlpha(1f);

                    Toast.makeText(
                            this,
                            "Attendance saved successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                })
                .addOnFailureListener(error -> {

                    isSaving = false;

                    btnSaveAttendance.setText("Save Attendance");

                    updateMarkedCount();

                    Toast.makeText(
                            this,
                            "Failed to save attendance: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // ==========================================
    // UI HELPERS
    // ==========================================

    private void showLoading(boolean loading) {

        progressAttendance.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        if (loading) {
            cardNoStudents.setVisibility(View.GONE);
            rvAttendanceStudents.setVisibility(View.GONE);
        }
    }

    private void showEmptyState() {

        cardNoStudents.setVisibility(View.VISIBLE);
        rvAttendanceStudents.setVisibility(View.GONE);
        btnSaveAttendance.setVisibility(View.GONE);

        tvStudentTotal.setText("0 approved students");
        tvMarkedCount.setText("0 marked");
    }

    // ==========================================
    // COURSE MODEL
    // ==========================================

    private static class CourseInfo {

        String timetableId;
        String courseId;
        String courseName;
        String courseCode;
        String department;

        CourseInfo(
                String timetableId,
                String courseId,
                String courseName,
                String courseCode,
                String department) {

            this.timetableId = timetableId;
            this.courseId = courseId;
            this.courseName = courseName;
            this.courseCode = courseCode;
            this.department = department;
        }
    }
}
