package com.edusmart.ai.activities;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;

import com.edusmart.ai.R;
import com.edusmart.ai.fragments.faculty.FacultyHomeFragment;
import com.edusmart.ai.fragments.faculty.FacultyCoursesFragment;
import com.edusmart.ai.fragments.faculty.FacultyAttendanceFragment;
import com.edusmart.ai.fragments.faculty.FacultyAssignmentsFragment;
import com.edusmart.ai.fragments.faculty.FacultyProfileFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class FacultyDashboardActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_dashboard);

        bottomNavigation = findViewById(
                R.id.facultyBottomNavigation
        );

        if (savedInstanceState == null) {
            loadFragment(new FacultyHomeFragment());

            bottomNavigation.setSelectedItemId(
                    R.id.nav_faculty_home
            );
        }

        bottomNavigation.setOnItemSelectedListener(item -> {

            Fragment selectedFragment = null;

            int itemId = item.getItemId();

            if (itemId == R.id.nav_faculty_home) {
                selectedFragment = new FacultyHomeFragment();

            } else if (itemId == R.id.nav_faculty_courses) {
                selectedFragment = new FacultyCoursesFragment();

            } else if (itemId == R.id.nav_faculty_attendance) {
                selectedFragment = new FacultyAttendanceFragment();

            } else if (itemId == R.id.nav_faculty_assignments) {
                selectedFragment = new FacultyAssignmentsFragment();

            } else if (itemId == R.id.nav_faculty_profile) {
                selectedFragment = new FacultyProfileFragment();
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
                return true;
            }

            return false;
        });

        setupBackNavigation();
    }

    private void setupBackNavigation() {

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {

                    @Override
                    public void handleOnBackPressed() {

                        int selectedItem =
                                bottomNavigation.getSelectedItemId();

                        if (selectedItem != R.id.nav_faculty_home) {

                            bottomNavigation.setSelectedItemId(
                                    R.id.nav_faculty_home
                            );

                        } else {

                            new AlertDialog.Builder(
                                    FacultyDashboardActivity.this
                            )
                                    .setTitle("Exit EduSmartAI")
                                    .setMessage(
                                            "Are you sure you want to exit the app?"
                                    )
                                    .setNegativeButton(
                                            "Cancel",
                                            (dialog, which) -> dialog.dismiss()
                                    )
                                    .setPositiveButton(
                                            "Exit",
                                            (dialog, which) -> finishAffinity()
                                    )
                                    .setCancelable(true)
                                    .show();
                        }
                    }
                }
        );
    }

    private void loadFragment(@NonNull Fragment fragment) {

        getSupportFragmentManager()
                .beginTransaction()
                .replace(
                        R.id.facultyFragmentContainer,
                        fragment
                )
                .commit();
    }
}
