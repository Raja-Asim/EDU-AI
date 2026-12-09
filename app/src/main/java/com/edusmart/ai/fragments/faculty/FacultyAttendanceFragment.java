
package com.edusmart.ai.fragments.faculty;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.edusmart.ai.R;
import com.google.android.material.card.MaterialCardView;

public class FacultyAttendanceFragment extends Fragment {

    private TextView tvOverallAttendance;
    private TextView tvPresentCount;
    private TextView tvAbsentCount;

    private MaterialCardView cardTakeAttendance;
    private MaterialCardView cardAttendanceEmpty;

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

        tvOverallAttendance =
                view.findViewById(R.id.tvOverallAttendance);

        tvPresentCount =
                view.findViewById(R.id.tvPresentCount);

        tvAbsentCount =
                view.findViewById(R.id.tvAbsentCount);

        cardTakeAttendance =
                view.findViewById(R.id.cardTakeAttendance);

        cardAttendanceEmpty =
                view.findViewById(R.id.cardAttendanceEmpty);

        setupInitialState();
        setupClickListeners();

        return view;
    }

    private void setupInitialState() {

        tvOverallAttendance.setText("0%");
        tvPresentCount.setText("0");
        tvAbsentCount.setText("0");

        cardAttendanceEmpty.setVisibility(View.VISIBLE);
    }

    private void setupClickListeners() {

        cardTakeAttendance.setOnClickListener(v -> {

            if (!isAdded()) {
                return;
            }

            Toast.makeText(
                    requireContext(),
                    "Attendance management will be available soon.",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }
}
