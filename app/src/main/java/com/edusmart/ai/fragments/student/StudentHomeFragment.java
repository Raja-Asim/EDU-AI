package com.edusmart.ai.fragments.student;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.edusmart.ai.R;

public class StudentHomeFragment extends Fragment {

    private TextView tvStudentWelcomeName;
    private TextView tvStudentDepartment;

    public StudentHomeFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_student_home,
                container,
                false
        );

        tvStudentWelcomeName =
                view.findViewById(R.id.tvStudentWelcomeName);

        tvStudentDepartment =
                view.findViewById(R.id.tvStudentDepartment);

        tvStudentWelcomeName.setText("Hello, Student!");
        tvStudentDepartment.setText("Computer Science");

        return view;
    }
}
