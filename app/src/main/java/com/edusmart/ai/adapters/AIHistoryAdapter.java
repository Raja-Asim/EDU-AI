package com.edusmart.ai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.models.AIHistory;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class AIHistoryAdapter
        extends RecyclerView.Adapter<AIHistoryAdapter.HistoryViewHolder> {

    private final List<AIHistory> historyList;

    public AIHistoryAdapter(List<AIHistory> historyList) {
        this.historyList = historyList;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ai_history, parent, false);

        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull HistoryViewHolder holder, int position) {

        AIHistory history = historyList.get(position);

        holder.tvTopic.setText(history.getTopic());
        holder.tvContentType.setText(history.getContentType());
        holder.tvDifficulty.setText("Difficulty: " + history.getDifficulty());

        if (history.getCreatedAt() != null) {
            SimpleDateFormat formatter =
                    new SimpleDateFormat("dd MMM yyyy, hh:mm a",
                            Locale.getDefault());

            holder.tvDate.setText(
                    formatter.format(history.getCreatedAt().toDate()));
        } else {
            holder.tvDate.setText("Date unavailable");
        }

        holder.itemView.setOnClickListener(v -> {

            android.content.Context context = v.getContext();

            android.content.Intent intent =
                    new android.content.Intent(
                            context,
                            com.edusmart.ai.activities.AIHistoryDetailActivity.class);

            intent.putExtra("topic", history.getTopic());
            intent.putExtra("contentType", history.getContentType());
            intent.putExtra("difficulty", history.getDifficulty());
            intent.putExtra("content", history.getGeneratedContent());

            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return historyList.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {

        TextView tvTopic, tvContentType, tvDifficulty, tvDate;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);

            tvTopic = itemView.findViewById(R.id.tvHistoryTopic);
            tvContentType = itemView.findViewById(R.id.tvHistoryContentType);
            tvDifficulty = itemView.findViewById(R.id.tvHistoryDifficulty);
            tvDate = itemView.findViewById(R.id.tvHistoryDate);
        }
    }
}
