package com.edusmart.ai.fragments.student;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.StudentCourseAdapter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StudentCoursesFragment extends Fragment {

    private TextView tvStudentCourseTotal;
    private TextView tvStudentCourseResults;
    private EditText etStudentCourseSearch;
    private CardView cardStudentCoursesEmpty;
    private RecyclerView rvStudentCourses;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private StudentCourseAdapter adapter;

    private String studentId;
    private String studentName;
    private String studentDepartment;

    private final List<DocumentSnapshot> allCourses =
            new ArrayList<>();

    private final List<DocumentSnapshot> filteredCourses =
            new ArrayList<>();

    private final Map<String, String> enrollmentStatuses =
            new HashMap<>();

    private ListenerRegistration courseListener;
    private ListenerRegistration enrollmentListener;

    public StudentCoursesFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_student_courses,
                container,
                false
        );

        initializeViews(view);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        rvStudentCourses.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        adapter = new StudentCourseAdapter(filteredCourses);
        rvStudentCourses.setAdapter(adapter);

        adapter.setOnEnrollClickListener(this::requestEnrollment);

        setupSearch();
        loadStudentDepartment();

        return view;
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews(View view) {

        tvStudentCourseTotal =
                view.findViewById(R.id.tvStudentCourseTotal);

        tvStudentCourseResults =
                view.findViewById(R.id.tvStudentCourseResults);

        etStudentCourseSearch =
                view.findViewById(R.id.etStudentCourseSearch);

        cardStudentCoursesEmpty =
                view.findViewById(R.id.cardStudentCoursesEmpty);

        rvStudentCourses =
                view.findViewById(R.id.rvStudentCourses);
    }

    // ==========================================
    // LOAD STUDENT PROFILE
    // ==========================================

    private void loadStudentDepartment() {

        if (auth.getCurrentUser() == null) {
            showEmptyState();
            showMessage("Please log in again.");
            return;
        }

        studentId = auth.getCurrentUser().getUid();

        db.collection("users")
                .document(studentId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded()) return;

                    if (!document.exists()) {
                        showEmptyState();
                        showMessage("Student profile not found.");
                        return;
                    }

                    studentName = document.getString("fullName");
                    studentDepartment =
                            document.getString("department");

                    if (studentName == null ||
                            studentName.trim().isEmpty()) {
                        studentName = "Student";
                    }

                    if (studentDepartment == null ||
                            studentDepartment.trim().isEmpty()) {

                        showEmptyState();

                        showMessage(
                                "Your department is not set in your profile."
                        );

                        return;
                    }

                    studentDepartment = studentDepartment.trim();

                    loadEnrollmentStatuses();
                    loadDepartmentCourses(studentDepartment);
                })
                .addOnFailureListener(error -> {

                    if (!isAdded()) return;

                    showEmptyState();

                    showMessage(
                            "Unable to load student profile: "
                                    + error.getMessage()
                    );
                });
    }

    // ==========================================
    // LOAD ENROLLMENT REQUESTS
    // ==========================================

    private void loadEnrollmentStatuses() {

        if (enrollmentListener != null) {
            enrollmentListener.remove();
        }

        enrollmentListener = db.collection("enrollments")
                .whereEqualTo("studentId", studentId)
                .addSnapshotListener((snapshot, error) -> {

                    if (!isAdded()) return;

                    if (error != null) {
                        showMessage(
                                "Unable to load enrollment records: "
                                        + error.getMessage()
                        );
                        return;
                    }

                    enrollmentStatuses.clear();

                    if (snapshot != null) {

                        for (DocumentSnapshot enrollment :
                                snapshot.getDocuments()) {

                            String courseId =
                                    enrollment.getString("courseId");

                            String status =
                                    enrollment.getString("status");

                            if (courseId != null && status != null) {

                                enrollmentStatuses.put(
                                        courseId,
                                        status.toLowerCase(Locale.ROOT)
                                );
                            }
                        }
                    }

                    if (adapter != null) {
                        adapter.setEnrollmentStatuses(
                                enrollmentStatuses
                        );
                    }
                });
    }

    // ==========================================
    // LOAD ACTIVE DEPARTMENT COURSES
    // ==========================================

    private void loadDepartmentCourses(String department) {

        if (courseListener != null) {
            courseListener.remove();
        }

        courseListener = db.collection("courses")
                .whereEqualTo("department", department)
                .whereEqualTo("status", "Active")
                .addSnapshotListener((snapshot, error) -> {

                    if (!isAdded()) return;

                    if (error != null) {

                        showEmptyState();

                        showMessage(
                                "Unable to load courses: "
                                        + error.getMessage()
                        );

                        return;
                    }

                    allCourses.clear();

                    if (snapshot != null) {
                        allCourses.addAll(snapshot.getDocuments());
                    }

                    filterCourses(
                            etStudentCourseSearch.getText().toString()
                    );
                });
    }

    // ==========================================
    // SUBMIT ENROLLMENT REQUEST
    // ==========================================

    private void requestEnrollment(DocumentSnapshot course) {

        if (studentId == null ||
                studentName == null ||
                studentDepartment == null ||
                course == null) {

            showMessage("Student information is not available.");
            return;
        }

        String courseId = course.getId();
        String courseName = course.getString("courseName");
        String courseCode = course.getString("courseCode");
        String courseDepartment = course.getString("department");

        String existingStatus = enrollmentStatuses.get(courseId);

        // Prevent duplicate or unnecessary requests.
        if (existingStatus != null &&
                !existingStatus.equalsIgnoreCase("rejected")) {
            return;
        }

        if (courseName == null ||
                courseCode == null ||
                !studentDepartment.equals(courseDepartment)) {

            showMessage(
                    "You can only enroll in courses from your department."
            );
            return;
        }

        adapter.setCourseProcessing(courseId, true);

        String enrollmentId = studentId + "_" + courseId;

        DocumentReference enrollmentRef = db.collection("enrollments")
                .document(enrollmentId);

        enrollmentRef.get()
                .addOnSuccessListener(document -> {

                    if (!isAdded()) return;

                    if (document.exists()) {

                        String status = document.getString("status");

                        if ("pending".equalsIgnoreCase(status)) {

                            adapter.setCourseProcessing(courseId, false);

                            showMessage(
                                    "Your enrollment request is already pending."
                            );
                            return;
                        }

                        if ("approved".equalsIgnoreCase(status)) {

                            adapter.setCourseProcessing(courseId, false);

                            showMessage(
                                    "You are already enrolled in this course."
                            );
                            return;
                        }

                        if ("rejected".equalsIgnoreCase(status)) {

                            enrollmentRef.update(
                                            "status", "pending",
                                            "enrolledAt",
                                            FieldValue.serverTimestamp()
                                    )
                                    .addOnSuccessListener(unused -> {

                                        if (!isAdded()) return;

                                        adapter.setCourseProcessing(
                                                courseId,
                                                false
                                        );

                                        showMessage(
                                                "Your enrollment request has been submitted again."
                                        );
                                    })
                                    .addOnFailureListener(e -> {

                                        if (!isAdded()) return;

                                        adapter.setCourseProcessing(
                                                courseId,
                                                false
                                        );

                                        showMessage(
                                                "Could not submit request: "
                                                        + e.getMessage()
                                        );
                                    });

                            return;
                        }
                    }

                    // Create a new enrollment request.

                    Map<String, Object> enrollmentData =
                            new HashMap<>();

                    enrollmentData.put("studentId", studentId);
                    enrollmentData.put("studentName", studentName);
                    enrollmentData.put("courseId", courseId);
                    enrollmentData.put("courseName", courseName);
                    enrollmentData.put("courseCode", courseCode);
                    enrollmentData.put("department", studentDepartment);
                    enrollmentData.put("status", "pending");
                    enrollmentData.put(
                            "enrolledAt",
                            FieldValue.serverTimestamp()
                    );

                    enrollmentRef.set(enrollmentData)
                            .addOnSuccessListener(unused -> {

                                if (!isAdded()) return;

                                adapter.setCourseProcessing(
                                        courseId,
                                        false
                                );

                                showMessage(
                                        "Enrollment request submitted successfully."
                                );
                            })
                            .addOnFailureListener(e -> {

                                if (!isAdded()) return;

                                adapter.setCourseProcessing(
                                        courseId,
                                        false
                                );

                                showMessage(
                                        "Could not submit request: "
                                                + e.getMessage()
                                );
                            });
                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) return;

                    adapter.setCourseProcessing(courseId, false);

                    showMessage(
                            "Could not check enrollment: "
                                    + e.getMessage()
                    );
                });
    }

    // ==========================================
    // COURSE SEARCH
    // ==========================================

    private void setupSearch() {

        etStudentCourseSearch.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        filterCourses(s.toString());
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );
    }

    private void filterCourses(String query) {

        filteredCourses.clear();

        String search = query
                .trim()
                .toLowerCase(Locale.ROOT);

        for (DocumentSnapshot course : allCourses) {

            String courseName = course.getString("courseName");
            String courseCode = course.getString("courseCode");
            String department = course.getString("department");

            boolean matches = search.isEmpty()
                    || (courseName != null &&
                    courseName.toLowerCase(Locale.ROOT).contains(search))
                    || (courseCode != null &&
                    courseCode.toLowerCase(Locale.ROOT).contains(search))
                    || (department != null &&
                    department.toLowerCase(Locale.ROOT).contains(search));

            if (matches) {
                filteredCourses.add(course);
            }
        }

        adapter.notifyDataSetChanged();

        updateCourseUI();
    }

    // ==========================================
    // UPDATE COURSE SCREEN
    // ==========================================

    private void updateCourseUI() {

        tvStudentCourseTotal.setText(
                String.valueOf(allCourses.size())
        );

        tvStudentCourseResults.setText(
                filteredCourses.size() + " courses found"
        );

        boolean hasCourses = !filteredCourses.isEmpty();

        cardStudentCoursesEmpty.setVisibility(
                hasCourses ? View.GONE : View.VISIBLE
        );

        rvStudentCourses.setVisibility(
                hasCourses ? View.VISIBLE : View.GONE
        );
    }

    // ==========================================
    // EMPTY STATE
    // ==========================================

    private void showEmptyState() {

        allCourses.clear();
        filteredCourses.clear();

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        if (tvStudentCourseTotal != null) {
            tvStudentCourseTotal.setText("0");
        }

        if (tvStudentCourseResults != null) {
            tvStudentCourseResults.setText("0 courses found");
        }

        if (cardStudentCoursesEmpty != null) {
            cardStudentCoursesEmpty.setVisibility(View.VISIBLE);
        }

        if (rvStudentCourses != null) {
            rvStudentCourses.setVisibility(View.GONE);
        }
    }

    private void showMessage(String message) {

        if (isAdded()) {
            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    @Override
    public void onDestroyView() {

        if (courseListener != null) {
            courseListener.remove();
            courseListener = null;
        }

        if (enrollmentListener != null) {
            enrollmentListener.remove();
            enrollmentListener = null;
        }

        super.onDestroyView();
    }
}
