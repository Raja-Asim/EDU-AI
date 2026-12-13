package com.edusmart.ai.adapters;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentAttendanceAdapter
        extends RecyclerView.Adapter<StudentAttendanceAdapter.AttendanceViewHolder> {

    private final List<AttendanceRecord> attendanceRecords = new ArrayList<>();

    public static class AttendanceRecord {

        public String courseName;
        public String courseCode;
        public String sessionDate;
        public String status;

        public AttendanceRecord(
                String courseName,
                String courseCode,
                String sessionDate,
                String status) {

            this.courseName = courseName;
            this.courseCode = courseCode;
            this.sessionDate = sessionDate;
            this.status = status;
        }
    }

    public void setAttendanceRecords(List<AttendanceRecord> records) {

        attendanceRecords.clear();

        if (records != null) {
            attendanceRecords.addAll(records);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AttendanceViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_student_attendance,
                        parent,
                        false
                );

        return new AttendanceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull AttendanceViewHolder holder,
            int position) {

        AttendanceRecord record = attendanceRecords.get(position);

        holder.tvCourse.setText(record.courseName);
        holder.tvCode.setText(record.courseCode);
        holder.tvDate.setText(record.sessionDate);

        String status = record.status == null
                ? ""
                : record.status.trim();

        holder.tvStatus.setText(
                status.isEmpty() ? "Unknown" : status
        );

        int backgroundColor;
        int textColor;

        switch (status.toLowerCase(Locale.ROOT)) {

            case "present":
                backgroundColor = Color.parseColor("#E8F7EF");
                textColor = Color.parseColor("#15803D");
                break;

            case "absent":
                backgroundColor = Color.parseColor("#FDECEC");
                textColor = Color.parseColor("#B91C1C");
                break;

            case "late":
                backgroundColor = Color.parseColor("#FFF5E5");
                textColor = Color.parseColor("#B45309");
                break;

            default:
                backgroundColor = Color.parseColor("#EEF2F7");
                textColor = Color.parseColor("#64748B");
                break;
        }

        holder.tvStatus.setTextColor(textColor);

        GradientDrawable badgeBackground = new GradientDrawable();
        badgeBackground.setColor(backgroundColor);
        badgeBackground.setCornerRadius(
                12 * holder.itemView.getResources()
                        .getDisplayMetrics().density
        );

        holder.tvStatus.setBackground(badgeBackground);
    }

    @Override
    public int getItemCount() {
        return attendanceRecords.size();
    }

    static class AttendanceViewHolder extends RecyclerView.ViewHolder {

        TextView tvCourse;
        TextView tvCode;
        TextView tvDate;
        TextView tvStatus;

        AttendanceViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourse = itemView.findViewById(
                    R.id.tvStudentAttendanceCourse
            );

            tvCode = itemView.findViewById(
                    R.id.tvStudentAttendanceCode
            );

            tvDate = itemView.findViewById(
                    R.id.tvStudentAttendanceDate
            );

            tvStatus = itemView.findViewById(
                    R.id.tvStudentAttendanceStatus
            );
        }
    }
}
