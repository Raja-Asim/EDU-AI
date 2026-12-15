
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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import com.google.android.material.card.MaterialCardView;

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

    public FacultyHomeFragment() {}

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

            Intent intent = new Intent(
                    requireContext(),
                    ManualAssignmentActivity.class
            );

            startActivity(intent);
        });

        cardGenerateQuiz.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    AIAssignmentGeneratorActivity.class
            );

            startActivity(intent);
        });

        btnSemesterResults.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    FacultySemesterResultsActivity.class
            );

            startActivity(intent);
        });
    }

    private void loadDashboardData() {

        if (auth.getCurrentUser() == null) {
            setupInitialValues();
            return;
        }

        String facultyUid = auth.getCurrentUser().getUid();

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
                                "Dashboard error: " + error.getMessage(),
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    updateDashboardStats(snapshot);
                });

        loadAttendanceCount(facultyUid);
    }

    private void updateDashboardStats(QuerySnapshot snapshot) {

        Set<String> assignedCourses = new HashSet<>();

        for (DocumentSnapshot document : snapshot.getDocuments()) {

            String courseId = document.getString("courseId");

            if (courseId != null && !courseId.trim().isEmpty()) {
                assignedCourses.add(courseId);
            }
        }

        tvCourseCount.setText(
                String.valueOf(assignedCourses.size())
        );

        loadStudentCount(assignedCourses);
    }

    private void loadStudentCount(Set<String> assignedCourses) {

        if (assignedCourses.isEmpty()) {
            tvStudentCount.setText("0");
            return;
        }

        db.collection("enrollments")
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    Set<String> uniqueStudents = new HashSet<>();

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

                        String courseId =
                                document.getString("courseId");

                        String studentId =
                                document.getString("studentId");

                        String status =
                                document.getString("status");

                        if (courseId != null
                                && studentId != null
                                && assignedCourses.contains(courseId)
                                && "approved".equalsIgnoreCase(status)) {

                            uniqueStudents.add(studentId);
                        }
                    }

                    tvStudentCount.setText(
                            String.valueOf(uniqueStudents.size())
                    );
                })
                .addOnFailureListener(error -> {

                    if (isAdded() && getView() != null) {
                        tvStudentCount.setText("--");
                    }
                });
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
        super.onDestroyView();

        if (timetableListener != null) {
            timetableListener.remove();
            timetableListener = null;
        }

        tvCourseCount = null;
        tvStudentCount = null;
        tvAttendanceCount = null;
        tvPendingTasks = null;

        cardCreateAssignment = null;
        cardGenerateQuiz = null;
        btnSemesterResults = null;
    }
}
