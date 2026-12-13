package com.edusmart.ai.fragments.student;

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
import com.edusmart.ai.activities.StudentAIAssistantActivity;
import com.edusmart.ai.activities.StudentNotesQuizActivity;
import com.edusmart.ai.activities.StudentAIHistoryActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class StudentHomeFragment extends Fragment {

    // DASHBOARD TEXT VIEWS

    private TextView tvStudentWelcomeName;
    private TextView tvStudentDepartment;
    private TextView tvStudentCourseCount;
    private TextView tvStudentAttendance;
    private TextView tvStudentAssignmentCount;
    private TextView tvStudentPendingTasks;

    // DASHBOARD CARDS

    private View cardStudentCourses;
    private View cardStudentAssignments;
    private View cardStudentTimetable;

    private View cardStudentAIAssistant;
    private View cardStudentNotesQuiz;
    private View cardStudentAIHistory;

    // FIREBASE

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;

    private String studentId;

    public StudentHomeFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_student_home,
                container,
                false
        );

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initializeViews(view);
        setupNavigation();
        loadDashboardData();

        return view;
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews(View view) {

        tvStudentWelcomeName =
                view.findViewById(R.id.tvStudentWelcomeName);

        tvStudentDepartment =
                view.findViewById(R.id.tvStudentDepartment);

        tvStudentCourseCount =
                view.findViewById(R.id.tvStudentCourseCount);

        tvStudentAttendance =
                view.findViewById(R.id.tvStudentAttendance);

        tvStudentAssignmentCount =
                view.findViewById(R.id.tvStudentAssignmentCount);

        tvStudentPendingTasks =
                view.findViewById(R.id.tvStudentPendingTasks);

        cardStudentCourses =
                view.findViewById(R.id.cardStudentCourses);

        cardStudentAssignments =
                view.findViewById(R.id.cardStudentAssignments);

        cardStudentTimetable =
                view.findViewById(R.id.cardStudentTimetable);

        cardStudentAIAssistant =
                view.findViewById(R.id.cardStudentAIAssistant);

        cardStudentNotesQuiz =
                view.findViewById(R.id.cardStudentNotesQuiz);

        cardStudentAIHistory =
                view.findViewById(R.id.cardStudentAIHistory);
    }

    // ==========================================
    // NAVIGATION
    // ==========================================

    private void setupNavigation() {

        cardStudentCourses.setOnClickListener(v ->
                navigateToBottomItem(R.id.nav_student_courses));

        cardStudentAssignments.setOnClickListener(v ->
                navigateToBottomItem(R.id.nav_student_assignments));

        cardStudentTimetable.setOnClickListener(v ->
                navigateToBottomItem(R.id.nav_student_timetable));

        cardStudentAIAssistant.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    StudentAIAssistantActivity.class
            );

            startActivity(intent);
        });

        cardStudentNotesQuiz.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    StudentNotesQuizActivity.class
            );

            startActivity(intent);
        });

        cardStudentAIHistory.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    StudentAIHistoryActivity.class
            );

            startActivity(intent);
        });
    }

    private void navigateToBottomItem(int menuItemId) {

        BottomNavigationView bottomNavigation =
                requireActivity().findViewById(
                        R.id.studentBottomNavigation
                );

        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(menuItemId);
        }
    }

    // ==========================================
    // LOAD DASHBOARD DATA
    // ==========================================

    private void loadDashboardData() {

        if (auth.getCurrentUser() == null) {
            showMessage("Please log in again.");
            return;
        }

        studentId = auth.getCurrentUser().getUid();

        loadStudentProfile();
        loadStudentEnrollments();
        loadStudentAttendance();
    }

    // ==========================================
    // STUDENT PROFILE
    // ==========================================

    private void loadStudentProfile() {

        firestore.collection("users")
                .document(studentId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded()) return;

                    if (document.exists()) {

                        String fullName =
                                document.getString("fullName");

                        String department =
                                document.getString("department");

                        if (fullName != null
                                && !fullName.trim().isEmpty()) {

                            tvStudentWelcomeName.setText(fullName);

                        } else {
                            tvStudentWelcomeName.setText("Student");
                        }

                        if (department != null
                                && !department.trim().isEmpty()) {

                            tvStudentDepartment.setText(
                                    department + " Department"
                            );

                        } else {
                            tvStudentDepartment.setText(
                                    "University Student"
                            );
                        }
                    }
                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) return;

                    tvStudentWelcomeName.setText("Student");
                    tvStudentDepartment.setText(
                            "Unable to load department"
                    );
                });
    }

    // ==========================================
    // ENROLLMENTS
    // ==========================================

    private void loadStudentEnrollments() {

        firestore.collection("enrollments")
                .whereEqualTo("studentId", studentId)
                .whereEqualTo("status", "approved")
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (!isAdded()) return;

                    Set<String> courseIds = new HashSet<>();

                    for (DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        String courseId =
                                document.getString("courseId");

                        if (courseId != null
                                && !courseId.trim().isEmpty()) {

                            courseIds.add(courseId);
                        }
                    }

                    tvStudentCourseCount.setText(
                            String.valueOf(courseIds.size())
                    );

                    loadPublishedAssignments(courseIds);
                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) return;

                    tvStudentCourseCount.setText("--");

                    tvStudentAssignmentCount.setText("--");
                    tvStudentPendingTasks.setText("--");

                    showMessage(
                            "Unable to load enrolled courses: "
                                    + e.getMessage()
                    );
                });
    }

    // ==========================================
    // PUBLISHED ASSIGNMENTS
    // ==========================================

    private void loadPublishedAssignments(Set<String> courseIds) {

        if (courseIds.isEmpty()) {

            if (isAdded()) {
                tvStudentAssignmentCount.setText("0");
                tvStudentPendingTasks.setText("0");
            }

            return;
        }

        firestore.collection("assignments")
                .whereEqualTo("status", "published")
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (!isAdded()) return;

                    Set<String> relevantAssignmentIds =
                            new HashSet<>();

                    for (DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        String courseId =
                                document.getString("courseId");

                        if (courseId != null
                                && courseIds.contains(courseId)) {

                            relevantAssignmentIds.add(
                                    document.getId()
                            );
                        }
                    }

                    tvStudentAssignmentCount.setText(
                            String.valueOf(
                                    relevantAssignmentIds.size()
                            )
                    );

                    checkPendingSubmissions(
                            relevantAssignmentIds
                    );
                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) return;

                    tvStudentAssignmentCount.setText("--");
                    tvStudentPendingTasks.setText("--");

                    showMessage(
                            "Unable to load assignments: "
                                    + e.getMessage()
                    );
                });
    }

    // ==========================================
    // PENDING SUBMISSIONS
    // ==========================================

    private void checkPendingSubmissions(
            Set<String> assignmentIds) {

        if (assignmentIds.isEmpty()) {

            if (isAdded()) {
                tvStudentPendingTasks.setText("0");
            }

            return;
        }

        AtomicInteger completedChecks =
                new AtomicInteger(0);

        AtomicInteger pendingCount =
                new AtomicInteger(0);

        int totalAssignments = assignmentIds.size();

        for (String assignmentId : assignmentIds) {

            String submissionId =
                    studentId + "_" + assignmentId;

            firestore.collection("submissions")
                    .document(submissionId)
                    .get()
                    .addOnSuccessListener(submission -> {

                        if (!submission.exists()) {
                            pendingCount.incrementAndGet();
                        }

                        updatePendingCheckProgress(
                                completedChecks,
                                pendingCount,
                                totalAssignments
                        );
                    })
                    .addOnFailureListener(e -> {

                        // Do not count failed reads as pending.
                        updatePendingCheckProgress(
                                completedChecks,
                                pendingCount,
                                totalAssignments
                        );
                    });
        }
    }

    private void updatePendingCheckProgress(
            AtomicInteger completedChecks,
            AtomicInteger pendingCount,
            int totalAssignments) {

        int completed =
                completedChecks.incrementAndGet();

        if (completed == totalAssignments && isAdded()) {

            tvStudentPendingTasks.setText(
                    String.valueOf(pendingCount.get())
            );
        }
    }

    // ==========================================
    // ATTENDANCE
    // ==========================================

    private void loadStudentAttendance() {

        firestore.collection("attendance")
                .whereEqualTo("studentId", studentId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (!isAdded()) return;

                    int present = 0;
                    int absent = 0;
                    int late = 0;

                    for (DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        String status =
                                document.getString("status");

                        if (status == null) continue;

                        switch (status.trim().toLowerCase(
                                Locale.ROOT)) {

                            case "present":
                                present++;
                                break;

                            case "absent":
                                absent++;
                                break;

                            case "late":
                                late++;
                                break;
                        }
                    }

                    int total = present + absent + late;

                    int percentage = 0;

                    if (total > 0) {

                        percentage = Math.round(
                                (present * 100.0f) / total
                        );
                    }

                    tvStudentAttendance.setText(
                            percentage + "%"
                    );
                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) return;

                    tvStudentAttendance.setText("--");

                    showMessage(
                            "Unable to load attendance: "
                                    + e.getMessage()
                    );
                });
    }

    // ==========================================
    // MESSAGE
    // ==========================================

    private void showMessage(String message) {

        if (isAdded()) {

            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    @Override
    public void onDestroyView() {

        tvStudentWelcomeName = null;
        tvStudentDepartment = null;
        tvStudentCourseCount = null;
        tvStudentAttendance = null;
        tvStudentAssignmentCount = null;
        tvStudentPendingTasks = null;

        cardStudentCourses = null;
        cardStudentAssignments = null;
        cardStudentTimetable = null;

        cardStudentAIAssistant = null;
        cardStudentNotesQuiz = null;
        cardStudentAIHistory = null;

        super.onDestroyView();
    }
}
