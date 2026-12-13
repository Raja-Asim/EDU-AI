package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.firebase.firestore.DocumentSnapshot;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class EnrollmentApprovalAdapter extends
        RecyclerView.Adapter<EnrollmentApprovalAdapter.ViewHolder> {

    public interface OnEnrollmentActionListener {
        void onApprove(DocumentSnapshot enrollment);
        void onReject(DocumentSnapshot enrollment);
    }

    private final List<DocumentSnapshot> enrollmentList;
    private final OnEnrollmentActionListener listener;

    public EnrollmentApprovalAdapter(
            List<DocumentSnapshot> enrollmentList,
            OnEnrollmentActionListener listener) {

        this.enrollmentList = new ArrayList<>(enrollmentList);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_enrollment_approval, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder, int position) {

        DocumentSnapshot enrollment = enrollmentList.get(position);

        holder.tvStudentName.setText(
                enrollment.getString("studentName") != null
                        ? enrollment.getString("studentName")
                        : "Unknown Student"
        );

        holder.tvCourseName.setText(
                enrollment.getString("courseName") != null
                        ? enrollment.getString("courseName")
                        : "Unknown Course"
        );

        holder.tvCourseCode.setText(
                enrollment.getString("courseCode") != null
                        ? enrollment.getString("courseCode")
                        : "N/A"
        );

        holder.tvDepartment.setText(
                enrollment.getString("department") != null
                        ? enrollment.getString("department")
                        : "N/A"
        );

        holder.btnApprove.setOnClickListener(v ->
                listener.onApprove(enrollment));

        holder.btnReject.setOnClickListener(v ->
                listener.onReject(enrollment));
    }

    @Override
    public int getItemCount() {
        return enrollmentList.size();
    }

    public void updateList(List<DocumentSnapshot> newList) {
        enrollmentList.clear();
        enrollmentList.addAll(newList);
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvStudentName;
        TextView tvCourseName;
        TextView tvCourseCode;
        TextView tvDepartment;

        MaterialButton btnApprove;
        MaterialButton btnReject;

        ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvStudentName = itemView.findViewById(R.id.tvEnrollmentStudentName);
            tvCourseName = itemView.findViewById(R.id.tvEnrollmentCourseName);
            tvCourseCode = itemView.findViewById(R.id.tvEnrollmentCourseCode);
            tvDepartment = itemView.findViewById(R.id.tvEnrollmentDepartment);

            btnApprove = itemView.findViewById(R.id.btnApproveEnrollment);
            btnReject = itemView.findViewById(R.id.btnRejectEnrollment);
        }
    }
}
