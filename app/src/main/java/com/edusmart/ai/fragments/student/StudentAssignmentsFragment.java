
package com.edusmart.ai.fragments.student;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.StudentAssignmentAdapter;
import com.edusmart.ai.models.Assignment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class StudentAssignmentsFragment extends Fragment {

    private TextView tvTotalAssignments;
    private TextView tvPendingAssignments;
    private TextView tvAssignmentResults;

    private EditText etAssignmentSearch;

    private RecyclerView rvAssignments;
    private View emptyState;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private String studentUid;
    private String registrationNumber;

    private final List<Assignment> allAssignments =
            new ArrayList<>();

    private StudentAssignmentAdapter adapter;

    public StudentAssignmentsFragment() {
        // Required empty public constructor
    }
    private String studentDepartment;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_student_assignments,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        tvTotalAssignments =
                view.findViewById(R.id.tvStudentTotalAssignments);

        tvPendingAssignments =
                view.findViewById(R.id.tvStudentPendingAssignments);

        tvAssignmentResults =
                view.findViewById(R.id.tvStudentAssignmentResults);

        etAssignmentSearch =
                view.findViewById(R.id.etStudentAssignmentSearch);

        rvAssignments =
                view.findViewById(R.id.rvStudentAssignments);

        emptyState =
                view.findViewById(R.id.cardStudentAssignmentsEmpty);

        rvAssignments.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvAssignments.setNestedScrollingEnabled(false);
        rvAssignments.setHasFixedSize(false);
        rvAssignments.setClipToPadding(false);
        rvAssignments.setOverScrollMode(View.OVER_SCROLL_NEVER);

        adapter = new StudentAssignmentAdapter(
                new ArrayList<>(),
                this::showAssignmentDetails
        );

        rvAssignments.setAdapter(adapter);

        setupSearch();
        updateAssignmentUI();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (isAdded()) {
            loadStudentAssignments();
        }
    }

    // ==========================================
    // LOAD STUDENT PROFILE AND ENROLLMENTS
    // ==========================================

    private void loadStudentAssignments() {

        if (auth.getCurrentUser() == null) {
            showMessage("Please log in again.");
            return;
        }

        studentUid = auth.getCurrentUser().getUid();

        allAssignments.clear();
        updateAssignmentUI();

        db.collection("users")
                .document(studentUid)
                .get()
                .addOnSuccessListener(userDocument -> {

                    if (!isAdded()) return;

                    if (!userDocument.exists()) {
                        showMessage("Student profile not found.");
                        updateAssignmentUI();
                        return;
                    }

                    registrationNumber =
                            userDocument.getString("registrationNumber");

                    if (registrationNumber == null ||
                            registrationNumber.trim().isEmpty()) {

                        showMessage(
                                "Registration number is missing from your profile."
                        );

                        updateAssignmentUI();
                        return;
                    }

                    registrationNumber = registrationNumber.trim();
                    studentDepartment = userDocument.getString("department");

                    if (studentDepartment == null ||
                            studentDepartment.trim().isEmpty()) {

                        showMessage("Student department is missing from your profile.");
                        updateAssignmentUI();
                        return;
                    }

                    studentDepartment = studentDepartment.trim();

                    loadApprovedEnrollments();

                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) return;

                    showMessage(
                            "Unable to load student profile: "
                                    + e.getMessage()
                    );

                    updateAssignmentUI();
                });
    }

    // ==========================================
    // LOAD APPROVED ENROLLMENTS
    // ==========================================

    private void loadApprovedEnrollments() {

        db.collection("enrollments")
                .whereEqualTo("studentId", registrationNumber)
                .whereEqualTo("status", "approved")
                .get()
                .addOnSuccessListener(enrollmentSnapshot -> {

                    if (!isAdded()) return;

                    Set<String> courseIds = new HashSet<>();

                    for (DocumentSnapshot document :
                            enrollmentSnapshot.getDocuments()) {

                        String courseId =
                                document.getString("courseId");

                        if (courseId != null &&
                                !courseId.trim().isEmpty()) {

                            courseIds.add(courseId.trim());
                        }
                    }

                    if (courseIds.isEmpty()) {
                        allAssignments.clear();
                        updateAssignmentUI();
                        return;
                    }

                    loadAssignmentsForCourses(courseIds);

                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) return;

                    showMessage(
                            "Unable to load enrollments: "
                                    + e.getMessage()
                    );

                    updateAssignmentUI();
                });
    }

    // ==========================================
    // LOAD ASSIGNMENTS FOR APPROVED COURSES
    // ==========================================

    private void loadAssignmentsForCourses(Set<String> courseIds) {

        AtomicInteger remainingQueries =
                new AtomicInteger(courseIds.size());

        Set<String> loadedAssignmentIds = new HashSet<>();

        for (String courseId : courseIds) {

            db.collection("assignments")
                    .whereEqualTo("courseId", courseId)
                    .whereEqualTo("status", "published")
                    .whereEqualTo("department", studentDepartment)
                    .get()
                    .addOnSuccessListener(snapshot -> {

                        if (!isAdded()) return;

                        for (DocumentSnapshot document :
                                snapshot.getDocuments()) {

                            if (loadedAssignmentIds.add(document.getId())) {

                                Assignment assignment =
                                        Assignment.fromDocument(document);

                                allAssignments.add(assignment);
                            }
                        }

                    })
                    .addOnFailureListener(e -> {

                        if (isAdded()) {
                            showMessage(
                                    "Unable to load course assignments: "
                                            + e.getMessage()
                            );
                        }

                    })
                    .addOnCompleteListener(task -> {

                        if (!isAdded()) return;

                        if (remainingQueries.decrementAndGet() == 0) {
                            updateAssignmentUI();
                        }

                    });
        }
    }

    // ==========================================
    // SEARCH
    // ==========================================

    private void setupSearch() {

        etAssignmentSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {

                filterAssignments(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void filterAssignments(String query) {

        String searchText = query
                .toLowerCase(Locale.ROOT)
                .trim();

        List<Assignment> filteredList = new ArrayList<>();

        for (Assignment assignment : allAssignments) {

            String title = assignment.getTitle() == null
                    ? ""
                    : assignment.getTitle().toLowerCase(Locale.ROOT);

            String courseName = assignment.getCourseName() == null
                    ? ""
                    : assignment.getCourseName().toLowerCase(Locale.ROOT);

            String courseCode = assignment.getCourseCode() == null
                    ? ""
                    : assignment.getCourseCode().toLowerCase(Locale.ROOT);

            if (title.contains(searchText)
                    || courseName.contains(searchText)
                    || courseCode.contains(searchText)) {

                filteredList.add(assignment);
            }
        }

        adapter = new StudentAssignmentAdapter(
                filteredList,
                this::showAssignmentDetails
        );

        rvAssignments.setAdapter(adapter);

        tvAssignmentResults.setText(
                filteredList.size() + " assignments found"
        );

        rvAssignments.setVisibility(
                filteredList.isEmpty() ? View.GONE : View.VISIBLE
        );

        emptyState.setVisibility(
                filteredList.isEmpty() ? View.VISIBLE : View.GONE
        );
    }

    // ==========================================
    // UPDATE UI
    // ==========================================

    private void updateAssignmentUI() {

        int total = allAssignments.size();

        if (tvTotalAssignments != null) {
            tvTotalAssignments.setText(String.valueOf(total));
        }

        // Published assignments are currently counted as pending.
        if (tvPendingAssignments != null) {
            tvPendingAssignments.setText(String.valueOf(total));
        }

        filterAssignments(
                etAssignmentSearch == null
                        ? ""
                        : etAssignmentSearch.getText().toString()
        );
    }

    // ==========================================
    // OPEN ASSIGNMENT DETAILS
    // ==========================================

    private void showAssignmentDetails(Assignment assignment) {

        if (!isAdded() || assignment == null) return;

        android.content.Intent intent =
                new android.content.Intent(
                        requireContext(),
                        com.edusmart.ai.activities.StudentAssignmentSubmissionActivity.class
                );

        intent.putExtra(
                "assignmentId",
                assignment.getDocumentId()
        );

        startActivity(intent);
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
}
