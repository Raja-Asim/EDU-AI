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

public class FacultyApprovalAdapter extends RecyclerView.Adapter<FacultyApprovalAdapter.FacultyViewHolder> {

    private final List<DocumentSnapshot> facultyList;
    private final OnFacultyActionListener listener;

    public interface OnFacultyActionListener {
        void onApprove(DocumentSnapshot faculty);
        void onReject(DocumentSnapshot faculty);
    }

    public FacultyApprovalAdapter(
            List<DocumentSnapshot> facultyList,
            OnFacultyActionListener listener) {
        this.facultyList = facultyList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FacultyViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_faculty_approval, parent, false);

        return new FacultyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull FacultyViewHolder holder, int position) {

        DocumentSnapshot faculty = facultyList.get(position);

        String name = faculty.getString("fullName");
        String email = faculty.getString("email");
        String department = faculty.getString("department");

        if (name == null || name.trim().isEmpty()) {
            name = "Unknown Faculty";
        }

        if (email == null) {
            email = "Not available";
        }

        if (department == null || department.trim().isEmpty()) {
            department = "Not specified";
        }

        holder.tvName.setText(name);
        holder.tvEmail.setText(email);
        holder.tvDepartment.setText("Department: " + department);
        holder.tvInitial.setText(name.substring(0, 1).toUpperCase());

        holder.btnApprove.setOnClickListener(v ->
                listener.onApprove(faculty));

        holder.btnReject.setOnClickListener(v ->
                listener.onReject(faculty));
    }

    @Override
    public int getItemCount() {
        return facultyList.size();
    }

    static class FacultyViewHolder extends RecyclerView.ViewHolder {

        TextView tvInitial, tvName, tvEmail, tvDepartment;
        Button btnApprove, btnReject;

        FacultyViewHolder(@NonNull View itemView) {
            super(itemView);

            tvInitial = itemView.findViewById(R.id.tvFacultyInitial);
            tvName = itemView.findViewById(R.id.tvFacultyName);
            tvEmail = itemView.findViewById(R.id.tvFacultyEmail);
            tvDepartment = itemView.findViewById(R.id.tvFacultyDepartment);

            btnApprove = itemView.findViewById(R.id.btnApproveFaculty);
            btnReject = itemView.findViewById(R.id.btnRejectFaculty);
        }
    }

    public void updateList(List<DocumentSnapshot> newList) {
        facultyList.clear();
        facultyList.addAll(newList);
        notifyDataSetChanged();
    }
}
