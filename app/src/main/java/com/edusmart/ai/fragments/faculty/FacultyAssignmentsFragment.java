package com.edusmart.ai.fragments.faculty;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.android.material.card.MaterialCardView;

public class FacultyAssignmentsFragment extends Fragment {

    private TextView tvTotalAssignments;
    private TextView tvPendingAssignments;

    private MaterialCardView cardCreateAssignment;
    private MaterialCardView cardEmptyAssignments;

    private RecyclerView rvFacultyAssignments;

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

        tvTotalAssignments =
                view.findViewById(R.id.tvTotalAssignments);

        tvPendingAssignments =
                view.findViewById(R.id.tvPendingAssignments);

        cardCreateAssignment =
                view.findViewById(R.id.cardCreateAssignment);

        cardEmptyAssignments =
                view.findViewById(R.id.cardEmptyAssignments);

        rvFacultyAssignments =
                view.findViewById(R.id.rvFacultyAssignments);

        setupInitialState();
        setupClickListeners();

        return view;
    }

    private void setupInitialState() {

        tvTotalAssignments.setText("0");
        tvPendingAssignments.setText("0");

        cardEmptyAssignments.setVisibility(View.VISIBLE);
        rvFacultyAssignments.setVisibility(View.GONE);
    }

    private void setupClickListeners() {

        cardCreateAssignment.setOnClickListener(v -> {

            if (!isAdded()) {
                return;
            }

            Toast.makeText(
                    requireContext(),
                    "Assignment creation will be available soon.",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }
}
