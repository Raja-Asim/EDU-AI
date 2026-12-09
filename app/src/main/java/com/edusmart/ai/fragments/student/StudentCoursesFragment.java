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
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentCoursesFragment extends Fragment {

    private TextView tvStudentCourseTotal;
    private TextView tvStudentCourseResults;
    private EditText etStudentCourseSearch;
    private CardView cardStudentCoursesEmpty;
    private RecyclerView rvStudentCourses;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private StudentCourseAdapter adapter;

    private final List<DocumentSnapshot> allCourses =
            new ArrayList<>();

    private final List<DocumentSnapshot> filteredCourses =
            new ArrayList<>();

    private ListenerRegistration courseListener;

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

        setupSearch();
        loadStudentDepartment();

        return view;
    }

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
    // LOAD STUDENT DEPARTMENT
    // ==========================================

    private void loadStudentDepartment() {

        if (auth.getCurrentUser() == null) {
            showEmptyState();

            Toast.makeText(
                    requireContext(),
                    "Please log in again.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded()) return;

                    if (!document.exists()) {
                        showEmptyState();

                        Toast.makeText(
                                requireContext(),
                                "Student profile not found.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    String department =
                            document.getString("department");

                    if (department == null ||
                            department.trim().isEmpty()) {

                        showEmptyState();

                        Toast.makeText(
                                requireContext(),
                                "Your department is not set in your profile.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    loadDepartmentCourses(department.trim());
                })
                .addOnFailureListener(error -> {

                    if (!isAdded()) return;

                    showEmptyState();

                    Toast.makeText(
                            requireContext(),
                            "Unable to load student profile: "
                                    + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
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

                        Toast.makeText(
                                requireContext(),
                                "Unable to load courses: "
                                        + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    allCourses.clear();

                    if (snapshot != null) {
                        allCourses.addAll(
                                snapshot.getDocuments()
                        );
                    }

                    filterCourses(
                            etStudentCourseSearch
                                    .getText()
                                    .toString()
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

            String courseName =
                    course.getString("courseName");

            String courseCode =
                    course.getString("courseCode");

            String department =
                    course.getString("department");

            boolean matches = search.isEmpty()
                    || (courseName != null &&
                    courseName.toLowerCase(Locale.ROOT)
                            .contains(search))
                    || (courseCode != null &&
                    courseCode.toLowerCase(Locale.ROOT)
                            .contains(search))
                    || (department != null &&
                    department.toLowerCase(Locale.ROOT)
                            .contains(search));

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

    // ==========================================
    // CLEANUP
    // ==========================================

    @Override
    public void onDestroyView() {

        if (courseListener != null) {
            courseListener.remove();
            courseListener = null;
        }

        super.onDestroyView();
    }
}
