package com.edusmart.ai.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;
import com.edusmart.ai.R;
import com.edusmart.ai.adapters.FacultyApprovalAdapter;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class FacultyApprovalActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private TextView tvFacultyApprovalCount;
    private TextView tvEmptyFaculty;
    private EditText etSearchFaculty;
    private RecyclerView rvFacultyApprovals;

    private FacultyApprovalAdapter adapter;
    private final List<DocumentSnapshot> facultyList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_approval);

        db = FirebaseFirestore.getInstance();

        tvFacultyApprovalCount =
                findViewById(R.id.tvFacultyApprovalCount);

        tvEmptyFaculty =
                findViewById(R.id.tvEmptyFaculty);

        etSearchFaculty =
                findViewById(R.id.etSearchFaculty);

        rvFacultyApprovals =
                findViewById(R.id.rvFacultyApprovals);

        rvFacultyApprovals.setLayoutManager(
                new LinearLayoutManager(this));

        adapter = new FacultyApprovalAdapter(
                facultyList,
                new FacultyApprovalAdapter.OnFacultyActionListener() {

                    @Override
                    public void onApprove(DocumentSnapshot faculty) {
                        updateFacultyStatus(faculty, "approved");
                    }

                    @Override
                    public void onReject(DocumentSnapshot faculty) {
                        updateFacultyStatus(faculty, "rejected");
                    }
                });

        rvFacultyApprovals.setAdapter(adapter);

        loadPendingFaculty();
    }

    private void loadPendingFaculty() {

        db.collection("users")
                .whereEqualTo("role", "faculty")
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(snapshot -> {

                    facultyList.clear();
                    facultyList.addAll(snapshot.getDocuments());

                    tvFacultyApprovalCount.setText(
                            String.valueOf(facultyList.size()));

                    adapter.notifyDataSetChanged();

                    boolean empty = facultyList.isEmpty();

                    tvEmptyFaculty.setVisibility(
                            empty ? View.VISIBLE : View.GONE);

                    rvFacultyApprovals.setVisibility(
                            empty ? View.GONE : View.VISIBLE);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Unable to load faculty: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void updateFacultyStatus(DocumentSnapshot faculty, String status) {

        Map<String, Object> updates = new HashMap<>();

        updates.put("status", status);
        updates.put("reviewedBy",
                FirebaseAuth.getInstance().getCurrentUser().getUid());
        updates.put("reviewedAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(faculty.getId())
                .update(updates)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(this,
                            "Faculty " + status + " successfully",
                            Toast.LENGTH_SHORT).show();

                    loadPendingFaculty();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Action failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }
}
