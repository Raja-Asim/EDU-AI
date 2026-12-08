package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.models.Faculty;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class FacultyManagementAdapter
        extends RecyclerView.Adapter<FacultyManagementAdapter.FacultyViewHolder> {

    public interface OnFacultyClickListener {
        void onViewDetails(Faculty faculty);
    }

    private final List<Faculty> facultyList;
    private final OnFacultyClickListener listener;

    public FacultyManagementAdapter(
            List<Faculty> facultyList,
            OnFacultyClickListener listener) {
        this.facultyList = facultyList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FacultyViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_faculty_management, parent, false);

        return new FacultyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull FacultyViewHolder holder, int position) {

        Faculty faculty = facultyList.get(position);

        String name = faculty.getFullName() == null
                ? "Unknown Faculty" : faculty.getFullName();

        holder.tvFacultyInitial.setText(
                name.isEmpty() ? "F" :
                        name.substring(0, 1).toUpperCase());

        holder.tvFacultyName.setText(name);
        holder.tvFacultyId.setText("Faculty ID: " +
                safeText(faculty.getFacultyId()));

        holder.tvFacultyEmail.setText(
                safeText(faculty.getEmail()));

        holder.tvFacultyDepartment.setText(
                "Department: " + safeText(faculty.getDepartment()));

        String status = safeText(faculty.getStatus()).toUpperCase();
        holder.tvFacultyStatus.setText(status);

        holder.btnViewFaculty.setOnClickListener(v -> {
            if (listener != null) {
                listener.onViewDetails(faculty);
            }
        });
    }

    private String safeText(String value) {
        return value == null || value.trim().isEmpty()
                ? "Not provided" : value;
    }

    @Override
    public int getItemCount() {
        return facultyList.size();
    }

    static class FacultyViewHolder extends RecyclerView.ViewHolder {

        TextView tvFacultyInitial;
        TextView tvFacultyName;
        TextView tvFacultyId;
        TextView tvFacultyEmail;
        TextView tvFacultyDepartment;
        TextView tvFacultyStatus;
        MaterialButton btnViewFaculty;

        public FacultyViewHolder(@NonNull View itemView) {
            super(itemView);

            tvFacultyInitial = itemView.findViewById(R.id.tvFacultyInitial);
            tvFacultyName = itemView.findViewById(R.id.tvFacultyName);
            tvFacultyId = itemView.findViewById(R.id.tvFacultyId);
            tvFacultyEmail = itemView.findViewById(R.id.tvFacultyEmail);
            tvFacultyDepartment = itemView.findViewById(R.id.tvFacultyDepartment);
            tvFacultyStatus = itemView.findViewById(R.id.tvFacultyStatus);
            btnViewFaculty = itemView.findViewById(R.id.btnViewFaculty);
        }
    }
}
