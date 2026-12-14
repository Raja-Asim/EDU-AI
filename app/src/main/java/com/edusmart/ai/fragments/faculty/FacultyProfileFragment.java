package com.edusmart.ai.fragments.faculty;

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


public class FacultyProfileFragment extends Fragment {

    private TextView tvFacultyProfileInitial;
    private TextView tvFacultyProfileName;
    private TextView tvFacultyProfileRole;

    private TextView tvProfileFullName;
    private TextView tvProfileEmail;
    private TextView tvProfileFacultyId;
    private TextView tvProfileDepartment;
    private TextView tvFacultyAccountStatus;

    private MaterialButton btnFacultyLogout;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    public FacultyProfileFragment() {
        // Required empty constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_faculty_profile,
                container,
                false
        );

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvFacultyProfileInitial =
                view.findViewById(R.id.tvFacultyProfileInitial);

        tvFacultyProfileName =
                view.findViewById(R.id.tvFacultyProfileName);

        tvFacultyProfileRole =
                view.findViewById(R.id.tvFacultyProfileRole);

        tvProfileFullName =
                view.findViewById(R.id.tvProfileFullName);

        tvProfileEmail =
                view.findViewById(R.id.tvProfileEmail);

        tvProfileFacultyId =
                view.findViewById(R.id.tvProfileFacultyId);

        tvProfileDepartment =
                view.findViewById(R.id.tvProfileDepartment);

        tvFacultyAccountStatus =
                view.findViewById(R.id.tvFacultyAccountStatus);

        btnFacultyLogout =
                view.findViewById(R.id.btnFacultyLogout);

        loadFacultyProfile();

        btnFacultyLogout.setOnClickListener(v -> logoutFaculty());

        return view;
    }

    private void loadFacultyProfile() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            return;
        }

        tvProfileEmail.setText(
                user.getEmail() != null
                        ? user.getEmail()
                        : "Not available"
        );

        db.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded() || !document.exists()) {
                        return;
                    }

                    String name = document.getString("fullName");
                    String email = document.getString("email");
                    String facultyId = document.getString("facultyId");
                    String department = document.getString("department");
                    String status = document.getString("status");

                    if (name == null || name.trim().isEmpty()) {
                        name = "Faculty Member";
                    }

                    tvFacultyProfileName.setText(name);
                    tvProfileFullName.setText(name);

                    tvFacultyProfileInitial.setText(
                            name.substring(0, 1).toUpperCase()
                    );

                    tvProfileEmail.setText(
                            email != null && !email.trim().isEmpty()
                                    ? email
                                    : user.getEmail() != null
                                    ? user.getEmail()
                                    : "Not available"
                    );

                    tvProfileFacultyId.setText(
                            facultyId != null && !facultyId.trim().isEmpty()
                                    ? facultyId
                                    : "Not available"
                    );

                    tvProfileDepartment.setText(
                            department != null && !department.trim().isEmpty()
                                    ? department
                                    : "Not available"
                    );

                    tvFacultyProfileRole.setText("Faculty Member");

                    tvFacultyAccountStatus.setText(
                            status != null
                                    ? status.toUpperCase()
                                    : "UNKNOWN"
                    );
                })
                .addOnFailureListener(e -> {

                    if (isAdded()) {
                        Toast.makeText(
                                requireContext(),
                                "Unable to load profile information",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void logoutFaculty() {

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
