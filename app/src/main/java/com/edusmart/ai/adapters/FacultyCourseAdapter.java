package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FacultyCourseAdapter
        extends RecyclerView.Adapter<FacultyCourseAdapter.CourseViewHolder> {

    private final List<DocumentSnapshot> courseList = new ArrayList<>();

    public void setCourses(List<DocumentSnapshot> courses) {
        courseList.clear();
        courseList.addAll(courses);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CourseViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_faculty_course, parent, false);

        return new CourseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull CourseViewHolder holder,
            int position) {

        DocumentSnapshot document = courseList.get(position);

        String courseCode = document.getString("courseCode");
        String courseName = document.getString("courseName");
        String day = document.getString("day");
        String startTime = document.getString("startTime");
        String endTime = document.getString("endTime");
        String room = document.getString("room");

        holder.tvCourseCode.setText(
                courseCode != null ? courseCode : "N/A"
        );

        holder.tvCourseName.setText(
                courseName != null ? courseName : "Unnamed Course"
        );

        holder.tvCourseDay.setText(
                day != null ? day : "Not scheduled"
        );

        holder.tvCourseTime.setText(
                formatTime(startTime) + " - " + formatTime(endTime)
        );

        holder.tvCourseRoom.setText(
                room != null ? room : "Not assigned"
        );
    }

    private String formatTime(String time) {

        if (time == null || !time.matches("\\d{2}:\\d{2}")) {
            return "--:--";
        }

        try {
            String[] parts = time.split(":");

            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            String period = hour >= 12 ? "PM" : "AM";
            int displayHour = hour % 12;

            if (displayHour == 0) {
                displayHour = 12;
            }

            return String.format(
                    Locale.US,
                    "%02d:%02d %s",
                    displayHour,
                    minute,
                    period
            );

        } catch (Exception e) {
            return time;
        }
    }

    @Override
    public int getItemCount() {
        return courseList.size();
    }

    static class CourseViewHolder extends RecyclerView.ViewHolder {

        TextView tvCourseCode;
        TextView tvCourseName;
        TextView tvCourseDay;
        TextView tvCourseTime;
        TextView tvCourseRoom;

        public CourseViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourseCode = itemView.findViewById(R.id.tvCourseCode);
            tvCourseName = itemView.findViewById(R.id.tvCourseName);
            tvCourseDay = itemView.findViewById(R.id.tvCourseDay);
            tvCourseTime = itemView.findViewById(R.id.tvCourseTime);
            tvCourseRoom = itemView.findViewById(R.id.tvCourseRoom);
        }
    }
}
