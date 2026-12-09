package com.edusmart.ai.fragments.student;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;

public class StudentAttendanceFragment extends Fragment {

    private TextView tvStudentOverallAttendance;
    private TextView tvStudentPresentCount;
    private TextView tvStudentAbsentCount;
    private TextView tvStudentTotalClasses;

    private ProgressBar progressStudentAttendance;
    private RecyclerView rvStudentAttendance;
    private View cardStudentAttendanceEmpty;

    public StudentAttendanceFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_student_attendance,
                container,
                false
        );

        tvStudentOverallAttendance =
                view.findViewById(R.id.tvStudentOverallAttendance);

        tvStudentPresentCount =
                view.findViewById(R.id.tvStudentPresentCount);

        tvStudentAbsentCount =
                view.findViewById(R.id.tvStudentAbsentCount);

        tvStudentTotalClasses =
                view.findViewById(R.id.tvStudentTotalClasses);

        progressStudentAttendance =
                view.findViewById(R.id.progressStudentAttendance);

        rvStudentAttendance =
                view.findViewById(R.id.rvStudentAttendance);

        cardStudentAttendanceEmpty =
                view.findViewById(R.id.cardStudentAttendanceEmpty);

        // Temporary initial state until attendance integration.
        tvStudentOverallAttendance.setText("0%");
        tvStudentPresentCount.setText("0");
        tvStudentAbsentCount.setText("0");
        tvStudentTotalClasses.setText("0");

        progressStudentAttendance.setProgress(0);

        rvStudentAttendance.setVisibility(View.GONE);
        cardStudentAttendanceEmpty.setVisibility(View.VISIBLE);

        return view;
    }
}
