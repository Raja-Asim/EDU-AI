
package com.edusmart.ai.activities;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import android.app.AlertDialog;
import android.view.View;
import android.widget.Button;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StudentDetailsActivity extends AppCompatActivity {

    private TextView tvStudentInitial;
    private TextView tvStudentName;
    private TextView tvStudentStatus;
    private TextView tvDetailName;
    private TextView tvDetailRegistration;
    private TextView tvDetailEmail;

    private FirebaseFirestore db;
    private String studentId;

    private Button btnApproveStudent;
    private Button btnRejectStudent;
    private Button btnDeleteStudent;

    private TextView tvDetailCreatedAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_details);

        db = FirebaseFirestore.getInstance();

        tvStudentInitial = findViewById(R.id.tvStudentInitial);
        tvStudentName = findViewById(R.id.tvStudentName);
        tvStudentStatus = findViewById(R.id.tvStudentStatus);
        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailRegistration = findViewById(R.id.tvDetailRegistration);
        tvDetailEmail = findViewById(R.id.tvDetailEmail);
        btnApproveStudent = findViewById(R.id.btnApproveStudent);
        btnRejectStudent = findViewById(R.id.btnRejectStudent);
        btnDeleteStudent = findViewById(R.id.btnDeleteStudent);
        tvDetailCreatedAt = findViewById(R.id.tvDetailCreatedAt);

        btnApproveStudent.setOnClickListener(v ->
                updateStudentStatus("approved"));

        btnRejectStudent.setOnClickListener(v ->
                confirmRejection());

        btnDeleteStudent.setOnClickListener(v ->
                confirmDeletion());

        studentId = getIntent().getStringExtra("studentId");

        if (studentId == null || studentId.trim().isEmpty()) {
            Toast.makeText(this,
                    "Student ID not found.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        loadStudentDetails();
    }

    private void loadStudentDetails() {

        db.collection("users")
                .document(studentId)
                .get()
                .addOnSuccessListener(this, document -> {

                    if (!document.exists()) {
                        Toast.makeText(this,
                                "Student profile not found.",
                                Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    displayStudentDetails(document);
                })
                .addOnFailureListener(this, e -> {
                    Toast.makeText(this,
                            "Failed to load student: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void displayStudentDetails(DocumentSnapshot student) {

        String name = student.getString("fullName");
        String registration = student.getString("registrationNumber");
        String email = student.getString("email");
        String status = student.getString("status");

        if (name == null) name = "Unknown Student";
        if (registration == null) registration = "N/A";
        if (email == null) email = "N/A";
        if (status == null) status = "Unknown";

        tvStudentName.setText(name);
        tvStudentInitial.setText(
                name.substring(0, 1).toUpperCase()
        );

        tvStudentStatus.setText(status.toUpperCase());

        tvDetailName.setText(name);
        tvDetailRegistration.setText(registration);
        tvDetailEmail.setText(email);
        Object createdAt = student.get("createdAt");

        if (createdAt instanceof com.google.firebase.Timestamp) {

            Date createdDate =
                    ((com.google.firebase.Timestamp) createdAt).toDate();

            SimpleDateFormat dateFormat =
                    new SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault());

            tvDetailCreatedAt.setText(dateFormat.format(createdDate));

        } else {
            tvDetailCreatedAt.setText("Not available");
        }
        btnApproveStudent.setVisibility(
                "approved".equalsIgnoreCase(status)
                        ? View.GONE : View.VISIBLE
        );

        btnRejectStudent.setVisibility(
                "rejected".equalsIgnoreCase(status)
                        ? View.GONE : View.VISIBLE
        );
    }

    private void updateStudentStatus(String newStatus) {

        FirebaseUser admin = FirebaseAuth.getInstance().getCurrentUser();

        if (admin == null) {
            Toast.makeText(this, "Admin session not found.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("users")
                .document(studentId)
                .update(
                        "status", newStatus,
                        "reviewedBy", admin.getUid(),
                        "reviewedAt", FieldValue.serverTimestamp()
                )
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                            "Student " + newStatus + " successfully.",
                            Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Update failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    private void confirmRejection() {

        new AlertDialog.Builder(this)
                .setTitle("Reject Student")
                .setMessage("Are you sure you want to reject this student?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reject", (dialog, which) ->
                        updateStudentStatus("rejected"))
                .show();
    }

    private void confirmDeletion() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Student")
                .setMessage("Are you sure you want to permanently delete this student profile?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) ->
                        deleteStudent())
                .show();
    }

    private void deleteStudent() {

        db.collection("users")
                .document(studentId)
                .delete()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                            "Student profile deleted.",
                            Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Deletion failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

}
