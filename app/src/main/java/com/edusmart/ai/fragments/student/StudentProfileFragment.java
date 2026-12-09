package com.edusmart.ai.fragments.student;

import android.content.Intent;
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
import com.edusmart.ai.auth.LoginActivity;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class StudentProfileFragment extends Fragment {

    private TextView tvStudentProfileInitial;
    private TextView tvStudentProfileName;
    private TextView tvStudentProfileRole;
    private TextView tvStudentProfileFullName;
    private TextView tvStudentProfileEmail;
    private TextView tvStudentProfileStudentId;
    private TextView tvStudentProfileDepartment;
    private TextView tvStudentAccountStatus;

    private MaterialButton btnStudentLogout;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    public StudentProfileFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_student_profile,
                container,
                false
        );

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initializeViews(view);
        loadStudentProfile();

        btnStudentLogout.setOnClickListener(v -> logoutStudent());

        return view;
    }

    private void initializeViews(View view) {

        tvStudentProfileInitial =
                view.findViewById(R.id.tvStudentProfileInitial);

        tvStudentProfileName =
                view.findViewById(R.id.tvStudentProfileName);

        tvStudentProfileRole =
                view.findViewById(R.id.tvStudentProfileRole);

        tvStudentProfileFullName =
                view.findViewById(R.id.tvStudentProfileFullName);

        tvStudentProfileEmail =
                view.findViewById(R.id.tvStudentProfileEmail);

        tvStudentProfileStudentId =
                view.findViewById(R.id.tvStudentProfileStudentId);

        tvStudentProfileDepartment =
                view.findViewById(R.id.tvStudentProfileDepartment);

        tvStudentAccountStatus =
                view.findViewById(R.id.tvStudentAccountStatus);

        btnStudentLogout =
                view.findViewById(R.id.btnStudentLogout);
    }

    private void loadStudentProfile() {

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        String uid = currentUser.getUid();

        tvStudentProfileEmail.setText(
                currentUser.getEmail() != null
                        ? currentUser.getEmail()
                        : "Not available"
        );

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded()) return;

                    String fullName = document.getString("fullName");
                    String studentId = document.getString("studentId");
                    String department = document.getString("department");
                    String status = document.getString("status");

                    if (fullName == null || fullName.trim().isEmpty()) {
                        fullName = "Student";
                    }

                    tvStudentProfileName.setText(fullName);
                    tvStudentProfileFullName.setText(fullName);

                    tvStudentProfileInitial.setText(
                            fullName.substring(0, 1).toUpperCase()
                    );

                    tvStudentProfileRole.setText("Student");

                    tvStudentProfileStudentId.setText(
                            studentId != null && !studentId.isEmpty()
                                    ? studentId
                                    : "Not available"
                    );

                    tvStudentProfileDepartment.setText(
                            department != null && !department.isEmpty()
                                    ? department
                                    : "Not available"
                    );

                    tvStudentAccountStatus.setText(
                            status != null
                                    ? status.toUpperCase()
                                    : "UNKNOWN"
                    );
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(
                                requireContext(),
                                "Unable to load profile.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void logoutStudent() {

        auth.signOut();

        Intent intent = new Intent(
                requireActivity(),
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        requireActivity().finish();
    }
}