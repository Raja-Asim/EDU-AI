package com.edusmart.ai.auth;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private EditText etFullName, etRegNumber, etPersonalEmail;
    private EditText etCreatePassword, etConfirmPassword;

    private MaterialAutoCompleteTextView actStudentDepartment;

    private Button btnRegister;
    private TextView tvBackToLogin;

    private final String[] departments = {
            "Computer Science",
            "Software Engineering",
            "Information Technology",
            "Electrical Engineering"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etFullName = findViewById(R.id.etFullName);
        etRegNumber = findViewById(R.id.etRegNumber);
        etPersonalEmail = findViewById(R.id.etPersonalEmail);

        etCreatePassword = findViewById(R.id.etCreatePassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        actStudentDepartment =
                findViewById(R.id.actStudentDepartment);

        btnRegister = findViewById(R.id.btnRegister);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);

        setupDepartmentDropdown();

        tvBackToLogin.setOnClickListener(v -> finish());

        btnRegister.setOnClickListener(v -> {
            if (validateRegistration()) {
                createFirebaseAccount();
            }
        });
    }

    private void setupDepartmentDropdown() {

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                departments
        );

        actStudentDepartment.setAdapter(adapter);

        actStudentDepartment.setOnClickListener(v ->
                actStudentDepartment.showDropDown()
        );
    }

    private boolean validateRegistration() {

        String fullName =
                etFullName.getText().toString().trim();

        String regNumber =
                etRegNumber.getText().toString().trim();

        String personalEmail =
                etPersonalEmail.getText().toString().trim();

        String department =
                actStudentDepartment.getText().toString().trim();

        String password =
                etCreatePassword.getText().toString();

        String confirmPassword =
                etConfirmPassword.getText().toString();

        if (fullName.isEmpty() || regNumber.isEmpty()
                || personalEmail.isEmpty()
                || department.isEmpty()
                || password.isEmpty()
                || confirmPassword.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please fill in all fields",
                    Toast.LENGTH_SHORT
            ).show();

            return false;
        }

        boolean validDepartment = false;

        for (String item : departments) {
            if (item.equals(department)) {
                validDepartment = true;
                break;
            }
        }

        if (!validDepartment) {
            actStudentDepartment.setError(
                    "Please select a valid department"
            );
            return false;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS
                .matcher(personalEmail).matches()) {

            etPersonalEmail.setError(
                    "Enter a valid email address"
            );
            return false;
        }

        if (password.length() < 8) {
            etCreatePassword.setError(
                    "Password must be at least 8 characters"
            );
            return false;
        }

        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError(
                    "Passwords do not match"
            );
            return false;
        }

        return true;
    }

    private void createFirebaseAccount() {

        String email =
                etPersonalEmail.getText().toString().trim();

        String password =
                etCreatePassword.getText().toString();

        getSharedPreferences(
                "EduSmartAI_Prefs",
                MODE_PRIVATE
        )
                .edit()
                .putString("pendingRole", "student")
                .putString(
                        "pendingFullName",
                        etFullName.getText().toString().trim()
                )
                .putString(
                        "pendingRegNumber",
                        etRegNumber.getText().toString().trim()
                )
                .putString(
                        "pendingStudentDepartment",
                        actStudentDepartment.getText().toString().trim()
                )
                .apply();

        btnRegister.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    btnRegister.setEnabled(true);

                    if (task.isSuccessful()) {

                        if (mAuth.getCurrentUser() == null) {
                            Toast.makeText(
                                    this,
                                    "Account created. Please log in to continue.",
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }

                        mAuth.getCurrentUser()
                                .sendEmailVerification()
                                .addOnCompleteListener(verificationTask -> {

                                    if (verificationTask.isSuccessful()) {

                                        Toast.makeText(
                                                this,
                                                "Verification email sent! Please check your inbox.",
                                                Toast.LENGTH_LONG
                                        ).show();

                                        mAuth.signOut();
                                        finish();

                                    } else {

                                        Toast.makeText(
                                                this,
                                                "Account created, but verification email could not be sent.",
                                                Toast.LENGTH_LONG
                                        ).show();
                                    }
                                });

                    } else {

                        Toast.makeText(
                                this,
                                "Registration failed: "
                                        + (task.getException() != null
                                        ? task.getException().getMessage()
                                        : "Unknown error"),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}
