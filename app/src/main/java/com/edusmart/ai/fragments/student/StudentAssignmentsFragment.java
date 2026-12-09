package com.edusmart.ai.fragments.student;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;

public class StudentAssignmentsFragment extends Fragment {

    private TextView tvStudentTotalAssignments;
    private TextView tvStudentPendingAssignments;
    private TextView tvStudentAssignmentResults;

    private EditText etStudentAssignmentSearch;

    private RecyclerView rvStudentAssignments;
    private View cardStudentAssignmentsEmpty;

    public StudentAssignmentsFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_student_assignments,
                container,
                false
        );

        tvStudentTotalAssignments =
                view.findViewById(R.id.tvStudentTotalAssignments);

        tvStudentPendingAssignments =
                view.findViewById(R.id.tvStudentPendingAssignments);

        tvStudentAssignmentResults =
                view.findViewById(R.id.tvStudentAssignmentResults);

        etStudentAssignmentSearch =
                view.findViewById(R.id.etStudentAssignmentSearch);

        rvStudentAssignments =
                view.findViewById(R.id.rvStudentAssignments);

        cardStudentAssignmentsEmpty =
                view.findViewById(R.id.cardStudentAssignmentsEmpty);

        // Temporary initial state until Firestore integration.
        tvStudentTotalAssignments.setText("0");
        tvStudentPendingAssignments.setText("0");
        tvStudentAssignmentResults.setText("0 assignments");

        rvStudentAssignments.setVisibility(View.GONE);
        cardStudentAssignmentsEmpty.setVisibility(View.VISIBLE);

        return view;
    }
}
