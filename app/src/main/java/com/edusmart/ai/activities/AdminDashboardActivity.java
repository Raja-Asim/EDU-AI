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
import com.google.android.material.card.MaterialCardView;
import android.graphics.Color;
import android.view.Gravity;
import android.view.ViewGroup;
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
        addAnnouncementsCard();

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
    private void addAnnouncementsCard() {

        android.widget.ScrollView scrollView = findViewById(
                R.id.adminDashboardScrollView
        );

        if (scrollView == null) {
            return;
        }

        LinearLayout container =
                (LinearLayout) scrollView.getChildAt(0);

        MaterialCardView card = new MaterialCardView(this);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(88)
                );

        cardParams.topMargin = dp(14);

        card.setLayoutParams(cardParams);
        card.setRadius(dp(18));
        card.setCardElevation(dp(1));
        card.setCardBackgroundColor(Color.WHITE);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.rgb(226, 232, 240));
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout content = new LinearLayout(this);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(12));

        TextView icon = new TextView(this);
        icon.setText("📢");
        icon.setTextSize(25);
        icon.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(dp(48), dp(48));
        content.addView(icon, iconParams);

        LinearLayout textContainer = new LinearLayout(this);
        textContainer.setOrientation(LinearLayout.VERTICAL);
        textContainer.setPadding(dp(14), 0, 0, 0);

        TextView title = new TextView(this);
        title.setText("Announcements & Notifications");
        title.setTextColor(Color.rgb(20, 36, 59));
        title.setTextSize(14);
        title.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView subtitle = new TextView(this);
        subtitle.setText("Publish updates for students and faculty");
        subtitle.setTextColor(Color.rgb(100, 116, 139));
        subtitle.setTextSize(11);

        textContainer.addView(title);
        textContainer.addView(subtitle);

        LinearLayout.LayoutParams textParams =
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1
                );

        content.addView(textContainer, textParams);

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextSize(29);
        arrow.setTextColor(Color.rgb(148, 163, 184));

        content.addView(arrow);

        card.addView(content);

        card.setOnClickListener(v -> {
            startActivity(new Intent(
                    AdminDashboardActivity.this,
                    AdminAnnouncementActivity.class
            ));
        });

        // Insert before the Sign Out button and footer.
        int insertPosition = Math.max(0, container.getChildCount() - 2);
        container.addView(card, insertPosition);
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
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
