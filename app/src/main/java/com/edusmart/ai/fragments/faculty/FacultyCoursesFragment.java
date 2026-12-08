package com.edusmart.ai.fragments.faculty;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

public class FacultyCoursesFragment extends Fragment {

    private TextView tvTotalCourses, tvCourseResults;
    private TextInputEditText etCourseSearch;
    private MaterialCardView cardEmptyCourses;
    private RecyclerView rvFacultyCourses;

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

        showEmptyState();

        return view;
    }

    private void showEmptyState() {
        tvTotalCourses.setText("0");
        tvCourseResults.setText("0 courses");

        cardEmptyCourses.setVisibility(View.VISIBLE);
        rvFacultyCourses.setVisibility(View.GONE);
    }
}
