package com.edusmart.ai.activities;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.edusmart.ai.models.Course;
import com.edusmart.ai.models.Faculty;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AddTimetableActivity extends AppCompatActivity {

    private Spinner spinnerCourse;
    private Spinner spinnerFaculty;
    private Spinner spinnerDay;

    private Button btnStartTime;
    private Button btnEndTime;
    private Button btnSaveTimetable;
    private Button btnCancelTimetable;

    private TextView tvStartTime;
    private TextView tvEndTime;

    private EditText etRoom;

    private FirebaseFirestore db;

    private final List<Course> courseList = new ArrayList<>();
    private final List<String> courseDepartments = new ArrayList<>();
    private final List<Faculty> facultyList = new ArrayList<>();

    private String startTime = "";
    private String endTime = "";
    // Edit Schedule Support
    private String timetableId = "";

    private String existingCourseId = "";
    private String existingFacultyId = "";
    private String existingDay = "";

    private boolean isEditMode = false;
    private boolean coursesLoaded = false;
    private boolean facultyLoaded = false;

    private final String[] days = {
            "Select Day",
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
        setContentView(R.layout.activity_add_timetable);

        db = FirebaseFirestore.getInstance();

        initializeViews();

        // Check whether this screen was opened for editing.
        if (getIntent().hasExtra("timetableId")) {

            isEditMode = true;

            timetableId = getIntent().getStringExtra("timetableId");

            existingCourseId = getIntent().getStringExtra("courseId");
            existingFacultyId = getIntent().getStringExtra("facultyId");
            existingDay = getIntent().getStringExtra("day");

            startTime = getIntent().getStringExtra("startTime");
            endTime = getIntent().getStringExtra("endTime");

            if (startTime == null) startTime = "";
            if (endTime == null) endTime = "";

            btnSaveTimetable.setText("Update Class Schedule");
        }

        setupDaySpinner();
        setupListeners();

        loadCourses();
        loadFaculty();
    }

    private void initializeViews() {

        spinnerCourse = findViewById(R.id.spinnerCourse);
        spinnerFaculty = findViewById(R.id.spinnerFaculty);
        spinnerDay = findViewById(R.id.spinnerDay);

        btnStartTime = findViewById(R.id.btnStartTime);
        btnEndTime = findViewById(R.id.btnEndTime);

        btnSaveTimetable = findViewById(R.id.btnSaveTimetable);
        btnCancelTimetable = findViewById(R.id.btnCancelTimetable);

        tvStartTime = findViewById(R.id.tvStartTime);
        tvEndTime = findViewById(R.id.tvEndTime);

        etRoom = findViewById(R.id.etRoom);
    }

    private void setupDaySpinner() {

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.spinner_selected_item,
                days
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerDay.setAdapter(adapter);
    }

    private void loadCourses() {

        db.collection("courses")
                .whereEqualTo("status", "Active")
                .get()
                .addOnSuccessListener(snapshot -> {

                    courseList.clear();
                    courseDepartments.clear();

                    List<String> courseNames = new ArrayList<>();
                    courseNames.add("Select Course");

                    for (com.google.firebase.firestore.DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        Course course = document.toObject(Course.class);

                        if (course != null) {

                            course.setId(document.getId());
                            courseList.add(course);

// Store the department corresponding to this course.
                            String department = document.getString("department");
                            courseDepartments.add(department != null ? department : "");

                            courseNames.add(
                                    course.getCourseCode() + " - "
                                            + course.getCourseName()
                            );
                        }
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            this,
                            R.layout.spinner_selected_item,
                            courseNames
                    );

                    adapter.setDropDownViewResource(
                            android.R.layout.simple_spinner_dropdown_item
                    );

                    spinnerCourse.setAdapter(adapter);
                    coursesLoaded = true;
                    populateExistingScheduleIfReady();

                    if (courseList.isEmpty()) {
                        Toast.makeText(
                                this,
                                "No active courses found.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Unable to load courses: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void loadFaculty() {

        db.collection("users")
                .whereEqualTo("role", "faculty")
                .whereEqualTo("status", "approved")
                .get()
                .addOnSuccessListener(snapshot -> {

                    facultyList.clear();

                    List<String> facultyNames = new ArrayList<>();
                    facultyNames.add("Select Faculty");

                    for (com.google.firebase.firestore.DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        Faculty faculty = document.toObject(Faculty.class);

                        if (faculty != null) {

                            faculty.setId(document.getId());
                            facultyList.add(faculty);

                            facultyNames.add(
                                    faculty.getFullName()
                                            + " (" + faculty.getFacultyId() + ")"
                            );
                        }
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            this,
                            R.layout.spinner_selected_item,
                            facultyNames
                    );

                    adapter.setDropDownViewResource(
                            android.R.layout.simple_spinner_dropdown_item
                    );

                    spinnerFaculty.setAdapter(adapter);

                    facultyLoaded = true;
                    populateExistingScheduleIfReady();

                    if (facultyList.isEmpty()) {
                        Toast.makeText(
                                this,
                                "No approved faculty members found.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Unable to load faculty: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void setupListeners() {

        btnStartTime.setOnClickListener(v -> showTimePicker(true));

        btnEndTime.setOnClickListener(v -> showTimePicker(false));

        btnSaveTimetable.setOnClickListener(v -> saveTimetable());

        btnCancelTimetable.setOnClickListener(v -> finish());
    }


    private void showTimePicker(boolean isStartTime) {

        Calendar calendar = Calendar.getInstance();

        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {

                    String selectedTime = String.format(
                            Locale.US,
                            "%02d:%02d",
                            hourOfDay,
                            minute
                    );

                    Calendar selectedCalendar = Calendar.getInstance();

                    selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedCalendar.set(Calendar.MINUTE, minute);

                    String displayTime = new SimpleDateFormat(
                            "hh:mm a",
                            Locale.getDefault()
                    ).format(selectedCalendar.getTime());

                    if (isStartTime) {

                        startTime = selectedTime;
                        tvStartTime.setText(displayTime);

                    } else {

                        endTime = selectedTime;
                        tvEndTime.setText(displayTime);
                    }
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                false
        );

        dialog.show();
    }

    private Calendar calendarWithTime(int hour, int minute) {

        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        return calendar;
    }

    private void saveTimetable() {

        int coursePosition = spinnerCourse.getSelectedItemPosition();
        int facultyPosition = spinnerFaculty.getSelectedItemPosition();
        int dayPosition = spinnerDay.getSelectedItemPosition();

        String room = etRoom.getText().toString().trim();

        if (coursePosition <= 0 || coursePosition > courseList.size()) {

            spinnerCourse.setPrompt("Select a course");

            Toast.makeText(
                    this,
                    "Please select a course.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (facultyPosition <= 0 || facultyPosition > facultyList.size()) {

            Toast.makeText(
                    this,
                    "Please select a faculty member.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (dayPosition <= 0) {

            Toast.makeText(
                    this,
                    "Please select a day.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (startTime.isEmpty() || endTime.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please select both class timings.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        int startMinutes = convertTimeToMinutes(startTime);
        int endMinutes = convertTimeToMinutes(endTime);

        if (endMinutes <= startMinutes) {

            Toast.makeText(
                    this,
                    "End time must be later than start time.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (room.isEmpty()) {

            etRoom.setError("Enter classroom or lab number");
            etRoom.requestFocus();

            return;
        }

        Course selectedCourse = courseList.get(coursePosition - 1);
        Faculty selectedFaculty = facultyList.get(facultyPosition - 1);
        String selectedDepartment =
                courseDepartments.get(coursePosition - 1);

        if (selectedDepartment.trim().isEmpty()) {
            Toast.makeText(
                    this,
                    "The selected course has no department assigned.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        Map<String, Object> timetable = new HashMap<>();

        timetable.put("courseId", selectedCourse.getId());
        timetable.put("courseName", selectedCourse.getCourseName());
        timetable.put("courseCode", selectedCourse.getCourseCode());
        timetable.put("department", selectedDepartment);

        timetable.put("facultyId", selectedFaculty.getId());
        timetable.put("facultyName", selectedFaculty.getFullName());

        timetable.put("day", days[dayPosition]);
        timetable.put("startTime", startTime);
        timetable.put("endTime", endTime);

        timetable.put("room", room);
        if (!isEditMode) {
            timetable.put("createdAt", FieldValue.serverTimestamp());
        }
        btnSaveTimetable.setEnabled(false);
        btnSaveTimetable.setText("Saving Schedule...");

        checkScheduleConflicts(
                selectedFaculty,
                days[dayPosition],
                startTime,
                endTime,
                room,
                timetable
        );
    }

    private void checkScheduleConflicts(
            Faculty selectedFaculty,
            String selectedDay,
            String newStartTime,
            String newEndTime,
            String newRoom,
            Map<String, Object> timetable
    ) {

        db.collection("timetable")
                .whereEqualTo("day", selectedDay)
                .get()
                .addOnSuccessListener(snapshot -> {

                    boolean facultyConflict = false;
                    boolean roomConflict = false;

                    int newStart = convertTimeToMinutes(newStartTime);
                    int newEnd = convertTimeToMinutes(newEndTime);

                    for (com.google.firebase.firestore.DocumentSnapshot document
                            : snapshot.getDocuments()) {
                        // Skip the current document when editing.
                        if (isEditMode && document.getId().equals(timetableId)) {
                            continue;
                        }

                        String existingFacultyId =
                                document.getString("facultyId");

                        String existingRoom =
                                document.getString("room");

                        String existingStartTime =
                                document.getString("startTime");

                        String existingEndTime =
                                document.getString("endTime");

                        if (existingStartTime == null
                                || existingEndTime == null) {
                            continue;
                        }

                        int existingStart;
                        int existingEnd;

                        try {
                            existingStart =
                                    convertTimeToMinutes(existingStartTime);

                            existingEnd =
                                    convertTimeToMinutes(existingEndTime);

                        } catch (Exception e) {
                            continue;
                        }

                        boolean overlaps =
                                newStart < existingEnd
                                        && newEnd > existingStart;

                        if (!overlaps) {
                            continue;
                        }

                        if (selectedFaculty.getId().equals(existingFacultyId)) {
                            facultyConflict = true;
                        }

                        if (existingRoom != null
                                && newRoom.trim().equalsIgnoreCase(
                                existingRoom.trim())) {
                            roomConflict = true;
                        }
                    }

                    if (facultyConflict || roomConflict) {

                        btnSaveTimetable.setEnabled(true);
                        btnSaveTimetable.setText(
                                isEditMode ? "Update Class Schedule" : "Save Class Schedule"
                        );

                        if (facultyConflict && roomConflict) {

                            Toast.makeText(
                                    this,
                                    "Conflict: Faculty member and classroom "
                                            + "are already occupied.",
                                    Toast.LENGTH_LONG
                            ).show();

                        } else if (facultyConflict) {

                            Toast.makeText(
                                    this,
                                    "Conflict: This faculty member "
                                            + "already has a class.",
                                    Toast.LENGTH_LONG
                            ).show();

                        } else {

                            Toast.makeText(
                                    this,
                                    "Conflict: This classroom is already "
                                            + "occupied.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }

                        return;
                    }

                    saveScheduleToFirestore(timetable);

                })
                .addOnFailureListener(e -> {

                    btnSaveTimetable.setEnabled(true);
                    btnSaveTimetable.setText("Save Class Schedule");

                    Toast.makeText(
                            this,
                            "Unable to check schedule conflicts: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void saveScheduleToFirestore(Map<String, Object> timetable) {

        btnSaveTimetable.setEnabled(false);

        if (isEditMode) {

            db.collection("timetable")
                    .document(timetableId)
                    .update(timetable)
                    .addOnSuccessListener(unused -> {

                        Toast.makeText(
                                this,
                                "Class schedule updated successfully!",
                                Toast.LENGTH_LONG
                        ).show();

                        finish();
                    })
                    .addOnFailureListener(e -> {

                        btnSaveTimetable.setEnabled(true);
                        btnSaveTimetable.setText("Update Class Schedule");

                        Toast.makeText(
                                this,
                                "Unable to update schedule: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });

        } else {

            db.collection("timetable")
                    .add(timetable)
                    .addOnSuccessListener(documentReference -> {

                        Toast.makeText(
                                this,
                                "Class schedule saved successfully!",
                                Toast.LENGTH_LONG
                        ).show();

                        finish();
                    })
                    .addOnFailureListener(e -> {

                        btnSaveTimetable.setEnabled(true);
                        btnSaveTimetable.setText("Save Class Schedule");

                        Toast.makeText(
                                this,
                                "Unable to save schedule: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    });
        }
    }


    private int convertTimeToMinutes(String time) {

        String[] parts = time.split(":");

        int hours = Integer.parseInt(parts[0]);
        int minutes = Integer.parseInt(parts[1]);

        return (hours * 60) + minutes;
    }

    private void populateExistingScheduleIfReady() {

        if (!isEditMode || !coursesLoaded || !facultyLoaded) {
            return;
        }

        // Select the existing course.
        for (int i = 0; i < courseList.size(); i++) {
            if (courseList.get(i).getId().equals(existingCourseId)) {
                spinnerCourse.setSelection(i + 1);
                break;
            }
        }

        // Select the existing faculty.
        for (int i = 0; i < facultyList.size(); i++) {
            if (facultyList.get(i).getId().equals(existingFacultyId)) {
                spinnerFaculty.setSelection(i + 1);
                break;
            }
        }

        // Select the existing day.
        for (int i = 0; i < days.length; i++) {
            if (days[i].equals(existingDay)) {
                spinnerDay.setSelection(i);
                break;
            }
        }

        // Restore the room.
        String room = getIntent().getStringExtra("room");
        if (room != null) {
            etRoom.setText(room);
        }

        // Restore the selected times.
        tvStartTime.setText(formatDisplayTime(startTime));
        tvEndTime.setText(formatDisplayTime(endTime));
    }

    private String formatDisplayTime(String time) {

        if (time == null || time.trim().isEmpty()) {
            return "Select Time";
        }

        try {
            SimpleDateFormat inputFormat =
                    new SimpleDateFormat("HH:mm", Locale.US);

            SimpleDateFormat outputFormat =
                    new SimpleDateFormat("hh:mm a", Locale.US);

            return outputFormat.format(inputFormat.parse(time));

        } catch (Exception e) {
            return time;
        }
    }
}
