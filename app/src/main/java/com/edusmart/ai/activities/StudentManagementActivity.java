package com.edusmart.ai.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;

import com.edusmart.ai.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.edusmart.ai.adapters.StudentManagementAdapter;
import androidx.appcompat.app.AlertDialog;
import java.util.ArrayList;
import java.util.List;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.AdapterView;
import java.util.Locale;

public class StudentManagementActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private TextView tvTotalStudents;
    private TextView tvApprovedStudents;
    private TextView tvPendingStudents;
    private TextView tvEmptyStudents;

    private EditText etSearchStudents;
    private Spinner spinnerStudentStatus;
    private RecyclerView rvStudents;

    private StudentManagementAdapter studentAdapter;

    private final List<DocumentSnapshot> studentList = new ArrayList<>();
    private final List<DocumentSnapshot> filteredStudentList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_management);

        db = FirebaseFirestore.getInstance();

        tvTotalStudents = findViewById(R.id.tvTotalStudents);
        tvApprovedStudents = findViewById(R.id.tvApprovedStudents);
        tvPendingStudents = findViewById(R.id.tvPendingStudents);
        tvEmptyStudents = findViewById(R.id.tvEmptyStudents);

        etSearchStudents = findViewById(R.id.etSearchStudents);
        spinnerStudentStatus = findViewById(R.id.spinnerStudentStatus);
        rvStudents = findViewById(R.id.rvStudents);

        rvStudents.setLayoutManager(new LinearLayoutManager(this));

        studentAdapter = new StudentManagementAdapter(
                filteredStudentList,
                student -> {
                    Intent intent = new Intent(
                            StudentManagementActivity.this,
                            StudentDetailsActivity.class
                    );

                    intent.putExtra("studentId", student.getId());

                    startActivity(intent);
                }
        );

        rvStudents.setAdapter(studentAdapter);

        setupSearch();

        setupStatusFilter();

        loadStudents();
    }

    private void setupStatusFilter() {

        String[] statuses = {
                "All Students",
                "Pending",
                "Approved",
                "Rejected"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                statuses
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerStudentStatus.setAdapter(adapter);

        spinnerStudentStatus.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        applyStudentFilters();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );
    }

    private void loadStudents() {

        db.collection("users")
                .whereEqualTo("role", "student")
                .get()
                .addOnSuccessListener(snapshot -> {

                    studentList.clear();
                    studentList.addAll(snapshot.getDocuments());

                    updateStatistics();

                    filterStudents(etSearchStudents.getText().toString());

                    Toast.makeText(
                            this,
                            studentList.size() + " students loaded",
                            Toast.LENGTH_SHORT
                    ).show();

                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "Unable to load students: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    tvEmptyStudents.setText("Unable to load students");
                    tvEmptyStudents.setVisibility(View.VISIBLE);
                });
    }

    private void updateStatistics() {

        int total = studentList.size();
        int approved = 0;
        int pending = 0;

        for (DocumentSnapshot student : studentList) {

            String status = student.getString("status");

            if ("approved".equals(status)) {
                approved++;
            }

            if ("pending".equals(status)) {
                pending++;
            }
        }

        tvTotalStudents.setText(String.valueOf(total));
        tvApprovedStudents.setText(String.valueOf(approved));
        tvPendingStudents.setText(String.valueOf(pending));
    }

    private void showStudentDetails(DocumentSnapshot student) {

        String name = student.getString("fullName");
        String registration = student.getString("registrationNumber");
        String email = student.getString("email");
        String status = student.getString("status");

        String details =
                "Name: " + (name != null ? name : "N/A") +
                        "\n\nRegistration Number: " +
                        (registration != null ? registration : "N/A") +
                        "\n\nEmail: " + (email != null ? email : "N/A") +
                        "\n\nStatus: " + (status != null ? status : "Unknown");

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Student Details")
                .setMessage(details)
                .setNegativeButton("Close", null)
                .setNeutralButton("Delete Student", (dialog, which) -> {
                    confirmStudentDeletion(student);
                });

        if (!"approved".equalsIgnoreCase(status)) {
            builder.setPositiveButton("Approve", (dialog, which) -> {
                updateStudentStatus(student, "approved");
            });
        }

        if (!"rejected".equalsIgnoreCase(status)) {
            builder.setNeutralButton("Reject", (dialog, which) -> {
                confirmStudentRejection(student);
            });
        }

        builder.show();
    }

    private void confirmStudentRejection(DocumentSnapshot student) {

        new AlertDialog.Builder(this)
                .setTitle("Reject Student")
                .setMessage("Are you sure you want to reject this student's account?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reject", (dialog, which) -> {
                    updateStudentStatus(student, "rejected");
                })
                .show();
    }
    private void confirmStudentDeletion(DocumentSnapshot student) {

        String studentName = student.getString("fullName");

        new AlertDialog.Builder(this)
                .setTitle("Delete Student")
                .setMessage("Are you sure you want to delete "
                        + (studentName != null ? studentName : "this student")
                        + "'s profile?\n\nThis action cannot be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    deleteStudent(student);
                })
                .show();
    }
    private void deleteStudent(DocumentSnapshot student) {

        db.collection("users")
                .document(student.getId())
                .delete()
                .addOnSuccessListener(unused -> {

                    Toast.makeText(this,
                            "Student profile deleted successfully.",
                            Toast.LENGTH_SHORT).show();

                    loadStudents();
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(this,
                            "Deletion failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }


    private void updateStudentStatus(DocumentSnapshot student, String newStatus) {

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this,
                    "Admin session not found.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("users")
                .document(student.getId())
                .update(
                        "status", newStatus,
                        "reviewedBy", currentUser.getUid(),
                        "reviewedAt", FieldValue.serverTimestamp()
                )
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                            "Student " + newStatus + " successfully.",
                            Toast.LENGTH_SHORT).show();

                    loadStudents();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this,
                            "Failed to update student: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void setupSearch() {

        etSearchStudents.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                filterStudents(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void filterStudents(String query) {
        applyStudentFilters();
    }

    private void applyStudentFilters() {

        filteredStudentList.clear();

        String search = etSearchStudents.getText()
                .toString()
                .toLowerCase(Locale.ROOT)
                .trim();

        String selectedStatus = spinnerStudentStatus.getSelectedItem() != null
                ? spinnerStudentStatus.getSelectedItem().toString()
                : "All Students";

        for (DocumentSnapshot student : studentList) {

            String name = student.getString("fullName");
            String registration = student.getString("registrationNumber");
            String email = student.getString("email");
            String status = student.getString("status");

            boolean matchesSearch =
                    (name != null && name.toLowerCase(Locale.ROOT).contains(search))
                            || (registration != null && registration.toLowerCase(Locale.ROOT).contains(search))
                            || (email != null && email.toLowerCase(Locale.ROOT).contains(search));

            boolean matchesStatus =
                    selectedStatus.equals("All Students")
                            || (status != null && status.equalsIgnoreCase(selectedStatus));

            if (matchesSearch && matchesStatus) {
                filteredStudentList.add(student);
            }
        }

        studentAdapter.notifyDataSetChanged();

        if (filteredStudentList.isEmpty()) {
            tvEmptyStudents.setText("No matching students found");
            tvEmptyStudents.setVisibility(View.VISIBLE);
        } else {
            tvEmptyStudents.setVisibility(View.GONE);
        }
    }
}
