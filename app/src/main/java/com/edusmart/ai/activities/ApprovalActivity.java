package com.edusmart.ai.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.StudentApprovalAdapter;
import com.edusmart.ai.adapters.EnrollmentApprovalAdapter;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApprovalActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    // Registration approval views
    private TextView tvApprovalCount;
    private TextView tvEmptyApprovals;
    private EditText etSearchApproval;
    private RecyclerView rvApprovals;

    private StudentApprovalAdapter studentAdapter;
    private final List<DocumentSnapshot> studentList = new ArrayList<>();

    // Enrollment approval views
    private TextView tvEnrollmentApprovalCount;
    private TextView tvEmptyEnrollmentApprovals;
    private EditText etSearchEnrollment;
    private RecyclerView rvEnrollmentApprovals;

    private EnrollmentApprovalAdapter enrollmentAdapter;
    private final List<DocumentSnapshot> enrollmentList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_approval);

        db = FirebaseFirestore.getInstance();

        initializeRegistrationViews();
        initializeEnrollmentViews();

        setupRegistrationAdapter();
        setupEnrollmentAdapter();

        setupRegistrationSearch();
        setupEnrollmentSearch();

        loadPendingApplications();
        loadPendingEnrollments();
    }

    // ==========================================
    // REGISTRATION APPROVALS
    // ==========================================

    private void initializeRegistrationViews() {

        tvApprovalCount = findViewById(R.id.tvApprovalCount);
        tvEmptyApprovals = findViewById(R.id.tvEmptyApprovals);
        etSearchApproval = findViewById(R.id.etSearchApproval);
        rvApprovals = findViewById(R.id.rvApprovals);

        rvApprovals.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupRegistrationAdapter() {

        studentAdapter = new StudentApprovalAdapter(
                studentList,
                new StudentApprovalAdapter.OnStudentActionListener() {

                    @Override
                    public void onApprove(DocumentSnapshot student) {
                        updateStudentStatus(student, "approved");
                    }

                    @Override
                    public void onReject(DocumentSnapshot student) {
                        updateStudentStatus(student, "rejected");
                    }
                });

        rvApprovals.setAdapter(studentAdapter);
    }

    private void loadPendingApplications() {

        db.collection("users")
                .whereEqualTo("role", "student")
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(snapshot -> {

                    studentList.clear();
                    studentList.addAll(snapshot.getDocuments());

                    tvApprovalCount.setText(
                            String.valueOf(studentList.size())
                    );

                    if (studentList.isEmpty()) {
                        tvEmptyApprovals.setVisibility(View.VISIBLE);
                        rvApprovals.setVisibility(View.GONE);
                    } else {
                        tvEmptyApprovals.setVisibility(View.GONE);
                        rvApprovals.setVisibility(View.VISIBLE);
                    }

                    studentAdapter.updateList(studentList);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Unable to load registrations: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void updateStudentStatus(
            DocumentSnapshot student,
            String status) {

        Map<String, Object> updates = new HashMap<>();

        updates.put("status", status);
        updates.put(
                "reviewedBy",
                FirebaseAuth.getInstance().getCurrentUser().getUid()
        );
        updates.put("reviewedAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(student.getId())
                .update(updates)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Student " + status + " successfully.",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadPendingApplications();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Registration action failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void setupRegistrationSearch() {

        etSearchApproval.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                String query = s.toString().trim().toLowerCase();

                List<DocumentSnapshot> filteredList = new ArrayList<>();

                for (DocumentSnapshot student : studentList) {

                    String name = student.getString("fullName");
                    String regNumber = student.getString("registrationNumber");
                    String email = student.getString("email");

                    if ((name != null && name.toLowerCase().contains(query))
                            || (regNumber != null && regNumber.toLowerCase().contains(query))
                            || (email != null && email.toLowerCase().contains(query))) {

                        filteredList.add(student);
                    }
                }

                studentAdapter.updateList(filteredList);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // ==========================================
    // COURSE ENROLLMENT APPROVALS
    // ==========================================

    private void initializeEnrollmentViews() {

        tvEnrollmentApprovalCount =
                findViewById(R.id.tvEnrollmentApprovalCount);

        tvEmptyEnrollmentApprovals =
                findViewById(R.id.tvEmptyEnrollmentApprovals);

        etSearchEnrollment =
                findViewById(R.id.etSearchEnrollment);

        rvEnrollmentApprovals =
                findViewById(R.id.rvEnrollmentApprovals);

        rvEnrollmentApprovals.setLayoutManager(
                new LinearLayoutManager(this)
        );
    }

    private void setupEnrollmentAdapter() {

        enrollmentAdapter = new EnrollmentApprovalAdapter(
                enrollmentList,
                new EnrollmentApprovalAdapter.OnEnrollmentActionListener() {

                    @Override
                    public void onApprove(DocumentSnapshot enrollment) {
                        updateEnrollmentStatus(enrollment, "approved");
                    }

                    @Override
                    public void onReject(DocumentSnapshot enrollment) {
                        updateEnrollmentStatus(enrollment, "rejected");
                    }
                });

        rvEnrollmentApprovals.setAdapter(enrollmentAdapter);
    }

    private void loadPendingEnrollments() {

        db.collection("enrollments")
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(snapshot -> {

                    enrollmentList.clear();
                    enrollmentList.addAll(snapshot.getDocuments());

                    tvEnrollmentApprovalCount.setText(
                            String.valueOf(enrollmentList.size())
                    );

                    if (enrollmentList.isEmpty()) {
                        tvEmptyEnrollmentApprovals.setVisibility(View.VISIBLE);
                        rvEnrollmentApprovals.setVisibility(View.GONE);
                    } else {
                        tvEmptyEnrollmentApprovals.setVisibility(View.GONE);
                        rvEnrollmentApprovals.setVisibility(View.VISIBLE);
                    }

                    enrollmentAdapter.updateList(enrollmentList);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Unable to load enrollment requests: "
                                        + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void updateEnrollmentStatus(
            DocumentSnapshot enrollment,
            String status) {

        FirebaseAuth auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Administrator session expired. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        Map<String, Object> updates = new HashMap<>();

        updates.put("status", status);
        updates.put("reviewedBy", auth.getCurrentUser().getUid());
        updates.put("reviewedAt", FieldValue.serverTimestamp());

        db.collection("enrollments")
                .document(enrollment.getId())
                .update(updates)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Enrollment " + status + " successfully.",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadPendingEnrollments();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Enrollment action failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void setupEnrollmentSearch() {

        etSearchEnrollment.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                String query = s.toString().trim().toLowerCase();

                List<DocumentSnapshot> filteredList = new ArrayList<>();

                for (DocumentSnapshot enrollment : enrollmentList) {

                    String studentName =
                            enrollment.getString("studentName");

                    String courseName =
                            enrollment.getString("courseName");

                    String courseCode =
                            enrollment.getString("courseCode");

                    String department =
                            enrollment.getString("department");

                    if ((studentName != null &&
                            studentName.toLowerCase().contains(query))
                            || (courseName != null &&
                            courseName.toLowerCase().contains(query))
                            || (courseCode != null &&
                            courseCode.toLowerCase().contains(query))
                            || (department != null &&
                            department.toLowerCase().contains(query))) {

                        filteredList.add(enrollment);
                    }
                }

                enrollmentAdapter.updateList(filteredList);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }
}
