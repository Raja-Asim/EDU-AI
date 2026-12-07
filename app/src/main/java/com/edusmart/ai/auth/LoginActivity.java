package com.edusmart.ai.auth;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.content.Intent;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    EditText etEmail, etPassword;
    Button btnLogin;
    TextView tvGoToRegister;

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
        tvGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );
            startActivity(intent);
        });
        btnLogin.setOnClickListener(v -> {
            if (validateLogin()) {
                loginUser();
            }
        });


    }
    private boolean validateLogin() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty()) {
            etEmail.setError("Enter your email address");
            return false;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            return false;
        }

        if (password.isEmpty()) {
            etPassword.setError("Enter your password");
            return false;
        }

        return true;
    }

    private void loginUser() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        btnLogin.setEnabled(false);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    btnLogin.setEnabled(true);

                    if (task.isSuccessful()) {

                        FirebaseUser user = mAuth.getCurrentUser();

                        if (user != null) {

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

                                                    Toast.makeText(this,
                                                            "Unable to refresh authentication. Please try again.",
                                                            Toast.LENGTH_LONG).show();
                                                }
                                            });

                                } else {

                                    mAuth.signOut();

                                    Toast.makeText(this,
                                            "Please verify your email before logging in.",
                                            Toast.LENGTH_LONG).show();
                                }
                            });

                        } else {

                            mAuth.signOut();
                        }

                    } else {

                        Toast.makeText(this,
                                "Login failed: "
                                        + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }


    private void checkStudentProfile() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        String uid = currentUser.getUid();

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {

                        String status = document.getString("status");

                        mAuth.signOut();

                        if ("pending".equals(status)) {

                            Toast.makeText(this,
                                    "Your account is awaiting administrator approval.",
                                    Toast.LENGTH_LONG).show();

                        } else if ("approved".equals(status)) {

                            Toast.makeText(this,
                                    "Your account is approved! Dashboard navigation will be added next.",
                                    Toast.LENGTH_LONG).show();

                        } else {

                            Toast.makeText(this,
                                    "Your account status needs administrator review.",
                                    Toast.LENGTH_LONG).show();
                        }

                    } else {

                        String regNumber = getSharedPreferences(
                                "EduSmartAI_Prefs", MODE_PRIVATE)
                                .getString("pendingRegNumber", null);

                        String fullName = getSharedPreferences(
                                "EduSmartAI_Prefs", MODE_PRIVATE)
                                .getString("pendingFullName", null);

                        if (regNumber == null || fullName == null) {

                            mAuth.signOut();

                            Toast.makeText(this,
                                    "Registration details not found. Please contact the university administrator.",
                                    Toast.LENGTH_LONG).show();

                            return;
                        }

                        claimStudentRecord(
                                fullName,
                                regNumber,
                                currentUser.getEmail()
                        );
                    }
                })
                .addOnFailureListener(error -> {

                    mAuth.signOut();

                    Toast.makeText(this,
                            "Unable to check student profile: "
                                    + error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void claimStudentRecord(String fullName, String regNumber,
                                    String email) {

        String uid = mAuth.getCurrentUser().getUid();

        WriteBatch batch = db.batch();

        Map<String, Object> studentProfile = new HashMap<>();

        studentProfile.put("fullName", fullName);
        studentProfile.put("registrationNumber", regNumber);
        studentProfile.put("email", email);
        studentProfile.put("role", "student");
        studentProfile.put("status", "pending");
        studentProfile.put("createdAt", FieldValue.serverTimestamp());

        batch.update(
                db.collection("student_registry").document(regNumber),
                "isRegistered", true
        );

        batch.set(
                db.collection("users").document(uid),
                studentProfile
        );

        batch.commit().addOnCompleteListener(task -> {

            if (task.isSuccessful()) {

                Toast.makeText(this,
                        "University record claimed successfully! Awaiting admin approval.",
                        Toast.LENGTH_LONG).show();

                mAuth.signOut();

            } else {

                Toast.makeText(this,
                        "University verification failed: "
                                + task.getException().getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
