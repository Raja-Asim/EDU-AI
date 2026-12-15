package com.edusmart.ai.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.edusmart.ai.auth.LoginActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class AdminDashboardActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    // Dashboard statistics
    private TextView tvAdminEmail;
    private TextView tvStudentCount;
    private TextView tvFacultyCount;
    private TextView tvPendingCount;

    // Dashboard buttons
    private Button btnLogout;

    private LinearLayout btnApprovals;
    private LinearLayout btnManageStudents;
    private LinearLayout btnManageFaculty;
    private LinearLayout btnManageCourses;
    private LinearLayout btnTimetable;
    private LinearLayout btnAcademicTerms;
    private LinearLayout btnSemesterResults;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initializeViews();

        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {
            openLogin();
            return;
        }

        tvAdminEmail.setText(
                user.getEmail() != null
                        ? user.getEmail()
                        : "Administrator account"
        );

        loadDashboardStatistics();
        setupClickListeners();
    }

    private void initializeViews() {

        tvAdminEmail = findViewById(R.id.tvAdminEmail);
        tvStudentCount = findViewById(R.id.tvStudentCount);
        tvFacultyCount = findViewById(R.id.tvFacultyCount);
        tvPendingCount = findViewById(R.id.tvPendingCount);

        btnApprovals = findViewById(R.id.btnApprovals);
        btnManageStudents = findViewById(R.id.btnManageStudents);
        btnManageFaculty = findViewById(R.id.btnManageFaculty);
        btnManageCourses = findViewById(R.id.btnManageCourses);
        btnTimetable = findViewById(R.id.btnTimetable);

        btnLogout = findViewById(R.id.btnLogout);
        btnAcademicTerms = findViewById(R.id.btnAcademicTerms);
        btnSemesterResults = findViewById(R.id.btnSemesterResults);
    }

    private void setupClickListeners() {

        // Student Management
        btnManageStudents.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    StudentManagementActivity.class
            );
            startActivity(intent);
        });

        // Faculty Management
        btnManageFaculty.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    FacultyManagementActivity.class
            );
            startActivity(intent);
        });

        // Course Management
        btnManageCourses.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    CourseManagementActivity.class
            );
            startActivity(intent);
        });

        // Approvals
        btnApprovals.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    ApprovalActivity.class
            );
            startActivity(intent);
        });

        // Timetable Management
        btnTimetable.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    TimetableManagementActivity.class
            );

            startActivity(intent);
        });
        // Academic Term Management
        btnAcademicTerms.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    AcademicTermManagementActivity.class
            );
            startActivity(intent);
        });
        btnSemesterResults.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    AdminSemesterResultsActivity.class
            );
            startActivity(intent);
        });

        // Logout
        btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void loadDashboardStatistics() {

        // Approved Students
        db.collection("users")
                .whereEqualTo("role", "student")
                .whereEqualTo("status", "approved")
                .get()
                .addOnSuccessListener(snapshot -> {
                    tvStudentCount.setText(
                            String.valueOf(snapshot.size())
                    );
                })
                .addOnFailureListener(e -> {
                    tvStudentCount.setText("--");
                    Toast.makeText(
                            this,
                            "Unable to load student statistics.",
                            Toast.LENGTH_SHORT
                    ).show();
                });

        // Approved Faculty
        db.collection("users")
                .whereEqualTo("role", "faculty")
                .whereEqualTo("status", "approved")
                .get()
                .addOnSuccessListener(snapshot -> {
                    tvFacultyCount.setText(
                            String.valueOf(snapshot.size())
                    );
                })
                .addOnFailureListener(e -> {
                    tvFacultyCount.setText("--");
                    Toast.makeText(
                            this,
                            "Unable to load faculty statistics.",
                            Toast.LENGTH_SHORT
                    ).show();
                });

        // Pending Applications
        db.collection("users")
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(snapshot -> {
                    tvPendingCount.setText(
                            String.valueOf(snapshot.size())
                    );
                })
                .addOnFailureListener(e -> {
                    tvPendingCount.setText("--");
                    Toast.makeText(
                            this,
                            "Unable to load pending statistics.",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    private void showLogoutDialog() {

        new AlertDialog.Builder(this)
                .setTitle("Confirm Logout")
                .setMessage(
                        "Are you sure you want to log out of EduSmartAI?"
                )
                .setPositiveButton("Logout", (dialog, which) -> {

                    mAuth.signOut();

                    Toast.makeText(
                            AdminDashboardActivity.this,
                            "Logged out successfully",
                            Toast.LENGTH_SHORT
                    ).show();

                    openLogin();
                })
                .setNegativeButton("Cancel", (dialog, which) ->
                        dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    private void openLogin() {

        Intent intent = new Intent(
                AdminDashboardActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
