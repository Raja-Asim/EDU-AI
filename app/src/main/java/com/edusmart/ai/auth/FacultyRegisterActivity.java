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

public class FacultyRegisterActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    private EditText etFacultyFullName;
    private EditText etFacultyId;
    private EditText etFacultyDepartment;
    private EditText etFacultyEmail;
    private EditText etFacultyPassword;
    private EditText etFacultyConfirmPassword;

    private Button btnFacultyRegister;
    private TextView tvBackToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_register);

        mAuth = FirebaseAuth.getInstance();

        etFacultyFullName = findViewById(R.id.etFacultyFullName);
        etFacultyId = findViewById(R.id.etFacultyId);
        etFacultyDepartment = findViewById(R.id.etFacultyDepartment);
        etFacultyEmail = findViewById(R.id.etFacultyEmail);
        etFacultyPassword = findViewById(R.id.etFacultyPassword);
        etFacultyConfirmPassword = findViewById(R.id.etFacultyConfirmPassword);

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
        String facultyId = etFacultyId.getText().toString().trim();
        String department = etFacultyDepartment.getText().toString().trim();
        String email = etFacultyEmail.getText().toString().trim();
        String password = etFacultyPassword.getText().toString();
        String confirmPassword =
                etFacultyConfirmPassword.getText().toString();

        if (fullName.isEmpty() || facultyId.isEmpty()
                || department.isEmpty() || email.isEmpty()
                || password.isEmpty() || confirmPassword.isEmpty()) {

            Toast.makeText(this,
                    "Please fill in all fields",
                    Toast.LENGTH_SHORT).show();

            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etFacultyEmail.setError("Enter a valid email address");
            return false;
        }

        if (password.length() < 8) {
            etFacultyPassword.setError(
                    "Password must be at least 8 characters"
            );
            return false;
        }

        if (!password.equals(confirmPassword)) {
            etFacultyConfirmPassword.setError(
                    "Passwords do not match"
            );
            return false;
        }

        return true;
    }

    private void createFacultyAccount() {

        String fullName =
                etFacultyFullName.getText().toString().trim();

        String facultyId =
                etFacultyId.getText().toString().trim();

        String department =
                etFacultyDepartment.getText().toString().trim();

        String email =
                etFacultyEmail.getText().toString().trim();

        String password =
                etFacultyPassword.getText().toString();

        btnFacultyRegister.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {

                        getSharedPreferences(
                                "EduSmartAI_Prefs",
                                MODE_PRIVATE
                        ).edit()
                                .putString("pendingRole", "faculty")
                                .putString("pendingFacultyId", facultyId)
                                .putString("pendingFacultyName", fullName)
                                .putString("pendingFacultyDepartment", department)
                                .apply();

                        mAuth.getCurrentUser()
                                .sendEmailVerification()
                                .addOnCompleteListener(verificationTask -> {

                                    btnFacultyRegister.setEnabled(true);

                                    if (verificationTask.isSuccessful()) {

                                        Toast.makeText(
                                                this,
                                                "Verification email sent! Please verify your email before logging in.",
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

                    } else {

                        btnFacultyRegister.setEnabled(true);

                        String error = task.getException() != null
                                ? task.getException().getMessage()
                                : "Unknown error";

                        Toast.makeText(
                                this,
                                "Registration failed: " + error,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}
