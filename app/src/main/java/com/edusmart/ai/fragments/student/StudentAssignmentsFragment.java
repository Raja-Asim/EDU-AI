package com.edusmart.ai.fragments.student;

import android.app.AlertDialog;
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
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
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

    private final List<Assignment> allAssignments = new ArrayList<>();

    private StudentAssignmentAdapter adapter;

    public StudentAssignmentsFragment() {
        // Required empty public constructor
    }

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
        loadStudentAssignments();
    }

    private void loadStudentAssignments() {

        if (auth.getCurrentUser() == null) {
            showMessage("Please log in again.");
            return;
        }

        String studentId = auth.getCurrentUser().getUid();

        allAssignments.clear();
        updateAssignmentUI();

        // Step 1: Get approved course enrollments.
        db.collection("enrollments")
                .whereEqualTo("studentId", studentId)
                .whereEqualTo("status", "approved")
                .get()
                .addOnSuccessListener(enrollmentSnapshot -> {

                    Set<String> courseIds = new HashSet<>();

                    for (com.google.firebase.firestore.DocumentSnapshot document
                            : enrollmentSnapshot.getDocuments()) {

                        String courseId = document.getString("courseId");

                        if (courseId != null && !courseId.trim().isEmpty()) {
                            courseIds.add(courseId);
                        }
                    }

                    if (courseIds.isEmpty()) {
                        updateAssignmentUI();
                        return;
                    }

                    loadAssignmentsForCourses(courseIds);

                })
                .addOnFailureListener(e -> {

                    showMessage(
                            "Unable to load enrollments: " + e.getMessage()
                    );

                    updateAssignmentUI();
                });
    }

    private void loadAssignmentsForCourses(Set<String> courseIds) {

        AtomicInteger remainingQueries =
                new AtomicInteger(courseIds.size());

        Set<String> loadedAssignmentIds = new HashSet<>();

        for (String courseId : courseIds) {

            // Step 2: Load published assignments for this course.
            db.collection("assignments")
                    .whereEqualTo("courseId", courseId)
                    .whereEqualTo("status", "published")
                    .get()
                    .addOnSuccessListener(snapshot -> {

                        for (com.google.firebase.firestore.DocumentSnapshot document
                                : snapshot.getDocuments()) {

                            if (loadedAssignmentIds.add(document.getId())) {

                                Assignment assignment =
                                        Assignment.fromDocument(document);

                                allAssignments.add(assignment);
                            }
                        }

                    })
                    .addOnFailureListener(e -> {

                        showMessage(
                                "Unable to load course assignments: "
                                        + e.getMessage()
                        );

                    })
                    .addOnCompleteListener(task -> {

                        if (remainingQueries.decrementAndGet() == 0) {
                            updateAssignmentUI();
                        }

                    });
        }
    }

    private void setupSearch() {

        etAssignmentSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                filterAssignments(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void filterAssignments(String query) {

        String searchText = query.toLowerCase(Locale.getDefault()).trim();

        List<Assignment> filteredList = new ArrayList<>();

        for (Assignment assignment : allAssignments) {

            String title = assignment.getTitle() == null
                    ? "" : assignment.getTitle().toLowerCase(Locale.getDefault());

            String courseName = assignment.getCourseName() == null
                    ? "" : assignment.getCourseName().toLowerCase(Locale.getDefault());

            String courseCode = assignment.getCourseCode() == null
                    ? "" : assignment.getCourseCode().toLowerCase(Locale.getDefault());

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

    private void updateAssignmentUI() {

        int total = allAssignments.size();

        tvTotalAssignments.setText(String.valueOf(total));

        // Until student submission tracking is implemented,
        // published assignments are counted as pending.
        tvPendingAssignments.setText(String.valueOf(total));

        filterAssignments(
                etAssignmentSearch == null
                        ? ""
                        : etAssignmentSearch.getText().toString()
        );
    }


    private void showAssignmentDetails(Assignment assignment) {

        android.content.Intent intent = new android.content.Intent(
                requireContext(),
                com.edusmart.ai.activities.StudentAssignmentSubmissionActivity.class
        );

        intent.putExtra("assignmentId", assignment.getDocumentId());

        startActivity(intent);
    }


    private String safeText(String value) {
        return value == null || value.trim().isEmpty()
                ? "Not provided"
                : value;
    }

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
