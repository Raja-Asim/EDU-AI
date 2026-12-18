
package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AttendanceStudentAdapter
        extends RecyclerView.Adapter<AttendanceStudentAdapter.AttendanceViewHolder> {

    public interface OnStatusChangedListener {
        void onStatusChanged(String studentId, String status);
    }

    private final List<DocumentSnapshot> students = new ArrayList<>();
    private final Map<String, String> attendanceStatuses = new LinkedHashMap<>();
    private final Map<String, String> enrollmentIds = new LinkedHashMap<>();

    private final OnStatusChangedListener listener;

    public AttendanceStudentAdapter(OnStatusChangedListener listener) {
        this.listener = listener;
    }

    public void setStudents(List<DocumentSnapshot> newStudents) {

        students.clear();
        attendanceStatuses.clear();
        enrollmentIds.clear();

        Set<String> seenAliases = new LinkedHashSet<>();

        for (DocumentSnapshot document : newStudents) {

            String studentId = clean(document.getString("studentId"));

            if (studentId.isEmpty()) {
                studentId = clean(document.getString("registrationNumber"));
            }

            if (studentId.isEmpty()) {
                continue;
            }

            List<String> aliases = new ArrayList<>();

            addAlias(aliases, document.getString("studentUid"));
            addAlias(aliases, document.getString("uid"));
            addAlias(aliases, document.getString("userId"));
            addAlias(aliases, document.getString("authUid"));
            addAlias(aliases, document.getString("email"));
            addAlias(aliases, document.getString("registrationNumber"));
            addAlias(aliases, document.getString("studentId"));

            boolean duplicate = false;

            for (String alias : aliases) {
                if (seenAliases.contains(alias)) {
                    duplicate = true;
                    break;
                }
            }

            if (duplicate) {
                continue;
            }

            students.add(document);

            for (String alias : aliases) {
                seenAliases.add(alias);
            }

            enrollmentIds.put(studentId, document.getId());
        }

        notifyDataSetChanged();
    }

    private void addAlias(List<String> aliases, String value) {
        String cleaned = clean(value);

        if (!cleaned.isEmpty()) {
            aliases.add(cleaned.toLowerCase());
        }
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    public List<DocumentSnapshot> getUniqueStudents() {
        return new ArrayList<>(students);
    }

    public String getEnrollmentId(String studentId) {
        return enrollmentIds.get(studentId);
    }

    public Map<String, String> getAttendanceStatuses() {
        return new LinkedHashMap<>(attendanceStatuses);
    }

    public int getMarkedCount() {
        return attendanceStatuses.size();
    }

    @NonNull
    @Override
    public AttendanceViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_attendance_student, parent, false);

        return new AttendanceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull AttendanceViewHolder holder,
            int position) {

        DocumentSnapshot student = students.get(position);

        String studentId = clean(student.getString("studentId"));

        if (studentId.isEmpty()) {
            studentId = clean(student.getString("registrationNumber"));
        }

        String studentName = clean(student.getString("studentName"));

        if (studentName.isEmpty()) {
            studentName = "Unnamed Student";
        }

        holder.tvStudentName.setText(studentName);
        holder.tvStudentId.setText(studentId);

        holder.tvStudentInitial.setText(
                studentName.substring(0, 1).toUpperCase()
        );

        holder.toggleGroup.clearOnButtonCheckedListeners();
        holder.toggleGroup.clearChecked();

        String savedStatus = attendanceStatuses.get(studentId);

        if ("Present".equals(savedStatus)) {
            holder.toggleGroup.check(R.id.btnPresent);
        } else if ("Absent".equals(savedStatus)) {
            holder.toggleGroup.check(R.id.btnAbsent);
        } else if ("Late".equals(savedStatus)) {
            holder.toggleGroup.check(R.id.btnLate);
        }

        final String finalStudentId = studentId;

        holder.toggleGroup.addOnButtonCheckedListener(
                (group, checkedId, isChecked) -> {

                    if (!isChecked) {
                        return;
                    }

                    String status;

                    if (checkedId == R.id.btnPresent) {
                        status = "Present";
                    } else if (checkedId == R.id.btnAbsent) {
                        status = "Absent";
                    } else if (checkedId == R.id.btnLate) {
                        status = "Late";
                    } else {
                        return;
                    }

                    attendanceStatuses.put(finalStudentId, status);

                    if (listener != null) {
                        listener.onStatusChanged(finalStudentId, status);
                    }
                }
        );
    }

    @Override
    public int getItemCount() {
        return students.size();
    }

    static class AttendanceViewHolder extends RecyclerView.ViewHolder {

        TextView tvStudentInitial;
        TextView tvStudentName;
        TextView tvStudentId;
        MaterialButtonToggleGroup toggleGroup;

        AttendanceViewHolder(@NonNull View itemView) {
            super(itemView);

            tvStudentInitial =
                    itemView.findViewById(R.id.tvStudentInitial);

            tvStudentName =
                    itemView.findViewById(R.id.tvAttendanceStudentName);

            tvStudentId =
                    itemView.findViewById(R.id.tvAttendanceStudentId);

            toggleGroup =
                    itemView.findViewById(R.id.toggleAttendanceStatus);
        }
    }
}
