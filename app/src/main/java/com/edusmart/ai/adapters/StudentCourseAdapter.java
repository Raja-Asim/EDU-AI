package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;

public class StudentCourseAdapter extends RecyclerView.Adapter<StudentCourseAdapter.CourseViewHolder> {

    private final List<DocumentSnapshot> courseList;

    public StudentCourseAdapter(List<DocumentSnapshot> courseList) {
        this.courseList = courseList;
    }

    @NonNull
    @Override
    public CourseViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_course, parent, false);

        return new CourseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull CourseViewHolder holder,
            int position) {

        DocumentSnapshot course = courseList.get(position);

        String courseCode = course.getString("courseCode");
        String courseName = course.getString("courseName");
        String department = course.getString("department");
        String status = course.getString("status");

        Object creditValue = course.get("creditHours");
        String creditHours = "Not specified";

        if (creditValue instanceof Number) {
            creditHours = String.valueOf(
                    ((Number) creditValue).intValue()
            );
        } else if (creditValue != null) {
            creditHours = creditValue.toString();
        }

        holder.tvCourseCode.setText(
                courseCode != null ? courseCode : "N/A"
        );

        holder.tvCourseName.setText(
                courseName != null ? courseName : "Untitled Course"
        );

        holder.tvDepartment.setText(
                department != null ? department : "Department not specified"
        );

        holder.tvCredits.setText("Credit Hours: " + creditHours);

        holder.tvStatus.setText(
                status != null ? status.toUpperCase() : "UNKNOWN"
        );
    }

    @Override
    public int getItemCount() {
        return courseList.size();
    }

    static class CourseViewHolder extends RecyclerView.ViewHolder {

        TextView tvCourseCode;
        TextView tvCourseName;
        TextView tvDepartment;
        TextView tvCredits;
        TextView tvStatus;

        public CourseViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourseCode = itemView.findViewById(R.id.tvStudentCourseCode);
            tvCourseName = itemView.findViewById(R.id.tvStudentCourseName);
            tvDepartment = itemView.findViewById(R.id.tvStudentCourseDepartment);
            tvCredits = itemView.findViewById(R.id.tvStudentCourseCredits);
            tvStatus = itemView.findViewById(R.id.tvStudentCourseStatus);
        }
    }
}