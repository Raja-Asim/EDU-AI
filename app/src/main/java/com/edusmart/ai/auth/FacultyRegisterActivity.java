package com.edusmart.ai.auth;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class FacultyRegisterActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    private EditText etFacultyFullName;
    private EditText etFacultyDepartment;
    private EditText etFacultyEmail;
    private EditText etFacultyPassword;
    private EditText etFacultyConfirmPassword;

    private Button btnFacultyRegister;
    private TextView tvBackToLogin;

    private static final String PREFS_NAME = "EduSmartAI_Prefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_register);

        mAuth = FirebaseAuth.getInstance();

        etFacultyFullName = findViewById(R.id.etFacultyFullName);
        etFacultyDepartment = findViewById(R.id.etFacultyDepartment);
        etFacultyEmail = findViewById(R.id.etFacultyEmail);
        etFacultyPassword = findViewById(R.id.etFacultyPassword);
        etFacultyConfirmPassword =
                findViewById(R.id.etFacultyConfirmPassword);

        btnFacultyRegister = findViewById(R.id.btnFacultyRegister);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);

        tvBackToLogin.setOnClickListener(v -> finish());

        btnFacultyRegister.setOnClickListener(v -> {
            if (validateRegistration()) {
                createFacultyAccount();
            }
        });
    }

    private boolean validateRegistration() {

        String fullName = etFacultyFullName.getText().toString().trim();
        String department =
                etFacultyDepartment.getText().toString().trim();
        String email = etFacultyEmail.getText().toString().trim();
        String password = etFacultyPassword.getText().toString();
        String confirmPassword =
                etFacultyConfirmPassword.getText().toString();

        if (fullName.isEmpty()) {
            etFacultyFullName.setError("Enter your full name");
            etFacultyFullName.requestFocus();
            return false;
        }

        if (department.isEmpty()) {
            etFacultyDepartment.setError("Enter your department");
            etFacultyDepartment.requestFocus();
            return false;
        }

        if (email.isEmpty()
                || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etFacultyEmail.setError("Enter a valid email address");
            etFacultyEmail.requestFocus();
            return false;
        }

        if (password.length() < 8) {
            etFacultyPassword.setError(
                    "Password must be at least 8 characters"
            );
            etFacultyPassword.requestFocus();
            return false;
        }

        if (!password.equals(confirmPassword)) {
            etFacultyConfirmPassword.setError(
                    "Passwords do not match"
            );
            etFacultyConfirmPassword.requestFocus();
            return false;
        }

        return true;
    }

    private void createFacultyAccount() {

        String fullName =
                etFacultyFullName.getText().toString().trim();

        String department =
                etFacultyDepartment.getText().toString().trim();

        String email =
                etFacultyEmail.getText().toString().trim();

        String password =
                etFacultyPassword.getText().toString();

        btnFacultyRegister.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (!task.isSuccessful()) {

                        btnFacultyRegister.setEnabled(true);

                        String error = task.getException() != null
                                ? task.getException().getMessage()
                                : "Unknown error";

                        Toast.makeText(
                                this,
                                "Registration failed: " + error,
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    FirebaseUser user = mAuth.getCurrentUser();

                    if (user == null) {
                        btnFacultyRegister.setEnabled(true);
                        mAuth.signOut();

                        Toast.makeText(
                                this,
                                "Unable to initialize your account.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    // Save temporary registration information.
                    // Faculty ID is generated later during profile creation.
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                            .edit()
                            .putString("pendingRole", "faculty")
                            .putString("pendingFacultyName", fullName)
                            .putString(
                                    "pendingFacultyDepartment",
                                    department
                            )
                            .apply();

                    user.sendEmailVerification()
                            .addOnCompleteListener(verificationTask -> {

                                btnFacultyRegister.setEnabled(true);

                                if (verificationTask.isSuccessful()) {

                                    Toast.makeText(
                                            this,
                                            "Verification email sent! Verify your email before logging in.",
                                            Toast.LENGTH_LONG
                                    ).show();

                                    mAuth.signOut();
                                    finish();

                                } else {

                                    Toast.makeText(
                                            this,
                                            "Account created, but verification email could not be sent. Please try again later.",
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });
                });
    }
}
