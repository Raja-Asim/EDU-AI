
package com.edusmart.ai.activities;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.TimetableAdapter;
import com.edusmart.ai.models.TimetableEntry;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class TimetableManagementActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private TextView tvTotalClasses;
    private TextView tvTodayClasses;
    private TextView tvEmptyTimetable;
    private TextView tvEmptyWeeklyTimetable;

    private MaterialButton btnAddTimetable;
    private MaterialButtonToggleGroup toggleTimetableView;

    private Spinner spinnerDayFilter;
    private RecyclerView rvTimetable;

    private LinearLayout layoutListTimetable;
    private LinearLayout layoutWeeklyTimetable;
    private LinearLayout weeklyDaysContainer;

    private final List<TimetableEntry> allTimetableEntries =
            new ArrayList<>();

    private final List<TimetableEntry> displayedEntries =
            new ArrayList<>();

    private TimetableAdapter timetableAdapter;

    private String selectedDay = "All Days";

    private boolean isWeeklyView = false;

    private ListenerRegistration timetableListener;

    private final String[] days = {
            "Monday",
            "Tuesday",
            "Wednesday",
            "Thursday",
            "Friday",
            "Saturday",
            "Sunday"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timetable_management);

        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupRecyclerView();
        setupDayFilter();
        setupViewToggle();
        setupClickListeners();
        loadTimetableEntries();
    }

    private void initializeViews() {

        tvTotalClasses = findViewById(R.id.tvTotalClasses);
        tvTodayClasses = findViewById(R.id.tvTodayClasses);
        tvEmptyTimetable = findViewById(R.id.tvEmptyTimetable);
        tvEmptyWeeklyTimetable =
                findViewById(R.id.tvEmptyWeeklyTimetable);

        btnAddTimetable = findViewById(R.id.btnAddTimetable);

        spinnerDayFilter = findViewById(R.id.spinnerDayFilter);
        rvTimetable = findViewById(R.id.rvTimetable);

        toggleTimetableView =
                findViewById(R.id.toggleTimetableView);

        layoutListTimetable =
                findViewById(R.id.layoutListTimetable);

        layoutWeeklyTimetable =
                findViewById(R.id.layoutWeeklyTimetable);

        weeklyDaysContainer =
                findViewById(R.id.weeklyDaysContainer);
    }

    private void setupRecyclerView() {

        rvTimetable.setLayoutManager(
                new LinearLayoutManager(this)
        );

        timetableAdapter = new TimetableAdapter(
                displayedEntries,
                this::showDeleteConfirmation,
                this::openEditScreen
        );

        rvTimetable.setAdapter(timetableAdapter);
    }

    private void setupDayFilter() {

        String[] filterDays = {
                "All Days",
                "Monday",
                "Tuesday",
                "Wednesday",
                "Thursday",
                "Friday",
                "Saturday",
                "Sunday"
        };

        ArrayAdapter<String> spinnerAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        filterDays
                );

        spinnerAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerDayFilter.setAdapter(spinnerAdapter);

        spinnerDayFilter.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        selectedDay = filterDays[position];
                        applyDayFilter();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent
                    ) {
                    }
                }
        );
    }

    private void setupViewToggle() {

        toggleTimetableView.addOnButtonCheckedListener(
                (group, checkedId, isChecked) -> {

                    if (!isChecked) {
                        return;
                    }

                    if (checkedId == R.id.btnListView) {

                        isWeeklyView = false;

                        layoutListTimetable.setVisibility(View.VISIBLE);
                        layoutWeeklyTimetable.setVisibility(View.GONE);

                    } else if (checkedId == R.id.btnWeeklyView) {

                        isWeeklyView = true;

                        layoutListTimetable.setVisibility(View.GONE);
                        layoutWeeklyTimetable.setVisibility(View.VISIBLE);

                        renderWeeklyView();
                    }
                }
        );
    }

    private void setupClickListeners() {

        btnAddTimetable.setOnClickListener(v -> {

            Intent intent = new Intent(
                    TimetableManagementActivity.this,
                    AddTimetableActivity.class
            );

            startActivity(intent);
        });
    }

    private void openEditScreen(TimetableEntry entry) {

        if (entry.getId() == null ||
                entry.getId().trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Unable to edit this schedule.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent intent = new Intent(
                TimetableManagementActivity.this,
                AddTimetableActivity.class
        );

        intent.putExtra("timetableId", entry.getId());
        intent.putExtra("courseId", entry.getCourseId());
        intent.putExtra("courseName", entry.getCourseName());
        intent.putExtra("courseCode", entry.getCourseCode());
        intent.putExtra("facultyId", entry.getFacultyId());
        intent.putExtra("facultyName", entry.getFacultyName());
        intent.putExtra("day", entry.getDay());
        intent.putExtra("startTime", entry.getStartTime());
        intent.putExtra("endTime", entry.getEndTime());
        intent.putExtra("room", entry.getRoom());

        startActivity(intent);
    }

    private void loadTimetableEntries() {

        timetableListener = db.collection("timetable")
                .addSnapshotListener((value, error) -> {

                    if (error != null) {

                        Toast.makeText(
                                this,
                                "Unable to load timetable: "
                                        + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    if (value == null) {
                        return;
                    }

                    allTimetableEntries.clear();

                    for (DocumentSnapshot document :
                            value.getDocuments()) {

                        TimetableEntry entry =
                                document.toObject(TimetableEntry.class);

                        if (entry != null) {

                            entry.setId(document.getId());

                            allTimetableEntries.add(entry);
                        }
                    }

                    updateStatistics();
                    applyDayFilter();

                    if (isWeeklyView) {
                        renderWeeklyView();
                    }
                });
    }

    private void updateStatistics() {

        int totalClasses = allTimetableEntries.size();
        int todayClasses = 0;

        String today = Calendar.getInstance().getDisplayName(
                Calendar.DAY_OF_WEEK,
                Calendar.LONG,
                Locale.ENGLISH
        );

        if (today == null) {
            today = "";
        }

        for (TimetableEntry entry : allTimetableEntries) {

            if (entry.getDay() != null &&
                    entry.getDay().equalsIgnoreCase(today)) {

                todayClasses++;
            }
        }

        tvTotalClasses.setText(String.valueOf(totalClasses));
        tvTodayClasses.setText(String.valueOf(todayClasses));
    }

    private void applyDayFilter() {

        displayedEntries.clear();

        for (TimetableEntry entry : allTimetableEntries) {

            if (selectedDay.equals("All Days")) {

                displayedEntries.add(entry);

            } else if (entry.getDay() != null &&
                    entry.getDay().equalsIgnoreCase(selectedDay)) {

                displayedEntries.add(entry);
            }
        }

        Collections.sort(displayedEntries, (entry1, entry2) -> {

            int dayComparison = Integer.compare(
                    getDayOrder(entry1.getDay()),
                    getDayOrder(entry2.getDay())
            );

            if (dayComparison != 0) {
                return dayComparison;
            }

            return compareStartTimes(
                    entry1.getStartTime(),
                    entry2.getStartTime()
            );
        });

        timetableAdapter.notifyDataSetChanged();

        if (displayedEntries.isEmpty()) {

            tvEmptyTimetable.setVisibility(View.VISIBLE);
            rvTimetable.setVisibility(View.GONE);

        } else {

            tvEmptyTimetable.setVisibility(View.GONE);
            rvTimetable.setVisibility(View.VISIBLE);
        }
    }

    // ==========================================
    // WEEKLY VIEW
    // ==========================================

    private void renderWeeklyView() {

        weeklyDaysContainer.removeAllViews();

        int totalWeeklyClasses = 0;

        for (String day : days) {

            List<TimetableEntry> dayEntries = new ArrayList<>();

            for (TimetableEntry entry : allTimetableEntries) {

                if (entry.getDay() != null &&
                        entry.getDay().equalsIgnoreCase(day)) {

                    dayEntries.add(entry);
                }
            }

            Collections.sort(dayEntries, (entry1, entry2) ->
                    compareStartTimes(
                            entry1.getStartTime(),
                            entry2.getStartTime()
                    )
            );

            totalWeeklyClasses += dayEntries.size();

            addWeeklyDaySection(day, dayEntries);
        }

        tvEmptyWeeklyTimetable.setVisibility(
                totalWeeklyClasses == 0
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    private void addWeeklyDaySection(
            String day,
            List<TimetableEntry> entries
    ) {

        LinearLayout daySection = new LinearLayout(this);

        daySection.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams sectionParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        sectionParams.bottomMargin = dp(17);

        daySection.setLayoutParams(sectionParams);

        // Day heading

        LinearLayout heading = new LinearLayout(this);

        heading.setOrientation(LinearLayout.HORIZONTAL);
        heading.setGravity(Gravity.CENTER_VERTICAL);

        TextView dayName = new TextView(this);

        dayName.setText(day);
        dayName.setTextSize(15);
        dayName.setTextColor(Color.rgb(23, 43, 77));
        dayName.setTypeface(null, Typeface.BOLD);

        heading.addView(
                dayName,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        TextView count = new TextView(this);

        count.setText(entries.size() + " classes");
        count.setTextSize(11);
        count.setTextColor(Color.rgb(37, 99, 235));

        count.setPadding(dp(10), dp(5), dp(10), dp(5));

        count.setBackground(createRoundedBackground(
                Color.rgb(234, 241, 255),
                dp(20)
        ));

        heading.addView(count);

        daySection.addView(heading);

        // Classes or empty day message

        if (entries.isEmpty()) {

            TextView emptyDay = new TextView(this);

            emptyDay.setText("No classes scheduled");
            emptyDay.setTextSize(12);
            emptyDay.setTextColor(Color.rgb(145, 155, 170));

            emptyDay.setPadding(
                    dp(11),
                    dp(12),
                    dp(11),
                    dp(12)
            );

            daySection.addView(emptyDay);

        } else {

            for (TimetableEntry entry : entries) {

                daySection.addView(
                        createWeeklyClassCard(entry)
                );
            }
        }

        weeklyDaysContainer.addView(daySection);
    }

    private MaterialCardView createWeeklyClassCard(
            TimetableEntry entry
    ) {

        MaterialCardView card = new MaterialCardView(this);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.topMargin = dp(9);

        card.setLayoutParams(cardParams);
        card.setRadius(dp(12));
        card.setCardElevation(0);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.rgb(226, 234, 245));
        card.setCardBackgroundColor(Color.rgb(248, 250, 254));

        LinearLayout content = new LinearLayout(this);

        content.setOrientation(LinearLayout.VERTICAL);

        content.setPadding(
                dp(13),
                dp(12),
                dp(13),
                dp(12)
        );

        // Course name

        TextView courseName = new TextView(this);

        String name = entry.getCourseName();

        courseName.setText(
                name == null || name.trim().isEmpty()
                        ? "Unnamed Course"
                        : name
        );

        courseName.setTextSize(14);
        courseName.setTextColor(Color.rgb(23, 43, 77));
        courseName.setTypeface(null, Typeface.BOLD);

        content.addView(courseName);

        // Course code

        TextView courseCode = new TextView(this);

        courseCode.setText(
                entry.getCourseCode() == null
                        ? ""
                        : entry.getCourseCode()
        );

        courseCode.setTextSize(11);
        courseCode.setTextColor(Color.rgb(105, 120, 142));

        LinearLayout.LayoutParams codeParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        codeParams.topMargin = dp(3);

        content.addView(courseCode, codeParams);

        // Faculty

        TextView faculty = new TextView(this);

        faculty.setText(
                "Faculty: " +
                        (entry.getFacultyName() == null
                                ? "Not assigned"
                                : entry.getFacultyName())
        );

        faculty.setTextSize(12);
        faculty.setTextColor(Color.rgb(83, 100, 123));

        LinearLayout.LayoutParams facultyParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        facultyParams.topMargin = dp(9);

        content.addView(faculty, facultyParams);

        // Time and room

        TextView timing = new TextView(this);

        String start = formatTime(entry.getStartTime());
        String end = formatTime(entry.getEndTime());

        String room = entry.getRoom() == null
                || entry.getRoom().trim().isEmpty()
                ? "Room not assigned"
                : entry.getRoom();

        timing.setText(
                start + " - " + end + "    •    " + room
        );

        timing.setTextSize(11);
        timing.setTextColor(Color.rgb(37, 99, 235));
        timing.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams timingParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        timingParams.topMargin = dp(8);

        content.addView(timing, timingParams);

        card.addView(content);

        return card;
    }

    private String formatTime(String time) {

        if (time == null || time.trim().isEmpty()) {
            return "--:--";
        }

        try {

            java.text.SimpleDateFormat input =
                    new java.text.SimpleDateFormat(
                            "HH:mm",
                            Locale.ENGLISH
                    );

            java.text.SimpleDateFormat output =
                    new java.text.SimpleDateFormat(
                            "hh:mm a",
                            Locale.ENGLISH
                    );

            return output.format(input.parse(time));

        } catch (Exception e) {

            return time;
        }
    }

    private GradientDrawable createRoundedBackground(
            int color,
            int radius
    ) {

        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(radius);

        return drawable;
    }

    private int dp(int value) {

        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    // ==========================================
    // SORTING
    // ==========================================

    private int getDayOrder(String day) {

        if (day == null) {
            return Integer.MAX_VALUE;
        }

        for (int i = 0; i < days.length; i++) {

            if (days[i].equalsIgnoreCase(day)) {
                return i;
            }
        }

        return Integer.MAX_VALUE;
    }

    private int compareStartTimes(String time1, String time2) {

        if (time1 == null) {
            return time2 == null ? 0 : 1;
        }

        if (time2 == null) {
            return -1;
        }

        return time1.compareTo(time2);
    }

    // ==========================================
    // DELETE SCHEDULE
    // ==========================================

    private void showDeleteConfirmation(TimetableEntry entry) {

        new AlertDialog.Builder(this)
                .setTitle("Delete Class Schedule")
                .setMessage(
                        "Are you sure you want to delete the schedule for "
                                + entry.getCourseName() + "?"
                )
                .setPositiveButton("Delete", (dialog, which) -> {

                    deleteTimetableEntry(entry);

                })
                .setNegativeButton("Cancel", (dialog, which) ->
                        dialog.dismiss())
                .show();
    }

    private void deleteTimetableEntry(TimetableEntry entry) {

        if (entry.getId() == null ||
                entry.getId().trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Invalid timetable entry.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        db.collection("timetable")
                .document(entry.getId())
                .delete()
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Class schedule deleted successfully.",
                            Toast.LENGTH_SHORT
                    ).show();

                })
                .addOnFailureListener(error -> {

                    Toast.makeText(
                            this,
                            "Deletion failed: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                });
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        if (timetableListener != null) {
            timetableListener.remove();
        }
    }
}
