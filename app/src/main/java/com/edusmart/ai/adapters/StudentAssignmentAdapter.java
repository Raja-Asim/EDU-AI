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
import com.edusmart.ai.models.Assignment;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StudentAssignmentAdapter
        extends RecyclerView.Adapter<StudentAssignmentAdapter.AssignmentViewHolder> {

    public interface OnAssignmentClickListener {
        void onAssignmentClick(Assignment assignment);
    }

    private final List<Assignment> assignmentList;
    private final OnAssignmentClickListener listener;

    public StudentAssignmentAdapter(
            List<Assignment> assignmentList,
            OnAssignmentClickListener listener) {

        this.assignmentList = assignmentList != null
                ? assignmentList
                : new ArrayList<>();

        this.listener = listener;
    }

    @NonNull
    @Override
    public AssignmentViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_assignment, parent, false);

        return new AssignmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull AssignmentViewHolder holder,
            int position) {

        Assignment assignment = assignmentList.get(position);

        holder.tvCourseCode.setText(
                valueOrDefault(assignment.getCourseCode(), "N/A"));

        holder.tvTitle.setText(
                valueOrDefault(assignment.getTitle(), "Untitled Assignment"));

        holder.tvCourseName.setText(
                valueOrDefault(assignment.getCourseName(), "Course"));

        String difficulty = valueOrDefault(
                assignment.getDifficulty(), "Not specified");

        holder.tvDifficulty.setText(difficulty);
        applyDifficultyStyle(holder.tvDifficulty, difficulty);

        holder.tvType.setText(
                valueOrDefault(assignment.getAssignmentType(), "N/A"));

        holder.tvMarks.setText(
                assignment.getTotalMarks() + " Marks");

        if (assignment.getDueDate() != null) {

            SimpleDateFormat dateFormat =
                    new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

            Date dueDate = assignment.getDueDate().toDate();

            holder.tvDueDate.setText(dateFormat.format(dueDate));

        } else {
            holder.tvDueDate.setText("Not specified");
        }

        holder.btnView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAssignmentClick(assignment);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAssignmentClick(assignment);
            }
        });
    }

    private void applyDifficultyStyle(TextView textView, String difficulty) {

        String value = difficulty.toLowerCase(Locale.ROOT);

        int backgroundColor;
        int textColor;

        switch (value) {

            case "easy":
                backgroundColor = Color.parseColor("#E8F7EF");
                textColor = Color.parseColor("#15803D");
                break;

            case "medium":
            case "moderate":
                backgroundColor = Color.parseColor("#FFF5E5");
                textColor = Color.parseColor("#B45309");
                break;

            case "hard":
            case "difficult":
                backgroundColor = Color.parseColor("#FDECEC");
                textColor = Color.parseColor("#B91C1C");
                break;

            default:
                backgroundColor = Color.parseColor("#EEF2FF");
                textColor = Color.parseColor("#4338CA");
                break;
        }

        GradientDrawable background = new GradientDrawable();
        background.setColor(backgroundColor);
        background.setCornerRadius(24f);

        textView.setBackground(background);
        textView.setTextColor(textColor);
    }

    private String valueOrDefault(String value, String defaultValue) {
        return value != null && !value.trim().isEmpty()
                ? value.trim()
                : defaultValue;
    }

    @Override
    public int getItemCount() {
        return assignmentList.size();
    }

    static class AssignmentViewHolder extends RecyclerView.ViewHolder {

        TextView tvCourseCode;
        TextView tvTitle;
        TextView tvCourseName;
        TextView tvDifficulty;
        TextView tvType;
        TextView tvMarks;
        TextView tvDueDate;

        MaterialButton btnView;

        AssignmentViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourseCode = itemView.findViewById(
                    R.id.tvStudentAssignmentCourseCode);

            tvTitle = itemView.findViewById(
                    R.id.tvStudentAssignmentTitle);

            tvCourseName = itemView.findViewById(
                    R.id.tvStudentAssignmentCourseName);

            tvDifficulty = itemView.findViewById(
                    R.id.tvStudentAssignmentDifficulty);

            tvType = itemView.findViewById(
                    R.id.tvStudentAssignmentType);

            tvMarks = itemView.findViewById(
                    R.id.tvStudentAssignmentMarks);

            tvDueDate = itemView.findViewById(
                    R.id.tvStudentAssignmentDueDate);

            btnView = itemView.findViewById(
                    R.id.btnViewStudentAssignment);
        }
    }
}
