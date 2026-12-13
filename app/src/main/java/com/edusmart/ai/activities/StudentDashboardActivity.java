package com.edusmart.ai.activities;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.appcompat.app.AlertDialog;
import androidx.activity.OnBackPressedCallback;

import com.edusmart.ai.R;
import com.edusmart.ai.fragments.student.StudentHomeFragment;
import com.edusmart.ai.fragments.student.StudentCoursesFragment;
import com.edusmart.ai.fragments.student.StudentAttendanceFragment;
import com.edusmart.ai.fragments.student.StudentAssignmentsFragment;
import com.edusmart.ai.fragments.student.StudentTimetableFragment;
import com.edusmart.ai.fragments.student.StudentProfileFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class StudentDashboardActivity extends AppCompatActivity {

    private BottomNavigationView studentBottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_dashboard);


        studentBottomNavigation =
                findViewById(R.id.studentBottomNavigation);

        studentBottomNavigation.setOnItemSelectedListener(item -> {

            Fragment selectedFragment = null;

            int itemId = item.getItemId();

            if (itemId == R.id.nav_student_home) {
                selectedFragment = new StudentHomeFragment();

            } else if (itemId == R.id.nav_student_courses) {
                selectedFragment = new StudentCoursesFragment();

            } else if (itemId == R.id.nav_student_attendance) {
                selectedFragment = new StudentAttendanceFragment();

            } else if (itemId == R.id.nav_student_assignments) {
                selectedFragment = new StudentAssignmentsFragment();

            } else if (itemId == R.id.nav_student_timetable) {
                selectedFragment = new StudentTimetableFragment();

            } else if (itemId == R.id.nav_student_profile) {
                selectedFragment = new StudentProfileFragment();
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
                return true;
            }

            return false;
        });

        if (savedInstanceState == null) {
            studentBottomNavigation.setSelectedItemId(
                    R.id.nav_student_home
            );
        }
        setupBackNavigation();
    }

    private void loadFragment(@NonNull Fragment fragment) {

        getSupportFragmentManager()
                .beginTransaction()
                .replace(
                        R.id.studentFragmentContainer,
                        fragment
                )
                .commit();
    }
    private void setupBackNavigation() {

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {

                        BottomNavigationView bottomNavigation =
                                findViewById(R.id.studentBottomNavigation);

                        int selectedItem =
                                bottomNavigation.getSelectedItemId();

                        // If not on Home, navigate to Home first
                        if (selectedItem != R.id.nav_student_home) {

                            bottomNavigation.setSelectedItemId(
                                    R.id.nav_student_home
                            );

                        } else {

                            // Already on Home: ask before exiting
                            new AlertDialog.Builder(StudentDashboardActivity.this)
                                    .setTitle("Exit EduSmartAI")
                                    .setMessage("Are you sure you want to exit the app?")
                                    .setNegativeButton("Cancel", (dialog, which) ->
                                            dialog.dismiss())
                                    .setPositiveButton("Exit", (dialog, which) ->
                                            finishAffinity())
                                    .setCancelable(true)
                                    .show();
                        }
                    }
                }
        );
    }
}