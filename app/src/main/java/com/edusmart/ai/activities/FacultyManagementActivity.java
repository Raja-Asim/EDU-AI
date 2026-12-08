package com.edusmart.ai.activities;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.FacultyManagementAdapter;
import com.edusmart.ai.models.Faculty;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import java.util.Locale;

public class FacultyManagementActivity extends AppCompatActivity {

    private TextView tvTotalFaculty;
    private TextView tvApprovedFaculty;
    private TextView tvPendingFaculty;
    private TextView tvEmptyFaculty;

    private EditText etSearchFaculty;
    private Spinner spinnerFacultyStatus;
    private RecyclerView rvFaculty;

    private FirebaseFirestore db;

    private FacultyManagementAdapter adapter;

    private final List<Faculty> facultyList = new ArrayList<>();
    private final List<Faculty> filteredFacultyList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_management);

        db = FirebaseFirestore.getInstance();

        initializeViews();
        setupRecyclerView();
        setupFilterListeners();
        loadFaculty();
    }

    private void initializeViews() {

        tvTotalFaculty = findViewById(R.id.tvTotalFaculty);
        tvApprovedFaculty = findViewById(R.id.tvApprovedFaculty);
        tvPendingFaculty = findViewById(R.id.tvPendingFaculty);
        tvEmptyFaculty = findViewById(R.id.tvEmptyFaculty);

        etSearchFaculty = findViewById(R.id.etSearchFaculty);
        spinnerFacultyStatus = findViewById(R.id.spinnerFacultyStatus);

        rvFaculty = findViewById(R.id.rvFaculty);
    }


    private void setupRecyclerView() {

        rvFaculty.setLayoutManager(new LinearLayoutManager(this));

        adapter = new FacultyManagementAdapter(
                filteredFacultyList,
                faculty -> {

                    android.content.Intent intent =
                            new android.content.Intent(
                                    FacultyManagementActivity.this,
                                    FacultyDetailsActivity.class
                            );

                    intent.putExtra("facultyId", faculty.getId());

                    startActivity(intent);
                }
        );

        rvFaculty.setAdapter(adapter);
        rvFaculty.setNestedScrollingEnabled(false);
    }


    private void loadFaculty() {

        db.collection("users")
                .whereEqualTo("role", "faculty")
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    facultyList.clear();

                    for (com.google.firebase.firestore.DocumentSnapshot document
                            : querySnapshot.getDocuments()) {

                        Faculty faculty = document.toObject(Faculty.class);

                        if (faculty != null) {

                            faculty.setId(document.getId());

                            facultyList.add(faculty);
                        }
                    }

                    updateFacultyStatistics();
                    applyFacultyFilters();

                })
                .addOnFailureListener(e -> {

                    tvEmptyFaculty.setVisibility(android.view.View.VISIBLE);

                    tvEmptyFaculty.setText(
                            "Unable to load faculty: " + e.getMessage()
                    );

                });
    }

    private void updateFacultyStatistics() {

        int total = facultyList.size();
        int approved = 0;
        int pending = 0;

        for (Faculty faculty : facultyList) {

            String status = faculty.getStatus();

            if (status == null) {
                continue;
            }

            if (status.equalsIgnoreCase("approved")) {
                approved++;
            } else if (status.equalsIgnoreCase("pending")) {
                pending++;
            }
        }

        tvTotalFaculty.setText(String.valueOf(total));
        tvApprovedFaculty.setText(String.valueOf(approved));
        tvPendingFaculty.setText(String.valueOf(pending));
    }



    private void applyFacultyFilters() {

        String searchQuery = etSearchFaculty.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        String selectedStatus = "All";

        if (spinnerFacultyStatus.getSelectedItem() != null) {
            selectedStatus = spinnerFacultyStatus.getSelectedItem()
                    .toString()
                    .trim();
        }

        filteredFacultyList.clear();

        for (Faculty faculty : facultyList) {

            String name = faculty.getFullName() == null
                    ? ""
                    : faculty.getFullName().toLowerCase(Locale.ROOT);

            String facultyId = faculty.getFacultyId() == null
                    ? ""
                    : faculty.getFacultyId().toLowerCase(Locale.ROOT);

            String email = faculty.getEmail() == null
                    ? ""
                    : faculty.getEmail().toLowerCase(Locale.ROOT);

            String status = faculty.getStatus() == null
                    ? ""
                    : faculty.getStatus().trim();

            boolean matchesSearch =
                    name.contains(searchQuery)
                            || facultyId.contains(searchQuery)
                            || email.contains(searchQuery);

            boolean matchesStatus =
                    selectedStatus.equalsIgnoreCase("All")
                            || selectedStatus.equalsIgnoreCase("All Faculty")
                            || status.equalsIgnoreCase(selectedStatus);

            if (matchesSearch && matchesStatus) {
                filteredFacultyList.add(faculty);
            }
        }

        adapter.notifyDataSetChanged();

        if (filteredFacultyList.isEmpty()) {

            tvEmptyFaculty.setVisibility(View.VISIBLE);
            tvEmptyFaculty.setText("No faculty members found.");

            rvFaculty.setVisibility(View.GONE);

        } else {

            tvEmptyFaculty.setVisibility(View.GONE);
            rvFaculty.setVisibility(View.VISIBLE);
        }
    }



    private void setupFilterListeners() {

        etSearchFaculty.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                applyFacultyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        spinnerFacultyStatus.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent, View view,
                            int position, long id) {

                        applyFacultyFilters();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                });
    }




}
