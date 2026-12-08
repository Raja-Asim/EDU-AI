
package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.models.Course;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class CourseManagementAdapter extends RecyclerView.Adapter<CourseManagementAdapter.CourseViewHolder> {

    public interface OnCourseClickListener {
        void onCourseClick(Course course);
    }

    private final List<Course> courseList;
    private final OnCourseClickListener listener;

    public CourseManagementAdapter(
            List<Course> courseList,
            OnCourseClickListener listener) {

        this.courseList = courseList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CourseViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_course_management, parent, false);

        return new CourseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull CourseViewHolder holder,
            int position) {

        Course course = courseList.get(position);

        holder.tvCourseName.setText(
                safeText(course.getCourseName(), "Unnamed Course"));

        holder.tvCourseCode.setText(
                safeText(course.getCourseCode(), "No course code"));

        holder.tvCourseDepartment.setText(
                "Department: " +
                        safeText(course.getDepartment(), "Not specified"));

        holder.tvCourseCreditHours.setText(
                "Credit Hours: " +
                        String.valueOf(course.getCreditHours()));

        String status = safeText(course.getStatus(), "Inactive");

        holder.tvCourseStatus.setText(status);

        if (status.equalsIgnoreCase("active")) {
            holder.tvCourseStatus.setBackgroundColor(0xFFDCFCE7);
            holder.tvCourseStatus.setTextColor(0xFF15803D);
        } else {
            holder.tvCourseStatus.setBackgroundColor(0xFFFEF3C7);
            holder.tvCourseStatus.setTextColor(0xFFB45309);
        }

        holder.btnViewCourse.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCourseClick(course);
            }
        });
    }

    private String safeText(String value, String fallback) {
        return value == null || value.trim().isEmpty()
                ? fallback
                : value;
    }

    @Override
    public int getItemCount() {
        return courseList.size();
    }

    static class CourseViewHolder extends RecyclerView.ViewHolder {

        TextView tvCourseName;
        TextView tvCourseCode;
        TextView tvCourseDepartment;
        TextView tvCourseCreditHours;
        TextView tvCourseStatus;
        MaterialButton btnViewCourse;

        public CourseViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourseName = itemView.findViewById(R.id.tvCourseName);
            tvCourseCode = itemView.findViewById(R.id.tvCourseCode);
            tvCourseDepartment = itemView.findViewById(R.id.tvCourseDepartment);
            tvCourseCreditHours = itemView.findViewById(R.id.tvCourseCreditHours);
            tvCourseStatus = itemView.findViewById(R.id.tvCourseStatus);
            btnViewCourse = itemView.findViewById(R.id.btnViewCourse);
        }
    }
}
