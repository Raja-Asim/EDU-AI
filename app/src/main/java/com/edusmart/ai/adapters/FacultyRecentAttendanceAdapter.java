package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;

import java.util.ArrayList;
import java.util.List;

public class FacultyRecentAttendanceAdapter
        extends RecyclerView.Adapter<FacultyRecentAttendanceAdapter.SessionViewHolder> {

    private final List<AttendanceSession> sessions = new ArrayList<>();

    public static class AttendanceSession {

        public String courseName;
        public String courseCode;
        public String sessionDate;

        public int presentCount;
        public int absentCount;
        public int lateCount;

        public AttendanceSession(
                String courseName,
                String courseCode,
                String sessionDate,
                int presentCount,
                int absentCount,
                int lateCount) {

            this.courseName = courseName;
            this.courseCode = courseCode;
            this.sessionDate = sessionDate;
            this.presentCount = presentCount;
            this.absentCount = absentCount;
            this.lateCount = lateCount;
        }
    }

    public void setSessions(List<AttendanceSession> newSessions) {
        sessions.clear();
        sessions.addAll(newSessions);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_faculty_recent_attendance,
                        parent,
                        false
                );

        return new SessionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull SessionViewHolder holder,
            int position) {

        AttendanceSession session = sessions.get(position);

        holder.tvCourseName.setText(session.courseName);
        holder.tvCourseCode.setText(session.courseCode);
        holder.tvSessionDate.setText(session.sessionDate);

        holder.tvPresent.setText(
                "Present: " + session.presentCount
        );

        holder.tvAbsent.setText(
                "Absent: " + session.absentCount
        );

        holder.tvLate.setText(
                "Late: " + session.lateCount
        );
    }

    @Override
    public int getItemCount() {
        return sessions.size();
    }

    static class SessionViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvCourseName;
        TextView tvCourseCode;
        TextView tvSessionDate;

        TextView tvPresent;
        TextView tvAbsent;
        TextView tvLate;

        SessionViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourseName = itemView.findViewById(
                    R.id.tvRecentCourseName
            );

            tvCourseCode = itemView.findViewById(
                    R.id.tvRecentCourseCode
            );

            tvSessionDate = itemView.findViewById(
                    R.id.tvRecentSessionDate
            );

            tvPresent = itemView.findViewById(
                    R.id.tvRecentPresent
            );

            tvAbsent = itemView.findViewById(
                    R.id.tvRecentAbsent
            );

            tvLate = itemView.findViewById(
                    R.id.tvRecentLate
            );
        }
    }
}
