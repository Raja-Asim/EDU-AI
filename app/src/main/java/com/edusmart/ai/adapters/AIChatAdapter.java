
package com.edusmart.ai.adapters;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.models.AIChatMessage;

import io.noties.markwon.Markwon;

import java.util.List;

public class AIChatAdapter
        extends RecyclerView.Adapter<AIChatAdapter.ChatViewHolder> {

    private final List<AIChatMessage> messages;

    public AIChatAdapter(List<AIChatMessage> messages) {
        this.messages = messages;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_ai_chat_message,
                        parent,
                        false
                );

        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ChatViewHolder holder,
            int position
    ) {

        AIChatMessage message = messages.get(position);

        boolean isUser = message.isUser();

        LinearLayout.LayoutParams params =
                (LinearLayout.LayoutParams)
                        holder.messageContainer.getLayoutParams();

        params.gravity = isUser
                ? Gravity.END
                : Gravity.START;

        holder.messageContainer.setLayoutParams(params);

        holder.messageContainer.setBackgroundResource(
                isUser
                        ? R.drawable.bg_ai_user_message
                        : R.drawable.bg_ai_bot_message
        );

        String content = message.getMessage();

        if (content == null) {
            content = "";
        }

        if (isUser) {
            holder.tvMessage.setText(content);
        } else {
            holder.markwon.setMarkdown(
                    holder.tvMessage,
                    content
            );
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {

        LinearLayout messageContainer;
        TextView tvMessage;
        Markwon markwon;

        ChatViewHolder(@NonNull View itemView) {
            super(itemView);

            messageContainer =
                    itemView.findViewById(R.id.messageContainer);

            tvMessage =
                    itemView.findViewById(R.id.tvMessage);

            markwon = Markwon.create(itemView.getContext());
        }
    }
}
