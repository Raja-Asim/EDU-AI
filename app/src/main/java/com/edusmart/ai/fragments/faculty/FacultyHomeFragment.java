
package com.edusmart.ai.fragments.faculty;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.edusmart.ai.R;
import com.edusmart.ai.activities.AIAssignmentGeneratorActivity;
import com.edusmart.ai.activities.FacultySemesterResultsActivity;
import com.edusmart.ai.activities.ManualAssignmentActivity;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.HashSet;
import java.util.Set;

public class FacultyHomeFragment extends Fragment {

    private TextView tvCourseCount;
    private TextView tvStudentCount;
    private TextView tvAttendanceCount;
    private TextView tvPendingTasks;

    private MaterialCardView cardCreateAssignment;
    private MaterialCardView cardGenerateQuiz;
    private MaterialCardView btnSemesterResults;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private ListenerRegistration timetableListener;

    private String facultyUid;
    private String facultyDepartment;

    public FacultyHomeFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_faculty_home,
                container,
                false
        );

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initializeViews(view);
        setupInitialValues();
        setupClickListeners();
        loadDashboardData();

        return view;
    }

    private void initializeViews(View view) {

        tvCourseCount = view.findViewById(R.id.tvCourseCount);
        tvStudentCount = view.findViewById(R.id.tvStudentCount);
        tvAttendanceCount = view.findViewById(R.id.tvAttendanceCount);
        tvPendingTasks = view.findViewById(R.id.tvPendingTasks);

        cardCreateAssignment =
                view.findViewById(R.id.cardCreateAssignment);

        cardGenerateQuiz =
                view.findViewById(R.id.cardGenerateQuiz);

        btnSemesterResults =
                view.findViewById(R.id.btnSemesterResults);
    }

    private void setupInitialValues() {

        tvCourseCount.setText("...");
        tvStudentCount.setText("...");
        tvAttendanceCount.setText("...");
        tvPendingTasks.setText("--");
    }

    private void setupClickListeners() {

        cardCreateAssignment.setOnClickListener(v -> {

            startActivity(new Intent(
                    requireContext(),
                    ManualAssignmentActivity.class
            ));
        });

        cardGenerateQuiz.setOnClickListener(v -> {

            startActivity(new Intent(
                    requireContext(),
                    AIAssignmentGeneratorActivity.class
            ));
        });

        btnSemesterResults.setOnClickListener(v -> {

            startActivity(new Intent(
                    requireContext(),
                    FacultySemesterResultsActivity.class
            ));
        });
    }

    private void loadDashboardData() {

        if (auth.getCurrentUser() == null) {
            setupInitialValues();
            return;
        }

        facultyUid = auth.getCurrentUser().getUid();

        loadFacultyProfile();

        loadAttendanceCount(facultyUid);
    }

    // Load faculty department before querying enrollments.
    private void loadFacultyProfile() {

        db.collection("users")
                .document(facultyUid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    if (!document.exists()) {
                        tvStudentCount.setText("--");
                        tvCourseCount.setText("--");
                        return;
                    }

                    facultyDepartment =
                            document.getString("department");

                    if (facultyDepartment == null ||
                            facultyDepartment.trim().isEmpty()) {

                        tvStudentCount.setText("--");

                        Toast.makeText(
                                requireContext(),
                                "Faculty department is missing.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    facultyDepartment =
                            facultyDepartment.trim();

                    loadFacultyTimetable();
                })
                .addOnFailureListener(error -> {

                    if (isAdded() && getView() != null) {

                        tvStudentCount.setText("--");

                        Toast.makeText(
                                requireContext(),
                                "Unable to load faculty profile: "
                                        + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // Load assigned courses.
    private void loadFacultyTimetable() {

        timetableListener = db.collection("timetable")
                .whereEqualTo("facultyId", facultyUid)
                .addSnapshotListener((snapshot, error) -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    if (error != null) {

                        tvCourseCount.setText("--");
                        tvStudentCount.setText("--");

                        Toast.makeText(
                                requireContext(),
                                "Timetable error: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    updateDashboardStats(snapshot);
                });
    }

    private void updateDashboardStats(QuerySnapshot snapshot) {

        Set<String> assignedCourses = new HashSet<>();

        for (DocumentSnapshot document :
                snapshot.getDocuments()) {

            String courseId =
                    document.getString("courseId");

            if (courseId != null &&
                    !courseId.trim().isEmpty()) {

                assignedCourses.add(courseId.trim());
            }
        }

        tvCourseCount.setText(
                String.valueOf(assignedCourses.size())
        );

        loadStudentCount(assignedCourses);
    }

    // Count approved students from assigned courses only.
    private void loadStudentCount(Set<String> assignedCourses) {

        if (assignedCourses.isEmpty()) {
            tvStudentCount.setText("0");
            return;
        }

        if (facultyDepartment == null ||
                facultyDepartment.trim().isEmpty()) {

            tvStudentCount.setText("--");
            return;
        }

        Set<String> uniqueStudents = new HashSet<>();

        final int[] completedQueries = {0};
        final boolean[] hasError = {false};

        final int totalQueries = assignedCourses.size();

        for (String courseId : assignedCourses) {

            db.collection("enrollments")
                    .whereEqualTo("courseId", courseId)
                    .whereEqualTo("status", "approved")
                    .whereEqualTo("department", facultyDepartment)
                    .get()
                    .addOnSuccessListener(snapshot -> {

                        if (!isAdded() || getView() == null) {
                            return;
                        }

                        for (DocumentSnapshot document :
                                snapshot.getDocuments()) {

                            String studentId =
                                    document.getString("studentId");

                            if (studentId == null ||
                                    studentId.trim().isEmpty()) {

                                studentId =
                                        document.getString("registrationNumber");
                            }

                            if (studentId != null &&
                                    !studentId.trim().isEmpty()) {

                                uniqueStudents.add(studentId.trim());
                            }
                        }

                        completedQueries[0]++;

                        if (completedQueries[0] == totalQueries) {

                            if (hasError[0]) {
                                tvStudentCount.setText("--");
                            } else {
                                tvStudentCount.setText(
                                        String.valueOf(uniqueStudents.size())
                                );
                            }
                        }
                    })
                    .addOnFailureListener(error -> {

                        if (!isAdded() || getView() == null) {
                            return;
                        }

                        hasError[0] = true;
                        completedQueries[0]++;

                        if (completedQueries[0] == totalQueries) {

                            tvStudentCount.setText("--");

                            Toast.makeText(
                                    requireContext(),
                                    "Unable to count enrolled students: "
                                            + error.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });
        }
    }

    private void loadAttendanceCount(String facultyUid) {

        db.collection("attendance")
                .whereEqualTo("facultyId", facultyUid)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    tvAttendanceCount.setText(
                            String.valueOf(snapshot.size())
                    );
                })
                .addOnFailureListener(error -> {

                    if (isAdded() && getView() != null) {
                        tvAttendanceCount.setText("--");
                    }
                });
    }

    @Override
    public void onDestroyView() {

        if (timetableListener != null) {
            timetableListener.remove();
            timetableListener = null;
        }

        super.onDestroyView();

        tvCourseCount = null;
        tvStudentCount = null;
        tvAttendanceCount = null;
        tvPendingTasks = null;

        cardCreateAssignment = null;
        cardGenerateQuiz = null;
        btnSemesterResults = null;
    }
}
