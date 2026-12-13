package com.edusmart.ai.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.AIHistoryAdapter;
import com.edusmart.ai.models.AIHistory;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class StudentAIHistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerHistory;
    private ProgressBar progressHistory;
    private TextView tvEmptyHistory;

    private AIHistoryAdapter adapter;
    private final List<AIHistory> historyList = new ArrayList<>();

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_ai_history);

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        recyclerHistory = findViewById(R.id.recyclerHistory);
        progressHistory = findViewById(R.id.progressHistory);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AIHistoryAdapter(historyList);
        recyclerHistory.setAdapter(adapter);

        loadHistory();
    }

    private void loadHistory() {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please log in again.",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        progressHistory.setVisibility(View.VISIBLE);
        tvEmptyHistory.setVisibility(View.GONE);

        String uid = auth.getCurrentUser().getUid();

        firestore.collection("ai_history")
                .whereEqualTo("userId", uid)
                .orderBy("createdAt",
                        com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {

                    historyList.clear();

                    for (com.google.firebase.firestore.DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        AIHistory history =
                                document.toObject(AIHistory.class);

                        if (history != null) {
                            history.setId(document.getId());
                            historyList.add(history);
                        }
                    }

                    adapter.notifyDataSetChanged();
                    progressHistory.setVisibility(View.GONE);

                    if (historyList.isEmpty()) {
                        tvEmptyHistory.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    progressHistory.setVisibility(View.GONE);
                    tvEmptyHistory.setVisibility(View.VISIBLE);
                    tvEmptyHistory.setText("Unable to load history.");
                    Toast.makeText(this,
                            e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}
