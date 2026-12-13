package com.edusmart.ai.fragments.student;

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
import com.edusmart.ai.adapters.StudentTimetableAdapter;
import com.edusmart.ai.models.StudentTimetable;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StudentTimetableFragment extends Fragment {

    private TextView tvStudentWeeklyClasses;
    private TextView tvStudentTimetableCourses;
    private TextView tvStudentSelectedDay;

    private MaterialButtonToggleGroup studentDayToggleGroup;

    private RecyclerView rvStudentTimetable;
    private View cardStudentTimetableEmpty;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private StudentTimetableAdapter timetableAdapter;

    private final List<StudentTimetable> allTimetableList =
            new ArrayList<>();

    private ListenerRegistration timetableListener;

    private String studentDepartment = "";
    private String selectedDay = "";

    public StudentTimetableFragment() {
        // Required empty public constructor.
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_student_timetable,
                container,
                false
        );

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initializeViews(view);
        setupRecyclerView();
        setupDaySelector();
        selectCurrentDay();

        loadStudentDepartment();

        return view;
    }

    private void initializeViews(View view) {

        tvStudentWeeklyClasses =
                view.findViewById(R.id.tvStudentWeeklyClasses);

        tvStudentTimetableCourses =
                view.findViewById(R.id.tvStudentTimetableCourses);

        tvStudentSelectedDay =
                view.findViewById(R.id.tvStudentSelectedDay);

        studentDayToggleGroup =
                view.findViewById(R.id.studentDayToggleGroup);

        rvStudentTimetable =
                view.findViewById(R.id.rvStudentTimetable);

        cardStudentTimetableEmpty =
                view.findViewById(R.id.cardStudentTimetableEmpty);
    }

    private void setupRecyclerView() {

        timetableAdapter = new StudentTimetableAdapter();

        rvStudentTimetable.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvStudentTimetable.setAdapter(timetableAdapter);
        rvStudentTimetable.setNestedScrollingEnabled(false);
        rvStudentTimetable.setHasFixedSize(false);
    }

    private void setupDaySelector() {

        studentDayToggleGroup.addOnButtonCheckedListener(
                (group, checkedId, isChecked) -> {

                    if (!isChecked) {
                        return;
                    }

                    if (checkedId == R.id.btnStudentMonday) {
                        selectedDay = "Monday";

                    } else if (checkedId == R.id.btnStudentTuesday) {
                        selectedDay = "Tuesday";

                    } else if (checkedId == R.id.btnStudentWednesday) {
                        selectedDay = "Wednesday";

                    } else if (checkedId == R.id.btnStudentThursday) {
                        selectedDay = "Thursday";

                    } else if (checkedId == R.id.btnStudentFriday) {
                        selectedDay = "Friday";
                    }

                    updateSelectedDay();
                    filterTimetableByDay();
                }
        );
    }

    private void updateSelectedDay() {

        if (tvStudentSelectedDay != null) {
            if (selectedDay == null || selectedDay.isEmpty()) {
                tvStudentSelectedDay.setText("Select a day");
            } else {
                tvStudentSelectedDay.setText(
                        selectedDay + " Schedule"
                );
            }
        }
    }

    private void selectCurrentDay() {

        Calendar calendar = Calendar.getInstance();

        int day = calendar.get(Calendar.DAY_OF_WEEK);

        int buttonId;

        switch (day) {

            case Calendar.MONDAY:
                buttonId = R.id.btnStudentMonday;
                break;

            case Calendar.TUESDAY:
                buttonId = R.id.btnStudentTuesday;
                break;

            case Calendar.WEDNESDAY:
                buttonId = R.id.btnStudentWednesday;
                break;

            case Calendar.THURSDAY:
                buttonId = R.id.btnStudentThursday;
                break;

            case Calendar.FRIDAY:
                buttonId = R.id.btnStudentFriday;
                break;

            default:
                // Weekend fallback.
                buttonId = R.id.btnStudentMonday;
                break;
        }

        studentDayToggleGroup.post(() ->
                studentDayToggleGroup.check(buttonId)
        );
    }

    private void loadStudentDepartment() {

        if (auth.getCurrentUser() == null) {

            showError("Please log in again.");
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded()) {
                        return;
                    }

                    if (!document.exists()) {

                        showError("Student profile not found.");
                        return;
                    }

                    String department =
                            document.getString("department");

                    if (department == null
                            || department.trim().isEmpty()) {

                        showError(
                                "Your department is missing from your profile."
                        );

                        return;
                    }

                    studentDepartment = department.trim();

                    loadDepartmentTimetable();
                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) {
                        return;
                    }

                    showError(
                            "Unable to load student profile: "
                                    + e.getMessage()
                    );
                });
    }

    private void loadDepartmentTimetable() {

        if (studentDepartment.isEmpty()) {
            return;
        }

        if (timetableListener != null) {
            timetableListener.remove();
        }

        timetableListener = db.collection("timetable")
                .whereEqualTo("department", studentDepartment)
                .addSnapshotListener((snapshot, error) -> {

                    if (!isAdded()) {
                        return;
                    }

                    if (error != null) {

                        showError(
                                "Unable to load timetable: "
                                        + error.getMessage()
                        );

                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    allTimetableList.clear();

                    Set<String> uniqueCourses = new HashSet<>();

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

                        StudentTimetable timetable =
                                document.toObject(StudentTimetable.class);

                        if (timetable != null) {

                            timetable.setId(document.getId());

                            allTimetableList.add(timetable);

                            String courseId = timetable.getCourseId();

                            if (courseId != null
                                    && !courseId.trim().isEmpty()) {

                                uniqueCourses.add(courseId.trim());
                            }
                        }
                    }

                    // Count all weekly classes.
                    tvStudentWeeklyClasses.setText(
                            String.valueOf(allTimetableList.size())
                    );

                    // Count unique courses.
                    tvStudentTimetableCourses.setText(
                            String.valueOf(uniqueCourses.size())
                    );

                    filterTimetableByDay();
                });
    }

    private void filterTimetableByDay() {

        if (!isAdded() || timetableAdapter == null) {
            return;
        }

        List<StudentTimetable> filteredList =
                new ArrayList<>();

        for (StudentTimetable timetable : allTimetableList) {

            String timetableDay = timetable.getDay();

            if (timetableDay != null
                    && selectedDay.equalsIgnoreCase(
                    timetableDay.trim()
            )) {

                filteredList.add(timetable);
            }
        }

        // Sort classes by starting time.
        filteredList.sort(
                Comparator.comparing(
                        timetable -> {

                            String time = timetable.getStartTime();

                            if (time == null || time.trim().isEmpty()) {
                                return "99:99";
                            }

                            return time.trim();
                        }
                )
        );

        timetableAdapter.setTimetableList(filteredList);

        if (filteredList.isEmpty()) {

            rvStudentTimetable.setVisibility(View.GONE);

            cardStudentTimetableEmpty.setVisibility(
                    View.VISIBLE
            );

        } else {

            cardStudentTimetableEmpty.setVisibility(
                    View.GONE
            );

            rvStudentTimetable.setVisibility(
                    View.VISIBLE
            );
        }
    }

    private void showError(String message) {

        if (!isAdded()) {
            return;
        }

        allTimetableList.clear();

        if (timetableAdapter != null) {
            timetableAdapter.setTimetableList(allTimetableList);
        }

        if (tvStudentWeeklyClasses != null) {
            tvStudentWeeklyClasses.setText("0");
        }

        if (tvStudentTimetableCourses != null) {
            tvStudentTimetableCourses.setText("0");
        }

        if (rvStudentTimetable != null) {
            rvStudentTimetable.setVisibility(View.GONE);
        }

        if (cardStudentTimetableEmpty != null) {
            cardStudentTimetableEmpty.setVisibility(View.VISIBLE);
        }

        Toast.makeText(
                requireContext(),
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    public void onDestroyView() {

        if (timetableListener != null) {
            timetableListener.remove();
            timetableListener = null;
        }

        timetableAdapter = null;

        super.onDestroyView();
    }
}
