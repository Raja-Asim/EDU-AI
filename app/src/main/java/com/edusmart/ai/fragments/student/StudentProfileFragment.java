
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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.edusmart.ai.R;
import com.edusmart.ai.auth.LoginActivity;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class StudentProfileFragment extends Fragment {

    private TextView tvStudentProfileName;
    private TextView tvStudentProfileRole;
    private TextView tvStudentProfileFullName;
    private TextView tvStudentProfileEmail;
    private TextView tvStudentProfileStudentId;
    private TextView tvStudentProfileDepartment;
    private TextView tvStudentAccountStatus;

    private MaterialButton btnStudentLogout;
    private MaterialButton btnStudentRefreshProfile;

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

        btnStudentLogout.setOnClickListener(v -> confirmLogout());

        btnStudentRefreshProfile.setOnClickListener(
                v -> loadStudentProfile()
        );

        loadStudentProfile();

        return view;
    }

    private void initializeViews(View view) {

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

        btnStudentRefreshProfile =
                view.findViewById(R.id.btnStudentRefreshProfile);
    }

    // ==========================================
    // LOAD STUDENT PROFILE
    // ==========================================

    private void loadStudentProfile() {

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        setRefreshButtonEnabled(false);

        String email = currentUser.getEmail();

        tvStudentProfileEmail.setText(
                email != null && !email.trim().isEmpty()
                        ? email
                        : "Not available"
        );

        String uid = currentUser.getUid();

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    setRefreshButtonEnabled(true);

                    if (!document.exists()) {
                        showMessage("Student profile not found.");
                        return;
                    }

                    String fullName =
                            document.getString("fullName");

                    String registrationNumber =
                            document.getString("registrationNumber");

                    String department =
                            document.getString("department");

                    String status =
                            document.getString("status");

                    fullName = getSafeValue(fullName, "Student");

                    tvStudentProfileName.setText(fullName);
                    tvStudentProfileFullName.setText(fullName);

                    tvStudentProfileRole.setText(
                            "University Student"
                    );

                    tvStudentProfileStudentId.setText(
                            getSafeValue(
                                    registrationNumber,
                                    "Not available"
                            )
                    );

                    tvStudentProfileDepartment.setText(
                            getSafeValue(
                                    department,
                                    "Not available"
                            )
                    );

                    tvStudentAccountStatus.setText(
                            getSafeValue(status, "Unknown")
                                    .toUpperCase(Locale.ROOT)
                    );
                })
                .addOnFailureListener(error -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    setRefreshButtonEnabled(true);

                    showMessage(
                            "Unable to load profile: "
                                    + error.getMessage()
                    );
                });
    }

    // ==========================================
    // SAFE TEXT
    // ==========================================

    private String getSafeValue(
            String value,
            String fallback) {

        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }

        return value.trim();
    }

    // ==========================================
    // REFRESH BUTTON
    // ==========================================

    private void setRefreshButtonEnabled(boolean enabled) {

        if (btnStudentRefreshProfile == null) {
            return;
        }

        btnStudentRefreshProfile.setEnabled(enabled);

        btnStudentRefreshProfile.setText(
                enabled ? "Refresh Profile" : "Refreshing..."
        );

        btnStudentRefreshProfile.setAlpha(
                enabled ? 1f : 0.65f
        );
    }

    // ==========================================
    // LOGOUT CONFIRMATION
    // ==========================================

    private void confirmLogout() {

        if (!isAdded()) {
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage(
                        "Are you sure you want to logout from your student account?"
                )
                .setNegativeButton(
                        "Cancel",
                        (dialog, which) -> dialog.dismiss()
                )
                .setPositiveButton(
                        "Logout",
                        (dialog, which) -> logoutStudent()
                )
                .show();
    }

    private void logoutStudent() {

        auth.signOut();
        redirectToLogin();
    }

    // ==========================================
    // REDIRECT TO LOGIN
    // ==========================================

    private void redirectToLogin() {

        if (!isAdded()) {
            return;
        }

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

    private void showMessage(String message) {

        if (isAdded()) {
            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
