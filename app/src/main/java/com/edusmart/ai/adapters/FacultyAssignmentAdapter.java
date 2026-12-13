package com.edusmart.ai.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.models.Assignment;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FacultyAssignmentAdapter
        extends RecyclerView.Adapter<FacultyAssignmentAdapter.AssignmentViewHolder> {

    public interface OnDeleteClickListener {
        void onDeleteClick(Assignment assignment);
    }

    public interface OnReviewClickListener {
        void onReviewClick(Assignment assignment);
    }

    private final List<Assignment> assignments = new ArrayList<>();

    private final OnDeleteClickListener deleteListener;
    private final OnReviewClickListener reviewListener;

    public FacultyAssignmentAdapter(OnDeleteClickListener deleteListener) {
        this(deleteListener, null);
    }

    public FacultyAssignmentAdapter(
            OnDeleteClickListener deleteListener,
            OnReviewClickListener reviewListener) {

        this.deleteListener = deleteListener;
        this.reviewListener = reviewListener;
    }

    public void setAssignments(List<Assignment> newAssignments) {

        assignments.clear();

        if (newAssignments != null) {
            assignments.addAll(newAssignments);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AssignmentViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_faculty_assignment, parent, false);

        return new AssignmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull AssignmentViewHolder holder,
            int position) {

        Assignment assignment = assignments.get(position);

        holder.tvCourseCode.setText(assignment.getCourseCode());
        holder.tvStatus.setText(
                assignment.getStatus() == null
                        ? "UNKNOWN"
                        : assignment.getStatus().toUpperCase(Locale.getDefault())
        );

        holder.tvTopic.setText(assignment.getTopic());
        holder.tvCourseName.setText(assignment.getCourseName());
        holder.tvType.setText(assignment.getAssignmentType());

        holder.tvMarks.setText(
                String.format(
                        Locale.getDefault(),
                        "%d Marks",
                        assignment.getTotalMarks()
                )
        );

        holder.tvDifficulty.setText(
                "Difficulty: " + assignment.getDifficulty()
        );

        boolean isPublished = "published".equalsIgnoreCase(
                assignment.getStatus()
        );

        if (isPublished) {
            holder.tvStatus.setBackgroundColor(Color.parseColor("#E8F5E9"));
            holder.tvStatus.setTextColor(Color.parseColor("#2E7D32"));
        } else {
            holder.tvStatus.setBackgroundColor(Color.parseColor("#FFF4DF"));
            holder.tvStatus.setTextColor(Color.parseColor("#BF360C"));
        }

        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDeleteClick(assignment);
            }
        });

        holder.btnReview.setVisibility(
                isPublished ? View.VISIBLE : View.GONE
        );

        holder.btnReview.setOnClickListener(v -> {
            if (reviewListener != null) {
                reviewListener.onReviewClick(assignment);
            }
        });
    }

    @Override
    public int getItemCount() {
        return assignments.size();
    }

    static class AssignmentViewHolder extends RecyclerView.ViewHolder {

        TextView tvCourseCode;
        TextView tvStatus;
        TextView tvTopic;
        TextView tvCourseName;
        TextView tvType;
        TextView tvMarks;
        TextView tvDifficulty;

        MaterialButton btnDelete;
        MaterialButton btnReview;

        AssignmentViewHolder(@NonNull View itemView) {
            super(itemView);

            tvCourseCode = itemView.findViewById(R.id.tvAssignmentCourseCode);
            tvStatus = itemView.findViewById(R.id.tvAssignmentStatus);
            tvTopic = itemView.findViewById(R.id.tvAssignmentTopic);
            tvCourseName = itemView.findViewById(R.id.tvAssignmentCourseName);
            tvType = itemView.findViewById(R.id.tvAssignmentType);
            tvMarks = itemView.findViewById(R.id.tvAssignmentMarks);
            tvDifficulty = itemView.findViewById(R.id.tvAssignmentDifficulty);

            btnDelete = itemView.findViewById(R.id.btnDeleteAssignment);
            btnReview = itemView.findViewById(R.id.btnReviewSubmissions);
        }
    }
}
