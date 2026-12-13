package com.edusmart.ai.adapters;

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

    private final List<StudentSubmission> submissions = new ArrayList<>();
    private final OnSubmissionClickListener listener;

    public FacultySubmissionAdapter(OnSubmissionClickListener listener) {
        this.listener = listener;
    }

    public void setSubmissions(List<StudentSubmission> newSubmissions) {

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
                .inflate(R.layout.item_faculty_submission, parent, false);

        return new SubmissionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull SubmissionViewHolder holder,
            int position) {

        StudentSubmission submission = submissions.get(position);

        String studentName = submission.getStudentName();

        if (studentName != null && !studentName.trim().isEmpty()) {
            holder.tvStudentId.setText(studentName);
        } else {
            holder.tvStudentId.setText(
                    "Student: " + submission.getStudentId()
            );
        }

        holder.tvStatus.setText(
                submission.getStatus() == null
                        ? "UNKNOWN"
                        : submission.getStatus().toUpperCase(Locale.getDefault())
        );

        if (submission.getSubmittedAt() != null) {

            String date = new SimpleDateFormat(
                    "dd MMM yyyy, hh:mm a",
                    Locale.getDefault()
            ).format(submission.getSubmittedAt().toDate());

            holder.tvDate.setText("Submitted: " + date);

        } else {
            holder.tvDate.setText("Submission date unavailable");
        }

        if (submission.getMarksObtained() != null) {
            holder.tvMarks.setText(
                    "Marks: " + submission.getMarksObtained()
            );
        } else {
            holder.tvMarks.setText("Not graded");
        }

        holder.btnOpen.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClick(submission);
            }
        });
    }

    @Override
    public int getItemCount() {
        return submissions.size();
    }

    static class SubmissionViewHolder extends RecyclerView.ViewHolder {

        TextView tvStudentId;
        TextView tvDate;
        TextView tvStatus;
        TextView tvMarks;
        MaterialButton btnOpen;

        SubmissionViewHolder(@NonNull View itemView) {
            super(itemView);

            tvStudentId = itemView.findViewById(R.id.tvSubmissionStudentId);
            tvDate = itemView.findViewById(R.id.tvSubmissionDate);
            tvStatus = itemView.findViewById(R.id.tvSubmissionItemStatus);
            tvMarks = itemView.findViewById(R.id.tvSubmissionItemMarks);
            btnOpen = itemView.findViewById(R.id.btnOpenSubmission);
        }
    }
}
