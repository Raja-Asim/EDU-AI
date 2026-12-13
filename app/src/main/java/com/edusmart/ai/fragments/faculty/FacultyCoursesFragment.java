package com.edusmart.ai.fragments.faculty;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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

import com.edusmart.ai.adapters.FacultyCourseAdapter;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class FacultyCoursesFragment extends Fragment {

    private TextView tvTotalCourses, tvCourseResults;
    private TextInputEditText etCourseSearch;
    private MaterialCardView cardEmptyCourses;
    private RecyclerView rvFacultyCourses;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private FacultyCourseAdapter adapter;
    private ListenerRegistration timetableListener;

    private final List<DocumentSnapshot> allCourses = new ArrayList<>();

    public FacultyCoursesFragment() {
        // Required empty constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_faculty_courses,
                container,
                false
        );

        tvTotalCourses = view.findViewById(R.id.tvTotalCourses);
        tvCourseResults = view.findViewById(R.id.tvCourseResults);
        etCourseSearch = view.findViewById(R.id.etCourseSearch);
        cardEmptyCourses = view.findViewById(R.id.cardEmptyCourses);
        rvFacultyCourses = view.findViewById(R.id.rvFacultyCourses);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        adapter = new FacultyCourseAdapter();

        rvFacultyCourses.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        rvFacultyCourses.setAdapter(adapter);
        rvFacultyCourses.setNestedScrollingEnabled(false);

        setupSearch();
        loadFacultyCourses();

        return view;
    }

    private void loadFacultyCourses() {

        if (auth.getCurrentUser() == null) {
            showEmptyState();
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
                                "Unable to load courses: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    allCourses.clear();
                    allCourses.addAll(snapshot.getDocuments());

                    tvTotalCourses.setText(
                            String.valueOf(allCourses.size())
                    );

                    filterCourses(
                            etCourseSearch.getText() != null
                                    ? etCourseSearch.getText().toString()
                                    : ""
                    );
                });
    }

    private void setupSearch() {

        etCourseSearch.addTextChangedListener(new TextWatcher() {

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
        });
    }

    private void filterCourses(String query) {

        List<DocumentSnapshot> filteredCourses = new ArrayList<>();

        String searchText = query.trim().toLowerCase();

        for (DocumentSnapshot document : allCourses) {

            String courseName = document.getString("courseName");
            String courseCode = document.getString("courseCode");

            if (courseName == null) courseName = "";
            if (courseCode == null) courseCode = "";

            if (courseName.toLowerCase().contains(searchText)
                    || courseCode.toLowerCase().contains(searchText)) {

                filteredCourses.add(document);
            }
        }

        adapter.setCourses(filteredCourses);

        tvCourseResults.setText(
                filteredCourses.size()
                        + (filteredCourses.size() == 1
                        ? " course"
                        : " courses")
        );

        if (filteredCourses.isEmpty()) {

            cardEmptyCourses.setVisibility(View.VISIBLE);
            rvFacultyCourses.setVisibility(View.GONE);

        } else {

            cardEmptyCourses.setVisibility(View.GONE);
            rvFacultyCourses.setVisibility(View.VISIBLE);
        }
    }

    private void showEmptyState() {

        tvTotalCourses.setText("0");
        tvCourseResults.setText("0 courses");

        cardEmptyCourses.setVisibility(View.VISIBLE);
        rvFacultyCourses.setVisibility(View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (timetableListener != null) {
            timetableListener.remove();
            timetableListener = null;
        }

        allCourses.clear();
    }
}
