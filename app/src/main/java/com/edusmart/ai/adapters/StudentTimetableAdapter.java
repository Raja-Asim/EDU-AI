package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.models.StudentTimetable;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentTimetableAdapter
        extends RecyclerView.Adapter<StudentTimetableAdapter.TimetableViewHolder> {

    private final List<StudentTimetable> timetableList = new ArrayList<>();

    public void setTimetableList(List<StudentTimetable> list) {
        timetableList.clear();

        if (list != null) {
            timetableList.addAll(list);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TimetableViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_timetable, parent, false);

        return new TimetableViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull TimetableViewHolder holder,
            int position) {

        StudentTimetable timetable = timetableList.get(position);

        holder.tvCourseCode.setText(safeText(timetable.getCourseCode()));
        holder.tvCourseName.setText(safeText(timetable.getCourseName()));

        holder.tvFaculty.setText(
                "Faculty: " + safeText(timetable.getFacultyName())
        );

        holder.tvTime.setText(
                formatTime(timetable.getStartTime())
                        + " - "
                        + formatTime(timetable.getEndTime())
        );

        holder.tvRoom.setText(safeText(timetable.getRoom()));
    }

    @Override
    public int getItemCount() {
        return timetableList.size();
    }

    private String safeText(String value) {
        return value == null || value.trim().isEmpty()
                ? "Not available"
                : value.trim();
    }

    private String formatTime(String time) {

        if (time == null || time.trim().isEmpty()) {
            return "--:--";
        }

        try {
            SimpleDateFormat inputFormat =
                    new SimpleDateFormat("HH:mm", Locale.US);

            SimpleDateFormat outputFormat =
                    new SimpleDateFormat("hh:mm a", Locale.US);

            return outputFormat.format(inputFormat.parse(time));

        } catch (Exception e) {
            return time;
        }
    }

    static class TimetableViewHolder extends RecyclerView.ViewHolder {

        TextView tvCourseCode;
        TextView tvCourseName;
        TextView tvFaculty;
        TextView tvTime;
        TextView tvRoom;

        public TimetableViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourseCode = itemView.findViewById(
                    R.id.tvStudentTimetableCourseCode
            );

            tvCourseName = itemView.findViewById(
                    R.id.tvStudentTimetableCourseName
            );

            tvFaculty = itemView.findViewById(
                    R.id.tvStudentTimetableFaculty
            );

            tvTime = itemView.findViewById(
                    R.id.tvStudentTimetableTime
            );

            tvRoom = itemView.findViewById(
                    R.id.tvStudentTimetableRoom
            );
        }
    }
}
