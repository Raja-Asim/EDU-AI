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

        LinearLayoutManager layoutManager =
                new LinearLayoutManager(requireContext());

        rvFacultyCourses.setLayoutManager(layoutManager);
        rvFacultyCourses.setAdapter(adapter);

        // The NestedScrollView handles scrolling for the complete page.
        rvFacultyCourses.setNestedScrollingEnabled(false);
        rvFacultyCourses.setHasFixedSize(false);
        rvFacultyCourses.setItemAnimator(null);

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

                    if (!isAdded() || getView() == null) {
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

                    String searchText = "";

                    if (etCourseSearch.getText() != null) {
                        searchText = etCourseSearch.getText().toString();
                    }

                    filterCourses(searchText);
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

        if (adapter == null || tvCourseResults == null) {
            return;
        }

        List<DocumentSnapshot> filteredCourses = new ArrayList<>();

        String searchText = query.trim().toLowerCase();

        for (DocumentSnapshot document : allCourses) {

            String courseName = document.getString("courseName");
            String courseCode = document.getString("courseCode");

            if (courseName == null) {
                courseName = "";
            }

            if (courseCode == null) {
                courseCode = "";
            }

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

        if (timetableListener != null) {
            timetableListener.remove();
            timetableListener = null;
        }

        allCourses.clear();

        rvFacultyCourses = null;
        tvTotalCourses = null;
        tvCourseResults = null;
        etCourseSearch = null;
        cardEmptyCourses = null;
        adapter = null;

        super.onDestroyView();
    }
}