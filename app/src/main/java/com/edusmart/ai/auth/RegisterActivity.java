
package com.edusmart.ai.auth;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class RegisterActivity extends AppCompatActivity {
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    EditText etFullName, etRegNumber,  etPersonalEmail;
    EditText etCreatePassword, etConfirmPassword;
    Button btnRegister;
    TextView tvBackToLogin;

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

        btnRegister = findViewById(R.id.btnRegister);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);

        tvBackToLogin.setOnClickListener(v -> finish());

        btnRegister.setOnClickListener(v -> {
            if (validateRegistration()) {
                createFirebaseAccount();
            }
        });
    }

    private boolean validateRegistration() {

        String fullName = etFullName.getText().toString().trim();
        String regNumber = etRegNumber.getText().toString().trim();
        String personalEmail = etPersonalEmail.getText().toString().trim();
        String password = etCreatePassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();

        if (fullName.isEmpty() || regNumber.isEmpty()
                || personalEmail.isEmpty()
                || password.isEmpty() || confirmPassword.isEmpty()) {

            Toast.makeText(this,
                    "Please fill in all fields",
                    Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(personalEmail).matches()) {
            etPersonalEmail.setError("Enter a valid email address");
            return false;
        }


        if (password.length() < 8) {
            etCreatePassword.setError("Password must be at least 8 characters");
            return false;
        }

        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Passwords do not match");
            return false;
        }

        return true;
    }
    private void createFirebaseAccount() {

        String email = etPersonalEmail.getText().toString().trim();
        String password = etCreatePassword.getText().toString();
        getSharedPreferences("EduSmartAI_Prefs", MODE_PRIVATE)
                .edit()
                .putString("pendingRole", "student")
                .putString("pendingFullName",
                        etFullName.getText().toString().trim())
                .putString("pendingRegNumber",
                        etRegNumber.getText().toString().trim())
                .apply();

        btnRegister.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    btnRegister.setEnabled(true);

                    if (task.isSuccessful()) {

                        mAuth.getCurrentUser()
                                .sendEmailVerification()
                                .addOnCompleteListener(verificationTask -> {

                                    if (verificationTask.isSuccessful()) {

                                        Toast.makeText(this,
                                                "Verification email sent! Please check your inbox.",
                                                Toast.LENGTH_LONG).show();

                                        mAuth.signOut();
                                        finish();

                                    } else {
                                        Toast.makeText(this,
                                                "Account created, but verification email could not be sent.",
                                                Toast.LENGTH_LONG).show();
                                    }
                                });

                    } else {

                        Toast.makeText(this,
                                "Registration failed: "
                                        + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
