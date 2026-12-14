package com.edusmart.ai.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.edusmart.ai.activities.AdminDashboardActivity;
import com.edusmart.ai.activities.FacultyDashboardActivity;
import com.edusmart.ai.activities.StudentDashboardActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private EditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvGoToRegister;
    private TextView tvGoToFacultyRegister;

    private static final String PREFS_NAME = "EduSmartAI_Prefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etEmail = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);

        tvGoToRegister = findViewById(R.id.tvGoToRegister);
        tvGoToFacultyRegister = findViewById(R.id.tvGoToFacultyRegister);

        btnLogin.setOnClickListener(v -> {
            if (validateLogin()) {
                loginUser();
            }
        });

        tvGoToRegister.setOnClickListener(v -> {
            startActivity(new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            ));
        });

        tvGoToFacultyRegister.setOnClickListener(v -> {
            startActivity(new Intent(
                    LoginActivity.this,
                    FacultyRegisterActivity.class
            ));
        });
    }

    // VALIDATE LOGIN INPUT
    private boolean validateLogin() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty()) {
            etEmail.setError("Enter your email address");
            etEmail.requestFocus();
            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return false;
        }

        if (password.isEmpty()) {
            etPassword.setError("Enter your password");
            etPassword.requestFocus();
            return false;
        }

        return true;
    }

    // LOGIN USER
    private void loginUser() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        btnLogin.setEnabled(false);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (!task.isSuccessful()) {

                        btnLogin.setEnabled(true);

                        String error = task.getException() != null
                                ? task.getException().getMessage()
                                : "Unknown error";

                        Toast.makeText(
                                this,
                                "Login failed: " + error,
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    FirebaseUser user = mAuth.getCurrentUser();

                    if (user == null) {
                        btnLogin.setEnabled(true);
                        mAuth.signOut();
                        return;
                    }

                    user.reload().addOnCompleteListener(reloadTask -> {

                        FirebaseUser refreshedUser = mAuth.getCurrentUser();

                        if (reloadTask.isSuccessful()
                                && refreshedUser != null
                                && refreshedUser.isEmailVerified()) {

                            refreshedUser.getIdToken(true)
                                    .addOnCompleteListener(tokenTask -> {

                                        if (tokenTask.isSuccessful()) {
                                            checkStudentProfile();
                                        } else {
                                            btnLogin.setEnabled(true);
                                            mAuth.signOut();

                                            Toast.makeText(
                                                    this,
                                                    "Unable to refresh authentication. Please try again.",
                                                    Toast.LENGTH_LONG
                                            ).show();
                                        }
                                    });

                        } else {

                            btnLogin.setEnabled(true);

                            if (refreshedUser != null) {
                                sendVerificationEmail(refreshedUser);
                            } else {
                                mAuth.signOut();
                            }
                        }
                    });
                });
    }

    // SEND EMAIL VERIFICATION
    private void sendVerificationEmail(FirebaseUser user) {

        user.sendEmailVerification()
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Your email is not verified. A verification email has been sent.",
                                Toast.LENGTH_LONG
                        ).show();

                    } else {

                        Toast.makeText(
                                this,
                                "Unable to send verification email. Please try again.",
                                Toast.LENGTH_LONG
                        ).show();
                    }

                    mAuth.signOut();
                });
    }

    // CHECK FIRESTORE PROFILE
    private void checkStudentProfile() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            btnLogin.setEnabled(true);
            return;
        }

        String uid = currentUser.getUid();

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {

                        String role = documentSnapshot.getString("role");
                        String status = documentSnapshot.getString("status");

                        handleExistingUser(role, status);

                    } else {

                        createPendingProfile(uid);
                    }

                })
                .addOnFailureListener(e -> {

                    btnLogin.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Unable to load profile: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // HANDLE EXISTING USERS
    private void handleExistingUser(String role, String status) {

        if ("admin".equals(role) && "approved".equals(status)) {

            startActivity(new Intent(
                    LoginActivity.this,
                    AdminDashboardActivity.class
            ));

            finish();

        } else if ("faculty".equals(role)
                && "approved".equals(status)) {

            startActivity(new Intent(
                    LoginActivity.this,
                    FacultyDashboardActivity.class
            ));

            finish();

        } else if ("pending".equals(status)) {

            signOutWithMessage(
                    "Your account is waiting for administrative approval."
            );

        } else if ("rejected".equals(status)) {

            signOutWithMessage(
                    "Your registration was rejected. Please contact administration."
            );

        } else if ("approved".equals(status)
                && "student".equals(role)) {

            startActivity(new Intent(
                    LoginActivity.this,
                    StudentDashboardActivity.class
            ));

            finish();

        } else {

            signOutWithMessage(
                    "Unable to determine account status. Please contact administration."
            );
        }
    }

    // CREATE NEW STUDENT OR FACULTY PROFILE
    private void createPendingProfile(String uid) {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            btnLogin.setEnabled(true);
            return;
        }

        SharedPreferences prefs =
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        String role = prefs.getString("pendingRole", "");

        Map<String, Object> profile = new HashMap<>();

        // STUDENT REGISTRATION
        if ("student".equals(role)) {

            String fullName =
                    prefs.getString("pendingFullName", "");

            String regNumber =
                    prefs.getString("pendingRegNumber", "");

            String department =
                    prefs.getString("pendingStudentDepartment", "");

            if (fullName.trim().isEmpty()
                    || regNumber.trim().isEmpty()
                    || department.trim().isEmpty()) {

                signOutWithMessage(
                        "Student registration details not found. Please register again on this device."
                );

                return;
            }

            profile.put("fullName", fullName);
            profile.put("registrationNumber", regNumber);
            profile.put("department", department);
            profile.put("email", currentUser.getEmail());
            profile.put("role", "student");
            profile.put("status", "pending");
            profile.put("createdAt", FieldValue.serverTimestamp());

            savePendingProfile(uid, profile, prefs);

        }

        // FACULTY REGISTRATION
        else if ("faculty".equals(role)) {

            String fullName =
                    prefs.getString("pendingFacultyName", "");

            String department =
                    prefs.getString("pendingFacultyDepartment", "");

            if (fullName.trim().isEmpty()
                    || department.trim().isEmpty()) {

                signOutWithMessage(
                        "Faculty registration details not found. Please register again on this device."
                );

                return;
            }

            // AUTOMATICALLY GENERATE FACULTY ID
            generateUniqueFacultyId(
                    fullName,
                    department,
                    uid,
                    currentUser,
                    prefs
            );

        } else {

            signOutWithMessage(
                    "Registration information not found. Please register again."
            );
        }
    }

    // GENERATE FACULTY ID AND CREATE PROFILE
    private void generateUniqueFacultyId(
            String fullName,
            String department,
            String uid,
            FirebaseUser currentUser,
            SharedPreferences prefs) {

        String facultyId = generateRandomFacultyId();

        Map<String, Object> profile = new HashMap<>();

        profile.put("fullName", fullName);
        profile.put("facultyId", facultyId);
        profile.put("department", department);
        profile.put("email", currentUser.getEmail());
        profile.put("role", "faculty");
        profile.put("status", "pending");
        profile.put("createdAt", FieldValue.serverTimestamp());

        savePendingProfile(uid, profile, prefs);
    }

    // CREATE RANDOM FACULTY ID
    private String generateRandomFacultyId() {

        final String characters =
                "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

        SecureRandom random = new SecureRandom();

        StringBuilder id = new StringBuilder("FAC-");

        for (int i = 0; i < 12; i++) {

            id.append(characters.charAt(
                    random.nextInt(characters.length())
            ));
        }

        return id.toString();
    }

    // SAVE PROFILE IN FIRESTORE
    private void savePendingProfile(
            String uid,
            Map<String, Object> profile,
            SharedPreferences prefs) {

        db.collection("users")
                .document(uid)
                .set(profile)
                .addOnSuccessListener(unused -> {

                    prefs.edit()
                            .remove("pendingRole")
                            .remove("pendingFullName")
                            .remove("pendingRegNumber")
                            .remove("pendingFacultyId")
                            .remove("pendingFacultyName")
                            .remove("pendingFacultyDepartment")
                            .remove("pendingStudentDepartment")
                            .apply();

                    signOutWithMessage(
                            "Registration successful! Your account is awaiting admin approval."
                    );

                })
                .addOnFailureListener(e -> {

                    btnLogin.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Profile creation failed: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // SIGN OUT AND DISPLAY MESSAGE
    private void signOutWithMessage(String message) {

        mAuth.signOut();

        btnLogin.setEnabled(true);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}
