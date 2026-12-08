package com.edusmart.ai.fragments.faculty;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.edusmart.ai.R;
import com.google.firebase.firestore.FirebaseFirestore;

public class FacultyHomeFragment extends Fragment {

    private TextView tvCourseCount;
    private TextView tvStudentCount;
    private TextView tvAttendanceCount;
    private TextView tvPendingTasks;

    private FirebaseFirestore db;

    public FacultyHomeFragment() {
        // Required empty constructor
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

        tvCourseCount = view.findViewById(R.id.tvCourseCount);
        tvStudentCount = view.findViewById(R.id.tvStudentCount);
        tvAttendanceCount = view.findViewById(R.id.tvAttendanceCount);
        tvPendingTasks = view.findViewById(R.id.tvPendingTasks);

        loadDashboardData();

        return view;
    }

    private void loadDashboardData() {

        // Initial placeholders until academic modules are connected.
        tvCourseCount.setText("0");
        tvStudentCount.setText("0");
        tvAttendanceCount.setText("0%");
        tvPendingTasks.setText("0");
    }
}
