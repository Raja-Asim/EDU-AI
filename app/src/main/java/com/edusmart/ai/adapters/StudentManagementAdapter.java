package com.edusmart.ai.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class StudentManagementAdapter extends RecyclerView.Adapter<StudentManagementAdapter.StudentViewHolder> {

    public interface OnStudentClickListener {
        void onViewDetails(DocumentSnapshot student);
    }

    private final List<DocumentSnapshot> studentList;
    private final OnStudentClickListener listener;

    public StudentManagementAdapter(
            List<DocumentSnapshot> studentList,
            OnStudentClickListener listener
    ) {
        this.studentList = studentList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_management, parent, false);

        return new StudentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull StudentViewHolder holder,
            int position
    ) {
        DocumentSnapshot student = studentList.get(position);

        String name = student.getString("fullName");
        String registration = student.getString("registrationNumber");
        String email = student.getString("email");
        String status = student.getString("status");

        holder.tvStudentName.setText(
                name != null ? name : "Unnamed Student"
        );

        holder.tvRegistration.setText(
                "Registration: " +
                        (registration != null ? registration : "N/A")
        );

        holder.tvEmail.setText(
                email != null ? email : "No email available"
        );

        String displayStatus = status != null
                ? status.substring(0, 1).toUpperCase() + status.substring(1)
                : "Unknown";

        holder.tvStatus.setText(displayStatus);

        if ("approved".equalsIgnoreCase(status)) {
            holder.tvStatus.setTextColor(Color.parseColor("#15803D"));
        } else if ("pending".equalsIgnoreCase(status)) {
            holder.tvStatus.setTextColor(Color.parseColor("#D97706"));
        } else {
            holder.tvStatus.setTextColor(Color.parseColor("#DC2626"));
        }

        holder.btnViewDetails.setOnClickListener(v ->
                listener.onViewDetails(student)
        );
    }

    @Override
    public int getItemCount() {
        return studentList.size();
    }

    static class StudentViewHolder extends RecyclerView.ViewHolder {

        TextView tvStudentName;
        TextView tvRegistration;
        TextView tvEmail;
        TextView tvStatus;
        Button btnViewDetails;

        StudentViewHolder(@NonNull View itemView) {
            super(itemView);

            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvRegistration = itemView.findViewById(R.id.tvRegistration);
            tvEmail = itemView.findViewById(R.id.tvStudentEmail);
            tvStatus = itemView.findViewById(R.id.tvStudentStatus);
            btnViewDetails = itemView.findViewById(R.id.btnViewDetails);
        }
    }
}
