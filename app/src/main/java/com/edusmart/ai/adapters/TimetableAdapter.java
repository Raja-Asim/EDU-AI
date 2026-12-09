
package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.models.TimetableEntry;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class TimetableAdapter extends RecyclerView.Adapter<TimetableAdapter.TimetableViewHolder> {

    private final List<TimetableEntry> timetableList;
    private final OnDeleteClickListener deleteClickListener;
    private final OnEditClickListener editClickListener;

    public interface OnDeleteClickListener {
        void onDeleteClick(TimetableEntry entry);
    }

    public interface OnEditClickListener {
        void onEditClick(TimetableEntry entry);
    }

    public TimetableAdapter(
            List<TimetableEntry> timetableList,
            OnDeleteClickListener deleteClickListener,
            OnEditClickListener editClickListener
    ) {
        this.timetableList = timetableList;
        this.deleteClickListener = deleteClickListener;
        this.editClickListener = editClickListener;
    }

    @NonNull
    @Override
    public TimetableViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_timetable, parent, false);

        return new TimetableViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull TimetableViewHolder holder,
            int position
    ) {
        TimetableEntry entry = timetableList.get(position);

        holder.tvCourseName.setText(
                safeText(entry.getCourseName(), "Unnamed Course")
        );

        holder.tvCourseCode.setText(
                safeText(entry.getCourseCode(), "N/A")
        );

        holder.tvFacultyName.setText(
                "Faculty: " + safeText(entry.getFacultyName(), "Not assigned")
        );

        holder.tvDay.setText(
                safeText(entry.getDay(), "Day not set").toUpperCase()
        );

        String startTime = safeText(entry.getStartTime(), "--:--");
        String endTime = safeText(entry.getEndTime(), "--:--");

        holder.tvTime.setText(startTime + " - " + endTime);

        holder.tvRoom.setText(
                "Room: " + safeText(entry.getRoom(), "Not assigned")
        );

        holder.btnDeleteTimetable.setOnClickListener(v -> {
            if (deleteClickListener != null) {
                deleteClickListener.onDeleteClick(entry);
            }
        });

        holder.btnEditTimetable.setOnClickListener(v -> {
            if (editClickListener != null) {
                editClickListener.onEditClick(entry);
            }
        });
    }

    @Override
    public int getItemCount() {
        return timetableList == null ? 0 : timetableList.size();
    }

    private String safeText(String value, String fallback) {
        return value == null || value.trim().isEmpty()
                ? fallback
                : value.trim();
    }

    public static class TimetableViewHolder extends RecyclerView.ViewHolder {

        TextView tvCourseName;
        TextView tvCourseCode;
        TextView tvFacultyName;
        TextView tvDay;
        TextView tvTime;
        TextView tvRoom;

        MaterialButton btnDeleteTimetable;
        MaterialButton btnEditTimetable;

        public TimetableViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourseName = itemView.findViewById(R.id.tvCourseName);
            tvCourseCode = itemView.findViewById(R.id.tvCourseCode);
            tvFacultyName = itemView.findViewById(R.id.tvFacultyName);
            tvDay = itemView.findViewById(R.id.tvDay);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvRoom = itemView.findViewById(R.id.tvRoom);

            btnDeleteTimetable = itemView.findViewById(R.id.btnDeleteTimetable);
            btnEditTimetable = itemView.findViewById(R.id.btnEditTimetable);
        }
    }
}
