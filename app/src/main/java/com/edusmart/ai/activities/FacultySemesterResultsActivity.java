
package com.edusmart.ai.activities;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class FacultySemesterResultsActivity extends AppCompatActivity {

    private MaterialAutoCompleteTextView actvTerm, actvCourse;
    private LinearLayout layoutStudents;
    private TextView tvStudentCount, tvEmpty;
    private ProgressBar progress;
    private MaterialButton btnSubmit;

    private FirebaseFirestore db;
    private String facultyUid;

    private final List<TermInfo> terms = new ArrayList<>();
    private final List<CourseInfo> courses = new ArrayList<>();
    private final List<StudentInfo> students = new ArrayList<>();

    private final Map<String, EditText> markInputs =
            new LinkedHashMap<>();

    private TermInfo selectedTerm;
    private CourseInfo selectedCourse;

    private boolean loadingStudents = false;
    private boolean saving = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_semester_results);

        db = FirebaseFirestore.getInstance();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }

        facultyUid = FirebaseAuth.getInstance()
                .getCurrentUser()
                .getUid();

        initializeViews();
        verifyFacultyAndLoad();
    }

    private void initializeViews() {

        actvTerm = findViewById(R.id.actvTerm);
        actvCourse = findViewById(R.id.actvCourse);

        layoutStudents = findViewById(R.id.layoutStudents);

        tvStudentCount = findViewById(R.id.tvStudentCount);
        tvEmpty = findViewById(R.id.tvEmpty);

        progress = findViewById(R.id.progressResults);
        btnSubmit = findViewById(R.id.btnSubmitResults);

        setupDropdown(actvTerm);
        setupDropdown(actvCourse);

        btnSubmit.setEnabled(false);
        btnSubmit.setOnClickListener(v -> submitResults());

        actvTerm.setOnItemClickListener((parent, view, position, id) -> {

            String selected = (String) parent.getItemAtPosition(position);

            selectedTerm = null;

            for (TermInfo term : terms) {
                String label = term.semesterName + " • " + term.session;

                if (label.equals(selected)) {
                    selectedTerm = term;
                    break;
                }
            }

            clearStudents();
            loadStudentsIfReady();
        });

        actvCourse.setOnItemClickListener((parent, view, position, id) -> {

            String selected = (String) parent.getItemAtPosition(position);

            selectedCourse = null;

            for (CourseInfo course : courses) {
                String label = course.name + " (" + course.code + ")";

                if (label.equals(selected)) {
                    selectedCourse = course;
                    break;
                }
            }

            clearStudents();
            loadStudentsIfReady();
        });
    }

    private void setupDropdown(MaterialAutoCompleteTextView dropdown) {

        dropdown.setInputType(InputType.TYPE_NULL);
        dropdown.setThreshold(0);
        dropdown.setFocusable(true);
        dropdown.setFocusableInTouchMode(true);
        dropdown.setClickable(true);

        dropdown.setOnClickListener(v -> {
            if (dropdown.getAdapter() != null
                    && dropdown.getAdapter().getCount() > 0) {
                dropdown.showDropDown();
            }
        });

        dropdown.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && dropdown.getAdapter() != null
                    && dropdown.getAdapter().getCount() > 0) {
                dropdown.post(dropdown::showDropDown);
            }
        });
    }

    // ==========================================
    // FACULTY VERIFICATION
    // ==========================================

    private void verifyFacultyAndLoad() {

        showLoading(true);

        db.collection("users")
                .document(facultyUid)
                .get()
                .addOnSuccessListener(user -> {

                    String role = user.getString("role");
                    String status = user.getString("status");

                    if (!"faculty".equals(role)
                            || !"approved".equals(status)) {

                        showLoading(false);
                        toast("Approved faculty access is required.");
                        finish();
                        return;
                    }

                    loadActiveTerms();
                    loadFacultyCourses();
                })
                .addOnFailureListener(e -> {

                    showLoading(false);
                    toast("Unable to verify faculty: " + e.getMessage());
                });
    }

    // ==========================================
    // LOAD ACTIVE ACADEMIC TERMS
    // ==========================================

    private void loadActiveTerms() {

        db.collection("academic_terms")
                .whereEqualTo("status", "active")
                .get()
                .addOnSuccessListener(snapshot -> {

                    terms.clear();

                    List<String> labels = new ArrayList<>();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {

                        Long number = doc.getLong("semesterNumber");

                        String name = doc.getString("semesterName");
                        String session = doc.getString("academicSession");

                        if (number == null || session == null) {
                            continue;
                        }

                        TermInfo term = new TermInfo(
                                doc.getId(),
                                number.intValue(),
                                name == null
                                        ? "Semester " + number
                                        : name,
                                session
                        );

                        terms.add(term);

                        labels.add(
                                term.semesterName + " • " + term.session
                        );
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_dropdown_item_1line,
                            labels
                    );

                    actvTerm.setAdapter(adapter);
                    actvTerm.setText("", false);

                    if (terms.isEmpty()) {
                        actvTerm.setHint("No active academic terms");
                    }

                    showLoading(false);
                })
                .addOnFailureListener(e -> {

                    showLoading(false);
                    toast("Could not load academic terms: " + e.getMessage());
                });
    }

    // ==========================================
    // LOAD FACULTY ASSIGNED COURSES
    // ==========================================

    private void loadFacultyCourses() {

        db.collection("timetable")
                .whereEqualTo("facultyId", facultyUid)
                .get()
                .addOnSuccessListener(snapshot -> {

                    courses.clear();

                    Map<String, CourseInfo> unique =
                            new LinkedHashMap<>();

                    List<String> labels = new ArrayList<>();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {

                        String courseId = doc.getString("courseId");

                        if (courseId == null
                                || courseId.trim().isEmpty()) {
                            continue;
                        }

                        String name = doc.getString("courseName");
                        String code = doc.getString("courseCode");
                        String department = doc.getString("department");

                        unique.putIfAbsent(
                                courseId,
                                new CourseInfo(
                                        courseId,
                                        doc.getId(),
                                        name == null ? "Unnamed Course" : name,
                                        code == null ? "" : code,
                                        department == null ? "" : department
                                )
                        );
                    }

                    courses.addAll(unique.values());

                    for (CourseInfo course : courses) {
                        labels.add(course.name + " (" + course.code + ")");
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(
                            this,
                            android.R.layout.simple_dropdown_item_1line,
                            labels
                    );

                    actvCourse.setAdapter(adapter);
                    actvCourse.setText("", false);

                    if (courses.isEmpty()) {
                        actvCourse.setHint("No assigned courses found");
                    }
                })
                .addOnFailureListener(e ->
                        toast("Could not load assigned courses: " + e.getMessage())
                );
    }

    // ==========================================
    // CLEAR STUDENT UI
    // ==========================================

    private void clearStudents() {

        layoutStudents.removeAllViews();

        markInputs.clear();
        students.clear();

        tvStudentCount.setText("0 approved students");
        tvEmpty.setText("Select a term and course.");
        tvEmpty.setVisibility(View.VISIBLE);

        btnSubmit.setEnabled(false);
        btnSubmit.setText("Submit Results for Review");
    }

    // ==========================================
    // LOAD APPROVED ENROLLED STUDENTS
    // ==========================================

    private void loadStudentsIfReady() {

        if (selectedTerm == null
                || selectedCourse == null
                || loadingStudents
                || saving) {
            return;
        }

        loadingStudents = true;
        showLoading(true);
        clearStudents();

        db.collection("enrollments")
                .whereEqualTo("courseId", selectedCourse.id)
                .whereEqualTo("status", "approved")
                .whereEqualTo("department", selectedCourse.department)
                .get()
                .addOnSuccessListener(snapshot -> {

                    loadingStudents = false;
                    students.clear();

                    Set<String> seenRegistrationNumbers = new HashSet<>();

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {

                        String registrationNumber =
                                doc.getString("studentId");

                        if (registrationNumber == null
                                || registrationNumber.trim().isEmpty()) {
                            continue;
                        }

                        if (!seenRegistrationNumbers.add(registrationNumber)) {
                            continue;
                        }

                        String studentName = doc.getString("studentName");

                        students.add(
                                new StudentInfo(
                                        doc.getId(),
                                        registrationNumber,
                                        studentName == null
                                                || studentName.trim().isEmpty()
                                                ? "Student"
                                                : studentName
                                )
                        );
                    }

                    tvStudentCount.setText(
                            students.size() + " approved students"
                    );

                    showLoading(false);

                    if (students.isEmpty()) {

                        tvEmpty.setText(
                                "No approved students are enrolled in this course."
                        );

                        tvEmpty.setVisibility(View.VISIBLE);
                        return;
                    }

                    tvEmpty.setVisibility(View.GONE);
                    renderStudents();

                    btnSubmit.setEnabled(true);
                })
                .addOnFailureListener(e -> {

                    loadingStudents = false;
                    showLoading(false);

                    tvEmpty.setText("Unable to load students.");
                    tvEmpty.setVisibility(View.VISIBLE);

                    toast("Student loading failed: " + e.getMessage());
                });
    }

    // ==========================================
    // RENDER STUDENT MARK INPUTS
    // ==========================================

    private void renderStudents() {

        layoutStudents.removeAllViews();
        markInputs.clear();

        for (int i = 0; i < students.size(); i++) {

            StudentInfo student = students.get(i);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);

            card.setPadding(dp(16), dp(12), dp(16), dp(12));

            card.setBackgroundResource(R.drawable.bg_result_student);

            TextView name = new TextView(this);
            name.setText((i + 1) + ". " + student.name);
            name.setTextSize(15);
            name.setTextColor(0xFF172B4D);
            name.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView id = new TextView(this);
            id.setText("Registration No: " + student.registrationNumber);
            id.setTextSize(12);
            id.setTextColor(0xFF667085);

            EditText marks = new EditText(this);
            marks.setSingleLine(true);

            marks.setInputType(
                    InputType.TYPE_CLASS_NUMBER
                            | InputType.TYPE_NUMBER_FLAG_DECIMAL
            );

            marks.setHint("Enter final marks (0–100)");
            marks.setTextSize(15);
            marks.setTextColor(0xFF172B4D);
            marks.setHintTextColor(0xFF98A2B3);
            marks.setBackgroundResource(R.drawable.bg_result_input);

            marks.setEnabled(true);
            marks.setFocusable(true);
            marks.setFocusableInTouchMode(true);
            marks.setCursorVisible(true);
            marks.setSelectAllOnFocus(false);

            marks.setPadding(dp(12), 0, dp(12), 0);

            LinearLayout.LayoutParams inputParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(48)
                    );

            inputParams.topMargin = dp(10);

            card.addView(name);
            card.addView(id);
            card.addView(marks, inputParams);

            LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            cardParams.bottomMargin = dp(10);

            layoutStudents.addView(card, cardParams);

            markInputs.put(student.registrationNumber, marks);
        }
    }

    // ==========================================
    // SUBMIT SEMESTER RESULTS
    // ==========================================

    private void submitResults() {

        if (saving
                || loadingStudents
                || selectedTerm == null
                || selectedCourse == null
                || students.isEmpty()) {

            toast("Select an academic term and course first.");
            return;
        }

        final TermInfo term = selectedTerm;
        final CourseInfo course = selectedCourse;

        final List<StudentInfo> studentCopy =
                new ArrayList<>(students);

        final List<Map<String, Object>> records =
                new ArrayList<>();

        for (StudentInfo student : studentCopy) {

            EditText input = markInputs.get(student.registrationNumber);

            String raw = input == null
                    ? ""
                    : input.getText().toString().trim();

            if (raw.isEmpty()) {

                if (input != null) {
                    input.setError("Required");
                }

                toast("Enter marks for every student.");
                return;
            }

            double marks;

            try {
                marks = Double.parseDouble(raw);
            } catch (NumberFormatException e) {

                input.setError("Invalid marks");
                return;
            }

            if (Double.isNaN(marks)
                    || Double.isInfinite(marks)
                    || marks < 0
                    || marks > 100) {

                input.setError("Marks must be between 0 and 100");
                return;
            }

            Grade grade = calculateGrade(marks);

            Map<String, Object> data = new HashMap<>();

            data.put("studentId", student.registrationNumber);
            data.put("enrollmentId", student.enrollmentId);
            data.put("studentName", student.name);

            data.put("facultyId", facultyUid);

            data.put("courseId", course.id);
            data.put("timetableId", course.timetableId);

            data.put("courseName", course.name);
            data.put("courseCode", course.code);
            data.put("department", course.department);

            data.put("termId", term.id);
            data.put("semesterNumber", term.semesterNumber);
            data.put("semesterName", term.semesterName);
            data.put("academicSession", term.session);

            data.put("marksObtained", marks);
            data.put("totalMarks", 100);

            data.put("letterGrade", grade.letter);
            data.put("gradePoints", grade.points);

            data.put("status", "pending_review");
            data.put("submittedAt", FieldValue.serverTimestamp());

            records.add(data);
        }

        saving = true;
        btnSubmit.setEnabled(false);
        btnSubmit.setText("Submitting...");

        List<DocumentReference> refs = new ArrayList<>();

        for (StudentInfo student : studentCopy) {

            String documentId =
                    term.id + "_" + course.id + "_"
                            + student.registrationNumber;

            refs.add(
                    db.collection("semester_results")
                            .document(documentId)
            );
        }

        db.runTransaction(
                (Transaction.Function<Void>) transaction -> {

                    List<DocumentSnapshot> existingResults =
                            new ArrayList<>();

                    for (DocumentReference ref : refs) {
                        existingResults.add(transaction.get(ref));
                    }

                    for (int i = 0; i < existingResults.size(); i++) {

                        DocumentSnapshot existing = existingResults.get(i);

                        if (existing.exists()) {

                            String status = existing.getString("status");

                            if (!"rejected".equals(status)) {

                                throw new IllegalStateException(
                                        "Result already exists for "
                                                + studentCopy.get(i).name
                                                + ". Only rejected results can be resubmitted."
                                );
                            }
                        }
                    }

                    for (int i = 0; i < refs.size(); i++) {
                        transaction.set(refs.get(i), records.get(i));
                    }

                    return null;
                }
        ).addOnSuccessListener(unused -> {

            saving = false;

            btnSubmit.setText("Submitted for Review");
            btnSubmit.setEnabled(false);

            toast("Results submitted successfully for admin review.");

        }).addOnFailureListener(e -> {

            saving = false;

            btnSubmit.setEnabled(true);
            btnSubmit.setText("Submit Results for Review");

            toast("Submission failed: " + e.getMessage());
        });
    }

    // ==========================================
    // GRADING SCALE
    // ==========================================

    private Grade calculateGrade(double marks) {

        if (marks >= 85) return new Grade("A", 4.00);
        if (marks >= 80) return new Grade("A-", 3.70);
        if (marks >= 75) return new Grade("B+", 3.30);
        if (marks >= 70) return new Grade("B", 3.00);
        if (marks >= 65) return new Grade("B-", 2.70);
        if (marks >= 61) return new Grade("C+", 2.30);
        if (marks >= 58) return new Grade("C", 2.00);
        if (marks >= 50) return new Grade("D", 1.00);

        return new Grade("F", 0.00);
    }

    // ==========================================
    // UTILITIES
    // ==========================================

    private void showLoading(boolean value) {
        progress.setVisibility(value ? View.VISIBLE : View.GONE);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private int dp(int value) {
        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    // ==========================================
    // DATA CLASSES
    // ==========================================

    private static class TermInfo {

        String id;
        String semesterName;
        String session;
        int semesterNumber;

        TermInfo(
                String id,
                int semesterNumber,
                String semesterName,
                String session
        ) {
            this.id = id;
            this.semesterNumber = semesterNumber;
            this.semesterName = semesterName;
            this.session = session;
        }
    }

    private static class CourseInfo {

        String id;
        String timetableId;
        String name;
        String code;
        String department;

        CourseInfo(
                String id,
                String timetableId,
                String name,
                String code,
                String department
        ) {
            this.id = id;
            this.timetableId = timetableId;
            this.name = name;
            this.code = code;
            this.department = department;
        }
    }

    private static class StudentInfo {

        String enrollmentId;
        String registrationNumber;
        String name;

        StudentInfo(
                String enrollmentId,
                String registrationNumber,
                String name
        ) {
            this.enrollmentId = enrollmentId;
            this.registrationNumber = registrationNumber;
            this.name = name;
        }
    }

    private static class Grade {

        String letter;
        double points;

        Grade(String letter, double points) {
            this.letter = letter;
            this.points = points;
        }
    }
}
