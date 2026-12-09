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

import com.edusmart.ai.R;
import com.google.firebase.auth.FirebaseAuth;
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

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private ListenerRegistration timetableListener;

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
        auth = FirebaseAuth.getInstance();

        tvCourseCount = view.findViewById(R.id.tvCourseCount);
        tvStudentCount = view.findViewById(R.id.tvStudentCount);
        tvAttendanceCount = view.findViewById(R.id.tvAttendanceCount);
        tvPendingTasks = view.findViewById(R.id.tvPendingTasks);

        // Initial values until live data arrives.
        tvCourseCount.setText("...");
        tvStudentCount.setText("...");
        tvAttendanceCount.setText("--");
        tvPendingTasks.setText("--");

        loadDashboardData();

        return view;
    }

    private void loadDashboardData() {

        if (auth.getCurrentUser() == null) {
            return;
        }

        String facultyUid = auth.getCurrentUser().getUid();

        timetableListener = db.collection("timetable")
                .whereEqualTo("facultyId", facultyUid)
                .addSnapshotListener((snapshot, error) -> {

                    if (!isAdded()) {
                        return;
                    }

                    if (error != null) {
                        Toast.makeText(
                                requireContext(),
                                "Unable to load faculty dashboard: "
                                        + error.getMessage(),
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

        for (com.google.firebase.firestore.DocumentSnapshot document
                : snapshot.getDocuments()) {

            String courseId = document.getString("courseId");

            if (courseId != null && !courseId.trim().isEmpty()) {
                assignedCourses.add(courseId);
            }
        }

        // Count unique courses assigned to this faculty member.
        tvCourseCount.setText(
                String.valueOf(assignedCourses.size())
        );

        // These modules will be connected in later steps.
        tvStudentCount.setText("--");
        tvAttendanceCount.setText("--");
        tvPendingTasks.setText("--");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (timetableListener != null) {
            timetableListener.remove();
            timetableListener = null;
        }
    }
}
