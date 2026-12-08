package com.edusmart.ai.activities;
import com.edusmart.ai.adapters.StudentApprovalAdapter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import android.view.View;
import android.widget.Toast;
import com.google.firebase.firestore.FieldValue;
import java.util.HashMap;
import java.util.Map;
import android.text.Editable;
import android.text.TextWatcher;
import androidx.recyclerview.widget.LinearLayoutManager;
import java.util.ArrayList;
import java.util.List;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.firebase.firestore.FirebaseFirestore;

public class ApprovalActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private TextView tvApprovalCount;
    private TextView tvEmptyApprovals;
    private EditText etSearchApproval;
    private RecyclerView rvApprovals;
    private StudentApprovalAdapter adapter;
    private List<DocumentSnapshot> studentList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_approval);

        db = FirebaseFirestore.getInstance();

        tvApprovalCount = findViewById(R.id.tvApprovalCount);
        tvEmptyApprovals = findViewById(R.id.tvEmptyApprovals);
        etSearchApproval = findViewById(R.id.etSearchApproval);
        rvApprovals = findViewById(R.id.rvApprovals);
        rvApprovals.setLayoutManager(new LinearLayoutManager(this));

        adapter = new StudentApprovalAdapter(studentList,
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

        rvApprovals.setAdapter(adapter);
        setupSearch();
        loadPendingApplications();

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

                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Unable to load applications: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }
    private void updateStudentStatus(DocumentSnapshot student, String status) {

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status);
        updates.put("reviewedBy",
                FirebaseAuth.getInstance().getCurrentUser().getUid());
        updates.put("reviewedAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(student.getId())
                .update(updates)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                            "Student " + status + " successfully",
                            Toast.LENGTH_SHORT).show();

                    loadPendingApplications();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Action failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    private void setupSearch() {

        etSearchApproval.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int start,
                                          int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start,
                                      int before, int count) {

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

                adapter.updateList(filteredList);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

}
