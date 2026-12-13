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
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.activities.TakeAttendanceActivity;
import com.edusmart.ai.adapters.FacultyRecentAttendanceAdapter;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FacultyAttendanceFragment extends Fragment {

    private TextView tvOverallAttendance;
    private TextView tvPresentCount;
    private TextView tvAbsentCount;
    private TextView tvLateCount;
    private TextView tvSessionCount;

    private MaterialCardView cardTakeAttendance;
    private MaterialCardView cardAttendanceEmpty;

    private RecyclerView rvRecentAttendance;

    private FacultyRecentAttendanceAdapter attendanceAdapter;

    private FirebaseFirestore db;

    public FacultyAttendanceFragment() {
        // Required empty constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_faculty_attendance,
                container,
                false
        );

        db = FirebaseFirestore.getInstance();

        tvOverallAttendance = view.findViewById(R.id.tvOverallAttendance);
        tvPresentCount = view.findViewById(R.id.tvPresentCount);
        tvAbsentCount = view.findViewById(R.id.tvAbsentCount);
        tvLateCount = view.findViewById(R.id.tvLateCount);
        tvSessionCount = view.findViewById(R.id.tvSessionCount);

        cardTakeAttendance = view.findViewById(R.id.cardTakeAttendance);
        cardAttendanceEmpty = view.findViewById(R.id.cardAttendanceEmpty);

        rvRecentAttendance = view.findViewById(R.id.rvRecentAttendance);

        attendanceAdapter = new FacultyRecentAttendanceAdapter();

        rvRecentAttendance.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvRecentAttendance.setAdapter(attendanceAdapter);
        rvRecentAttendance.setNestedScrollingEnabled(false);

        setupInitialState();
        setupClickListeners();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();

        loadAttendanceData();
    }

    private void setupInitialState() {

        tvOverallAttendance.setText("0%");
        tvPresentCount.setText("0");
        tvAbsentCount.setText("0");
        tvLateCount.setText("0");
        tvSessionCount.setText("0");

        cardAttendanceEmpty.setVisibility(View.VISIBLE);
        rvRecentAttendance.setVisibility(View.GONE);
    }

    private void setupClickListeners() {

        cardTakeAttendance.setOnClickListener(v -> {

            if (!isAdded()) return;

            Intent intent = new Intent(
                    requireContext(),
                    TakeAttendanceActivity.class
            );

            startActivity(intent);
        });
    }

    private void loadAttendanceData() {

        if (!isAdded()) return;

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }

        String facultyId = FirebaseAuth.getInstance()
                .getCurrentUser()
                .getUid();

        db.collection("attendance")
                .whereEqualTo("facultyId", facultyId)
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    if (!isAdded() || getView() == null) return;

                    int present = 0;
                    int absent = 0;
                    int late = 0;

                    Map<String, FacultyRecentAttendanceAdapter.AttendanceSession>
                            sessionMap = new HashMap<>();

                    for (DocumentSnapshot document :
                            querySnapshot.getDocuments()) {

                        String status = document.getString("status");

                        String courseId = document.getString("courseId");
                        String courseName = document.getString("courseName");
                        String courseCode = document.getString("courseCode");
                        String sessionDate = document.getString("sessionDate");

                        if ("Present".equalsIgnoreCase(status)) {
                            present++;
                        } else if ("Absent".equalsIgnoreCase(status)) {
                            absent++;
                        } else if ("Late".equalsIgnoreCase(status)) {
                            late++;
                        }

                        if (courseId == null || sessionDate == null) {
                            continue;
                        }

                        String sessionKey = courseId + "_" + sessionDate;

                        FacultyRecentAttendanceAdapter.AttendanceSession session =
                                sessionMap.get(sessionKey);

                        if (session == null) {

                            session = new FacultyRecentAttendanceAdapter.AttendanceSession(
                                    courseName != null ? courseName : "Unknown Course",
                                    courseCode != null ? courseCode : "",
                                    sessionDate,
                                    0,
                                    0,
                                    0
                            );

                            sessionMap.put(sessionKey, session);
                        }

                        if ("Present".equalsIgnoreCase(status)) {
                            session.presentCount++;
                        } else if ("Absent".equalsIgnoreCase(status)) {
                            session.absentCount++;
                        } else if ("Late".equalsIgnoreCase(status)) {
                            session.lateCount++;
                        }
                    }

                    int total = present + absent + late;

                    int percentage = total == 0
                            ? 0
                            : Math.round((present * 100f) / total);

                    tvOverallAttendance.setText(percentage + "%");
                    tvPresentCount.setText(String.valueOf(present));
                    tvAbsentCount.setText(String.valueOf(absent));
                    tvLateCount.setText(String.valueOf(late));
                    tvSessionCount.setText(
                            String.valueOf(sessionMap.size())
                    );

                    List<FacultyRecentAttendanceAdapter.AttendanceSession>
                            recentSessions = new ArrayList<>(sessionMap.values());

                    Collections.sort(
                            recentSessions,
                            (first, second) ->
                                    second.sessionDate.compareTo(first.sessionDate)
                    );

                    // Display only the five most recent sessions.
                    if (recentSessions.size() > 5) {
                        recentSessions = new ArrayList<>(
                                recentSessions.subList(0, 5)
                        );
                    }

                    attendanceAdapter.setSessions(recentSessions);

                    if (recentSessions.isEmpty()) {

                        cardAttendanceEmpty.setVisibility(View.VISIBLE);
                        rvRecentAttendance.setVisibility(View.GONE);

                    } else {

                        cardAttendanceEmpty.setVisibility(View.GONE);
                        rvRecentAttendance.setVisibility(View.VISIBLE);
                    }

                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) return;

                    Toast.makeText(
                            requireContext(),
                            "Unable to load attendance: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}
