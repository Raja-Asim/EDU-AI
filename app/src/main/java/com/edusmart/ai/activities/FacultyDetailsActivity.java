package com.edusmart.ai.activities;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import android.app.AlertDialog;
import android.widget.Button;

public class FacultyDetailsActivity extends AppCompatActivity {

    private TextView tvFacultyDetailInitial;
    private TextView tvFacultyDetailName;
    private TextView tvFacultyDetailStatus;
    private TextView tvFacultyDetailFullName;
    private TextView tvFacultyDetailId;
    private TextView tvFacultyDetailEmail;
    private TextView tvFacultyDetailDepartment;

    private FirebaseFirestore db;
    private String facultyDocumentId;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_details);

        db = FirebaseFirestore.getInstance();

        facultyDocumentId = getIntent().getStringExtra("facultyId");

        initializeViews();
        findViewById(R.id.btnApproveFaculty).setOnClickListener(v -> approveFaculty());

        findViewById(R.id.btnRejectFaculty).setOnClickListener(v -> rejectFaculty());

        findViewById(R.id.btnDeleteFaculty).setOnClickListener(v -> deleteFaculty());

        if (facultyDocumentId == null || facultyDocumentId.trim().isEmpty()) {
            Toast.makeText(this, "Faculty ID is missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadFacultyDetails();
    }

    private void initializeViews() {

        tvFacultyDetailInitial = findViewById(R.id.tvFacultyDetailInitial);
        tvFacultyDetailName = findViewById(R.id.tvFacultyDetailName);
        tvFacultyDetailStatus = findViewById(R.id.tvFacultyDetailStatus);

        tvFacultyDetailFullName = findViewById(R.id.tvFacultyDetailFullName);
        tvFacultyDetailId = findViewById(R.id.tvFacultyDetailId);
        tvFacultyDetailEmail = findViewById(R.id.tvFacultyDetailEmail);
        tvFacultyDetailDepartment = findViewById(R.id.tvFacultyDetailDepartment);
    }

    private void loadFacultyDetails() {

        db.collection("users")
                .document(facultyDocumentId)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()
                            || !"faculty".equals(document.getString("role"))) {

                        Toast.makeText(
                                this,
                                "Faculty profile not found",
                                Toast.LENGTH_SHORT
                        ).show();

                        finish();
                        return;
                    }

                    displayFacultyDetails(document);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Unable to load faculty details: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void displayFacultyDetails(DocumentSnapshot document) {

        String name = document.getString("fullName");
        String facultyId = document.getString("facultyId");
        String email = document.getString("email");
        String department = document.getString("department");
        String status = document.getString("status");

        name = name == null ? "Unknown Faculty" : name;

        tvFacultyDetailInitial.setText(
                name.isEmpty() ? "F" :
                        name.substring(0, 1).toUpperCase()
        );

        tvFacultyDetailName.setText(name);
        tvFacultyDetailFullName.setText(name);

        tvFacultyDetailId.setText(
                facultyId == null ? "Not provided" : facultyId
        );

        tvFacultyDetailEmail.setText(
                email == null ? "Not provided" : email
        );

        tvFacultyDetailDepartment.setText(
                department == null ? "Not provided" : department
        );

        tvFacultyDetailStatus.setText(
                status == null ? "UNKNOWN" : status.toUpperCase()
        );
    }

    private void approveFaculty() {

        new AlertDialog.Builder(this)
                .setTitle("Approve Faculty")
                .setMessage("Are you sure you want to approve this faculty account?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Approve", (dialog, which) -> {

                    String adminUid = FirebaseAuth.getInstance()
                            .getCurrentUser().getUid();

                    db.collection("users")
                            .document(facultyDocumentId)
                            .update(
                                    "status", "approved",
                                    "reviewedBy", adminUid,
                                    "reviewedAt", FieldValue.serverTimestamp()
                            )
                            .addOnSuccessListener(unused -> {

                                tvFacultyDetailStatus.setText("APPROVED");

                                Toast.makeText(
                                        this,
                                        "Faculty approved successfully",
                                        Toast.LENGTH_SHORT
                                ).show();

                                finish();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(
                                            this,
                                            "Approval failed: " + e.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show()
                            );
                })
                .show();
    }

    private void rejectFaculty() {

        new AlertDialog.Builder(this)
                .setTitle("Reject Faculty")
                .setMessage("Are you sure you want to reject this faculty account?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reject", (dialog, which) -> {

                    String adminUid = FirebaseAuth.getInstance()
                            .getCurrentUser().getUid();

                    db.collection("users")
                            .document(facultyDocumentId)
                            .update(
                                    "status", "rejected",
                                    "reviewedBy", adminUid,
                                    "reviewedAt", FieldValue.serverTimestamp()
                            )
                            .addOnSuccessListener(unused -> {

                                tvFacultyDetailStatus.setText("REJECTED");

                                Toast.makeText(
                                        this,
                                        "Faculty rejected successfully",
                                        Toast.LENGTH_SHORT
                                ).show();

                                finish();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(
                                            this,
                                            "Rejection failed: " + e.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show()
                            );
                })
                .show();
    }

    private void deleteFaculty() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Faculty Profile")
                .setMessage(
                        "Are you sure you want to permanently delete this faculty profile from Firestore?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    db.collection("users")
                            .document(facultyDocumentId)
                            .delete()
                            .addOnSuccessListener(unused -> {

                                Toast.makeText(
                                        this,
                                        "Faculty profile deleted successfully",
                                        Toast.LENGTH_SHORT
                                ).show();

                                finish();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(
                                            this,
                                            "Deletion failed: " + e.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show()
                            );
                })
                .show();
    }



}
