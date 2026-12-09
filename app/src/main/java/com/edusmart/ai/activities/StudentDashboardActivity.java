package com.edusmart.ai.activities;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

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
}