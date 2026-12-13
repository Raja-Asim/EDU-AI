package com.edusmart.ai.activities;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;

public class AIHistoryDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_history_detail);

        TextView tvTopic = findViewById(R.id.tvDetailTopic);
        TextView tvType = findViewById(R.id.tvDetailType);
        TextView tvDifficulty = findViewById(R.id.tvDetailDifficulty);
        TextView tvContent = findViewById(R.id.tvDetailContent);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        tvTopic.setText(getIntent().getStringExtra("topic"));
        tvType.setText(getIntent().getStringExtra("contentType"));
        tvDifficulty.setText("Difficulty: "
                + getIntent().getStringExtra("difficulty"));

        tvContent.setText(getIntent().getStringExtra("content"));
    }
}
