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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.activities.AIAssignmentGeneratorActivity;
import com.edusmart.ai.activities.ManualAssignmentActivity;
import com.edusmart.ai.adapters.FacultyAssignmentAdapter;
import com.edusmart.ai.models.Assignment;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FacultyAssignmentsFragment extends Fragment {

    private TextView tvTotalAssignments;
    private TextView tvPendingAssignments;

    private MaterialCardView cardCreateAssignment;
    private MaterialCardView cardGenerateAssignmentAI;
    private MaterialCardView cardEmptyAssignments;

    private RecyclerView rvFacultyAssignments;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private FacultyAssignmentAdapter adapter;

    private ListenerRegistration assignmentsListener;

    public FacultyAssignmentsFragment() {
        // Required empty constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_faculty_assignments,
                container,
                false
        );

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        tvTotalAssignments =
                view.findViewById(R.id.tvTotalAssignments);

        tvPendingAssignments =
                view.findViewById(R.id.tvPendingAssignments);

        cardCreateAssignment =
                view.findViewById(R.id.cardCreateAssignment);

        cardGenerateAssignmentAI =
                view.findViewById(R.id.cardGenerateAssignmentAI);

        cardEmptyAssignments =
                view.findViewById(R.id.cardEmptyAssignments);

        rvFacultyAssignments =
                view.findViewById(R.id.rvFacultyAssignments);

        setupRecyclerView();
        setupInitialState();
        setupClickListeners();

        return view;
    }


    private void setupRecyclerView() {

        adapter = new FacultyAssignmentAdapter(
                this::showDeleteConfirmation,
                this::openSubmissionManagement
        );

        rvFacultyAssignments.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvFacultyAssignments.setAdapter(adapter);

        rvFacultyAssignments.setNestedScrollingEnabled(false);
        rvFacultyAssignments.setHasFixedSize(false);
        rvFacultyAssignments.setClipToPadding(false);
        rvFacultyAssignments.setOverScrollMode(View.OVER_SCROLL_NEVER);
    }

    private void openSubmissionManagement(Assignment assignment) {

        if (assignment == null || assignment.getDocumentId() == null) {
            return;
        }

        Intent intent = new Intent(
                requireContext(),
                com.edusmart.ai.activities.FacultySubmissionManagementActivity.class
        );

        intent.putExtra("assignmentId", assignment.getDocumentId());
        intent.putExtra("assignmentTitle", assignment.getTitle());
        intent.putExtra("totalMarks", assignment.getTotalMarks());

        startActivity(intent);
    }


    @Override
    public void onStart() {
        super.onStart();
        loadFacultyAssignments();
    }

    @Override
    public void onStop() {
        super.onStop();

        if (assignmentsListener != null) {
            assignmentsListener.remove();
            assignmentsListener = null;
        }
    }

    private void setupInitialState() {

        tvTotalAssignments.setText("0");
        tvPendingAssignments.setText("0");

        cardEmptyAssignments.setVisibility(View.VISIBLE);
        rvFacultyAssignments.setVisibility(View.GONE);
    }

    private void loadFacultyAssignments() {

        if (auth.getCurrentUser() == null) {
            setupInitialState();
            return;
        }

        String facultyUid = auth.getCurrentUser().getUid();

        if (assignmentsListener != null) {
            assignmentsListener.remove();
        }

        assignmentsListener = db.collection("assignments")
                .whereEqualTo("facultyId", facultyUid)
                .addSnapshotListener((snapshot, error) -> {

                    if (!isAdded()) {
                        return;
                    }

                    if (error != null) {

                        Toast.makeText(
                                requireContext(),
                                "Unable to load assignments: "
                                        + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        setupInitialState();
                        return;
                    }

                    if (snapshot == null) {
                        setupInitialState();
                        return;
                    }

                    List<Assignment> assignmentList =
                            new ArrayList<>();

                    int draftCount = 0;

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

                        Assignment assignment =
                                Assignment.fromDocument(document);

                        assignmentList.add(assignment);

                        if ("draft".equalsIgnoreCase(
                                assignment.getStatus())) {
                            draftCount++;
                        }
                    }

                    // Display newest assignments first.
                    Collections.sort(
                            assignmentList,
                            (a, b) -> {

                                if (a.getCreatedAt() == null
                                        && b.getCreatedAt() == null) {
                                    return 0;
                                }

                                if (a.getCreatedAt() == null) {
                                    return 1;
                                }

                                if (b.getCreatedAt() == null) {
                                    return -1;
                                }

                                return b.getCreatedAt().compareTo(
                                        a.getCreatedAt()
                                );
                            }
                    );

                    int totalAssignments = assignmentList.size();

                    tvTotalAssignments.setText(
                            String.valueOf(totalAssignments)
                    );

                    tvPendingAssignments.setText(
                            String.valueOf(draftCount)
                    );

                    adapter.setAssignments(assignmentList);

                    if (totalAssignments == 0) {

                        cardEmptyAssignments.setVisibility(View.VISIBLE);
                        rvFacultyAssignments.setVisibility(View.GONE);

                    } else {

                        cardEmptyAssignments.setVisibility(View.GONE);
                        rvFacultyAssignments.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void setupClickListeners() {

        cardCreateAssignment.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    ManualAssignmentActivity.class
            );

            startActivity(intent);
        });

        cardGenerateAssignmentAI.setOnClickListener(v -> {

            Intent intent = new Intent(
                    requireContext(),
                    AIAssignmentGeneratorActivity.class
            );

            startActivity(intent);
        });
    }

    private void showDeleteConfirmation(Assignment assignment) {

        if (!isAdded() || assignment == null) {
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Assignment")
                .setMessage(
                        "Are you sure you want to permanently delete "
                                + "this assignment?\n\n"
                                + "This action cannot be undone."
                )
                .setNegativeButton(
                        "Cancel",
                        (dialog, which) -> dialog.dismiss()
                )
                .setPositiveButton(
                        "Delete",
                        (dialog, which) -> deleteAssignment(assignment)
                )
                .show();
    }

    private void deleteAssignment(Assignment assignment) {

        if (!isAdded()) {
            return;
        }

        if (assignment == null
                || assignment.getDocumentId() == null
                || assignment.getDocumentId().trim().isEmpty()) {

            Toast.makeText(
                    requireContext(),
                    "Unable to identify this assignment.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        db.collection("assignments")
                .document(assignment.getDocumentId())
                .delete()
                .addOnSuccessListener(unused -> {

                    if (!isAdded()) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            "Assignment deleted successfully.",
                            Toast.LENGTH_SHORT
                    ).show();

                    // The Firestore snapshot listener automatically
                    // refreshes the assignment list and counters.
                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            "Deletion failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}
