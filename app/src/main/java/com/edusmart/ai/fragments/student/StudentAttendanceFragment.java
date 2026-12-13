package com.edusmart.ai.fragments.student;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.StudentAttendanceAdapter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class StudentAttendanceFragment extends Fragment {

    private TextView tvStudentOverallAttendance;
    private TextView tvStudentPresentCount;
    private TextView tvStudentAbsentCount;
    private TextView tvStudentLateCount;
    private TextView tvStudentTotalClasses;

    private ProgressBar progressStudentAttendance;

    private RecyclerView rvStudentAttendance;

    private View cardStudentAttendanceEmpty;

    private StudentAttendanceAdapter attendanceAdapter;

    private FirebaseFirestore db;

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

        db = FirebaseFirestore.getInstance();

        tvStudentOverallAttendance =
                view.findViewById(R.id.tvStudentOverallAttendance);

        tvStudentPresentCount =
                view.findViewById(R.id.tvStudentPresentCount);

        tvStudentAbsentCount =
                view.findViewById(R.id.tvStudentAbsentCount);

        tvStudentLateCount =
                view.findViewById(R.id.tvStudentLateCount);

        tvStudentTotalClasses =
                view.findViewById(R.id.tvStudentTotalClasses);

        progressStudentAttendance =
                view.findViewById(R.id.progressStudentAttendance);

        rvStudentAttendance =
                view.findViewById(R.id.rvStudentAttendance);

        cardStudentAttendanceEmpty =
                view.findViewById(R.id.cardStudentAttendanceEmpty);

        attendanceAdapter = new StudentAttendanceAdapter();

        rvStudentAttendance.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvStudentAttendance.setAdapter(attendanceAdapter);

        rvStudentAttendance.setNestedScrollingEnabled(false);

        setupInitialState();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();

        loadStudentAttendance();
    }

    private void setupInitialState() {

        tvStudentOverallAttendance.setText("0%");
        tvStudentPresentCount.setText("0");
        tvStudentAbsentCount.setText("0");
        tvStudentLateCount.setText("0");
        tvStudentTotalClasses.setText("0");

        progressStudentAttendance.setProgress(0);

        rvStudentAttendance.setVisibility(View.GONE);

        cardStudentAttendanceEmpty.setVisibility(View.VISIBLE);
    }

    private void loadStudentAttendance() {

        if (!isAdded() || getView() == null) {
            return;
        }

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {

            Toast.makeText(
                    requireContext(),
                    "Please log in again.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String studentId = FirebaseAuth.getInstance()
                .getCurrentUser()
                .getUid();

        db.collection("attendance")
                .whereEqualTo("studentId", studentId)
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    int present = 0;
                    int absent = 0;
                    int late = 0;

                    List<StudentAttendanceAdapter.AttendanceRecord>
                            attendanceList = new ArrayList<>();

                    for (DocumentSnapshot document :
                            querySnapshot.getDocuments()) {

                        String courseName =
                                document.getString("courseName");

                        String courseCode =
                                document.getString("courseCode");

                        String sessionDate =
                                document.getString("sessionDate");

                        String status =
                                document.getString("status");

                        if ("Present".equalsIgnoreCase(status)) {

                            present++;

                        } else if ("Absent".equalsIgnoreCase(status)) {

                            absent++;

                        } else if ("Late".equalsIgnoreCase(status)) {

                            late++;
                        }

                        attendanceList.add(
                                new StudentAttendanceAdapter.AttendanceRecord(
                                        courseName != null
                                                ? courseName : "Unknown Course",

                                        courseCode != null
                                                ? courseCode : "",

                                        sessionDate != null
                                                ? sessionDate : "Date unavailable",

                                        status != null
                                                ? status : "Unknown"
                                )
                        );
                    }

                    int totalClasses = present + absent + late;

                    int percentage = totalClasses == 0
                            ? 0
                            : Math.round(
                            (present * 100f) / totalClasses
                    );

                    // Update attendance statistics.

                    tvStudentOverallAttendance.setText(
                            percentage + "%"
                    );

                    tvStudentPresentCount.setText(
                            String.valueOf(present)
                    );

                    tvStudentAbsentCount.setText(
                            String.valueOf(absent)
                    );

                    tvStudentLateCount.setText(
                            String.valueOf(late)
                    );

                    tvStudentTotalClasses.setText(
                            String.valueOf(totalClasses)
                    );

                    progressStudentAttendance.setProgress(
                            percentage
                    );

                    // Sort attendance history by date, newest first.

                    Collections.sort(
                            attendanceList,
                            (first, second) ->
                                    second.sessionDate.compareTo(
                                            first.sessionDate
                                    )
                    );

                    attendanceAdapter.setAttendanceRecords(
                            attendanceList
                    );

                    // Update empty state.

                    if (attendanceList.isEmpty()) {

                        cardStudentAttendanceEmpty.setVisibility(
                                View.VISIBLE
                        );

                        rvStudentAttendance.setVisibility(
                                View.GONE
                        );

                    } else {

                        cardStudentAttendanceEmpty.setVisibility(
                                View.GONE
                        );

                        rvStudentAttendance.setVisibility(
                                View.VISIBLE
                        );
                    }

                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) {
                        return;
                    }

                    Toast.makeText(
                            requireContext(),
                            "Unable to load attendance: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}
