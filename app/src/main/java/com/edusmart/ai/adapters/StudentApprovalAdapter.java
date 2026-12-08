package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;

public class StudentApprovalAdapter extends RecyclerView.Adapter<StudentApprovalAdapter.StudentViewHolder> {

    private final List<DocumentSnapshot> students;
    private final OnStudentActionListener listener;

    public interface OnStudentActionListener {
        void onApprove(DocumentSnapshot student);
        void onReject(DocumentSnapshot student);
    }

    public StudentApprovalAdapter(
            List<DocumentSnapshot> students,
            OnStudentActionListener listener) {

        this.students = students;
        this.listener = listener;
    }

    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_approval, parent, false);

        return new StudentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull StudentViewHolder holder, int position) {

        DocumentSnapshot student = students.get(position);

        String name = student.getString("fullName");
        String regNumber = student.getString("registrationNumber");
        String email = student.getString("email");

        if (name == null || name.trim().isEmpty()) {
            name = "Unknown Student";
        }

        if (regNumber == null) {
            regNumber = "Not available";
        }

        if (email == null) {
            email = "Not available";
        }

        holder.tvStudentName.setText(name);
        holder.tvStudentRegNumber.setText(regNumber);
        holder.tvStudentEmail.setText(email);

        holder.tvStudentInitial.setText(
                name.substring(0, 1).toUpperCase()
        );

        holder.btnApprove.setOnClickListener(v ->
                listener.onApprove(student));

        holder.btnReject.setOnClickListener(v ->
                listener.onReject(student));
    }

    public void updateList(List<DocumentSnapshot> newList) {
        students.clear();
        students.addAll(newList);
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return students.size();
    }

    static class StudentViewHolder extends RecyclerView.ViewHolder {

        TextView tvStudentInitial;
        TextView tvStudentName;
        TextView tvStudentRegNumber;
        TextView tvStudentEmail;

        Button btnApprove;
        Button btnReject;

        StudentViewHolder(@NonNull View itemView) {
            super(itemView);

            tvStudentInitial = itemView.findViewById(R.id.tvStudentInitial);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvStudentRegNumber = itemView.findViewById(R.id.tvStudentRegNumber);
            tvStudentEmail = itemView.findViewById(R.id.tvStudentEmail);

            btnApprove = itemView.findViewById(R.id.btnApproveStudent);
            btnReject = itemView.findViewById(R.id.btnRejectStudent);
        }
    }
}
