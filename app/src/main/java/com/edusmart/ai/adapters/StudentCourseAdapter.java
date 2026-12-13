package com.edusmart.ai.adapters;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

public class StudentCourseAdapter
        extends RecyclerView.Adapter<StudentCourseAdapter.CourseViewHolder> {

    public interface OnEnrollClickListener {
        void onEnrollClick(DocumentSnapshot course);
    }

    private final List<DocumentSnapshot> courseList;

    private final Map<String, String> enrollmentStatuses =
            new HashMap<>();

    private final Set<String> processingCourses =
            new HashSet<>();

    private OnEnrollClickListener enrollClickListener;

    public StudentCourseAdapter(List<DocumentSnapshot> courseList) {
        this.courseList = courseList;
    }

    public void setOnEnrollClickListener(OnEnrollClickListener listener) {
        this.enrollClickListener = listener;
    }

    public void setEnrollmentStatuses(Map<String, String> statuses) {

        enrollmentStatuses.clear();

        if (statuses != null) {
            enrollmentStatuses.putAll(statuses);
        }

        notifyDataSetChanged();
    }

    public void setCourseProcessing(String courseId, boolean processing) {

        if (courseId == null) return;

        if (processing) {
            processingCourses.add(courseId);
        } else {
            processingCourses.remove(courseId);
        }

        int position = -1;

        for (int i = 0; i < courseList.size(); i++) {
            if (courseList.get(i).getId().equals(courseId)) {
                position = i;
                break;
            }
        }

        if (position != -1) {
            notifyItemChanged(position);
        }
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

        String courseId = course.getId();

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
                department != null
                        ? department
                        : "Department not specified"
        );

        holder.tvCredits.setText("Credit Hours: " + creditHours);

        holder.tvStatus.setText(
                status != null
                        ? status.toUpperCase(Locale.ROOT)
                        : "UNKNOWN"
        );

        String enrollmentStatus = enrollmentStatuses.get(courseId);

        boolean isProcessing = processingCourses.contains(courseId);

        updateEnrollmentButton(
                holder,
                enrollmentStatus,
                isProcessing
        );

        holder.btnEnroll.setOnClickListener(v -> {

            if (isProcessing) return;

            if (enrollClickListener != null) {
                enrollClickListener.onEnrollClick(course);
            }
        });
    }

    private void updateEnrollmentButton(
            CourseViewHolder holder,
            String enrollmentStatus,
            boolean isProcessing) {

        holder.btnEnroll.setEnabled(true);
        holder.btnEnroll.setAlpha(1f);
        holder.btnEnroll.setBackgroundTintList(
                ColorStateList.valueOf(Color.rgb(37, 99, 235))
        );

        if (isProcessing) {

            holder.btnEnroll.setText("Submitting...");
            holder.btnEnroll.setEnabled(false);
            holder.btnEnroll.setAlpha(0.75f);

        } else if (enrollmentStatus == null) {

            holder.btnEnroll.setText("Enroll Now");

        } else if (enrollmentStatus.equalsIgnoreCase("pending")) {

            holder.btnEnroll.setText("Pending Approval");
            holder.btnEnroll.setEnabled(false);
            holder.btnEnroll.setAlpha(0.75f);

        } else if (enrollmentStatus.equalsIgnoreCase("approved")) {

            holder.btnEnroll.setText("Enrolled");
            holder.btnEnroll.setEnabled(false);
            holder.btnEnroll.setAlpha(0.75f);

        } else if (enrollmentStatus.equalsIgnoreCase("rejected")) {

            holder.btnEnroll.setText("Apply Again");

        } else {

            holder.btnEnroll.setText("Enroll Now");
        }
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

        MaterialButton btnEnroll;

        public CourseViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourseCode = itemView.findViewById(
                    R.id.tvStudentCourseCode
            );

            tvCourseName = itemView.findViewById(
                    R.id.tvStudentCourseName
            );

            tvDepartment = itemView.findViewById(
                    R.id.tvStudentCourseDepartment
            );

            tvCredits = itemView.findViewById(
                    R.id.tvStudentCourseCredits
            );

            tvStatus = itemView.findViewById(
                    R.id.tvStudentCourseStatus
            );

            btnEnroll = itemView.findViewById(
                    R.id.btnStudentEnroll
            );
        }
    }
}
