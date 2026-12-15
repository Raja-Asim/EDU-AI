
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
import com.edusmart.ai.models.StudentSubmission;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FacultySubmissionAdapter
        extends RecyclerView.Adapter<FacultySubmissionAdapter.SubmissionViewHolder> {

    public interface OnSubmissionClickListener {
        void onClick(StudentSubmission submission);
    }

    private final List<StudentSubmission> submissions =
            new ArrayList<>();

    private final OnSubmissionClickListener listener;

    public FacultySubmissionAdapter(
            OnSubmissionClickListener listener) {

        this.listener = listener;
    }

    public void setSubmissions(
            List<StudentSubmission> newSubmissions) {

        submissions.clear();

        if (newSubmissions != null) {
            submissions.addAll(newSubmissions);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SubmissionViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_faculty_submission,
                        parent,
                        false
                );

        return new SubmissionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull SubmissionViewHolder holder,
            int position) {

        StudentSubmission submission =
                submissions.get(position);

        // ==========================================
        // STUDENT INFORMATION
        // ==========================================

        String studentName = submission.getStudentName();
        String registrationNumber =
                submission.getRegistrationNumber();

        StringBuilder studentInfo = new StringBuilder();

        if (studentName != null
                && !studentName.trim().isEmpty()) {

            studentInfo.append(studentName.trim());

        } else {

            studentInfo.append("Student");
        }

        if (registrationNumber != null
                && !registrationNumber.trim().isEmpty()) {

            studentInfo.append("\nRegistration No: ")
                    .append(registrationNumber.trim());

        } else if (submission.getStudentId() != null) {

            studentInfo.append("\nStudent ID: ")
                    .append(submission.getStudentId());
        }

        holder.tvStudentId.setText(studentInfo.toString());

        // ==========================================
        // SUBMISSION STATUS
        // ==========================================

        String status = submission.getStatus();

        if (status == null || status.trim().isEmpty()) {
            status = "unknown";
        }

        String normalizedStatus =
                status.toLowerCase(Locale.ROOT);

        switch (normalizedStatus) {

            case "graded":

                holder.tvStatus.setText("GRADED");

                setStatusBackground(
                        holder.tvStatus,
                        "#E8F7EF",
                        "#15803D"
                );

                break;

            case "submitted":

                holder.tvStatus.setText("SUBMITTED");

                setStatusBackground(
                        holder.tvStatus,
                        "#EAF1FF",
                        "#2563EB"
                );

                break;

            case "pending":

                holder.tvStatus.setText("PENDING");

                setStatusBackground(
                        holder.tvStatus,
                        "#FFF5E5",
                        "#B45309"
                );

                break;

            default:

                holder.tvStatus.setText(
                        status.toUpperCase(Locale.ROOT)
                );

                setStatusBackground(
                        holder.tvStatus,
                        "#EEF2F7",
                        "#64748B"
                );

                break;
        }

        // ==========================================
        // SUBMISSION DATE
        // ==========================================

        if (submission.getSubmittedAt() != null) {

            String date = new SimpleDateFormat(
                    "dd MMM yyyy, hh:mm a",
                    Locale.getDefault()
            ).format(
                    submission.getSubmittedAt().toDate()
            );

            holder.tvDate.setText("Submitted: " + date);

        } else {

            holder.tvDate.setText(
                    "Submission date unavailable"
            );
        }

        // ==========================================
        // MARKS
        // ==========================================

        if (submission.getMarksObtained() != null) {

            holder.tvMarks.setText(
                    "Marks awarded: "
                            + submission.getMarksObtained()
            );

        } else {

            holder.tvMarks.setText(
                    "Awaiting evaluation"
            );
        }

        // ==========================================
        // ACTION BUTTON
        // ==========================================

        holder.btnOpen.setText(
                "graded".equalsIgnoreCase(status)
                        ? "View Result"
                        : "Review Submission"
        );

        holder.btnOpen.setOnClickListener(v -> {

            if (listener != null) {
                listener.onClick(submission);
            }
        });

        holder.itemView.setOnClickListener(v -> {

            if (listener != null) {
                listener.onClick(submission);
            }
        });
    }

    // ==========================================
    // STATUS BACKGROUND
    // ==========================================

    private void setStatusBackground(
            TextView textView,
            String backgroundColor,
            String textColor) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setShape(
                GradientDrawable.RECTANGLE
        );

        drawable.setColor(
                Color.parseColor(backgroundColor)
        );

        drawable.setCornerRadius(
                12 * textView.getResources()
                        .getDisplayMetrics().density
        );

        textView.setBackground(drawable);

        textView.setTextColor(
                Color.parseColor(textColor)
        );
    }

    // ==========================================
    // ITEM COUNT
    // ==========================================

    @Override
    public int getItemCount() {
        return submissions.size();
    }

    // ==========================================
    // VIEW HOLDER
    // ==========================================

    static class SubmissionViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvStudentId;
        TextView tvDate;
        TextView tvStatus;
        TextView tvMarks;

        MaterialButton btnOpen;

        SubmissionViewHolder(
                @NonNull View itemView) {

            super(itemView);

            tvStudentId = itemView.findViewById(
                    R.id.tvSubmissionStudentId
            );

            tvDate = itemView.findViewById(
                    R.id.tvSubmissionDate
            );

            tvStatus = itemView.findViewById(
                    R.id.tvSubmissionItemStatus
            );

            tvMarks = itemView.findViewById(
                    R.id.tvSubmissionItemMarks
            );

            btnOpen = itemView.findViewById(
                    R.id.btnOpenSubmission
            );
        }
    }
}
