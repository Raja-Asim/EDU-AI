
package com.edusmart.ai.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.edusmart.ai.adapters.AIChatAdapter;
import com.edusmart.ai.models.AIChatMessage;
import com.edusmart.ai.services.GeminiAIService;

import java.util.ArrayList;
import java.util.List;

public class StudentAIAssistantActivity extends AppCompatActivity {

    private RecyclerView rvChatMessages;
    private EditText etMessage;
    private ImageButton btnSend;
    private ImageButton btnClose;
    private ProgressBar progressBar;
    private View emptyStateContainer;

    private AIChatAdapter adapter;

    private final List<AIChatMessage> messages = new ArrayList<>();

    private boolean isGenerating = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_ai_assistant);

        initializeViews();
        setupChat();

        btnSend.setOnClickListener(v -> sendMessage());

        btnClose.setOnClickListener(v -> finish());
    }

    private void initializeViews() {

        rvChatMessages = findViewById(R.id.rvChatMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        btnClose = findViewById(R.id.btnClose);
        progressBar = findViewById(R.id.progressBar);
        emptyStateContainer = findViewById(R.id.emptyStateContainer);
    }

    private void setupChat() {

        adapter = new AIChatAdapter(messages);

        LinearLayoutManager layoutManager =
                new LinearLayoutManager(this);

        layoutManager.setStackFromEnd(true);

        rvChatMessages.setLayoutManager(layoutManager);
        rvChatMessages.setAdapter(adapter);

        updateEmptyState();
    }

    private void sendMessage() {

        if (isGenerating) {
            return;
        }

        String question = etMessage.getText()
                .toString()
                .trim();

        if (question.isEmpty()) {
            etMessage.setError("Please enter your question");
            return;
        }

        // Add student message.
        addMessage(new AIChatMessage(question, true));

        etMessage.setText("");

        // Add one empty AI message that will be updated while streaming.
        AIChatMessage aiMessage =
                new AIChatMessage("", false);

        addMessage(aiMessage);

        int aiMessagePosition = messages.size() - 1;

        setLoading(true);

        StringBuilder responseBuilder = new StringBuilder();

        GeminiAIService.getInstance().generateResponseStream(
                question,
                new GeminiAIService.StreamCallback() {

                    @Override
                    public void onChunk(String chunk) {

                        responseBuilder.append(chunk);

                        aiMessage.setMessage(
                                responseBuilder.toString()
                        );

                        adapter.notifyItemChanged(aiMessagePosition);

                        scrollToBottom();
                    }

                    @Override
                    public void onComplete(String fullResponse) {

                        aiMessage.setMessage(fullResponse);

                        adapter.notifyItemChanged(aiMessagePosition);

                        setLoading(false);

                        scrollToBottom();
                    }

                    @Override
                    public void onError(
                            String error,
                            String partialResponse
                    ) {

                        if (partialResponse != null &&
                                !partialResponse.trim().isEmpty()) {

                            aiMessage.setMessage(partialResponse);

                        } else {

                            aiMessage.setMessage(
                                    "Sorry, I couldn't generate a response. Please try again."
                            );

                            Toast.makeText(
                                    StudentAIAssistantActivity.this,
                                    error,
                                    Toast.LENGTH_LONG
                            ).show();
                        }

                        adapter.notifyItemChanged(aiMessagePosition);

                        setLoading(false);

                        scrollToBottom();
                    }
                }
        );
    }

    private void addMessage(AIChatMessage message) {

        int position = messages.size();

        messages.add(message);

        adapter.notifyItemInserted(position);

        updateEmptyState();

        scrollToBottom();
    }

    private void scrollToBottom() {

        if (adapter != null && adapter.getItemCount() > 0) {

            rvChatMessages.post(() ->
                    rvChatMessages.scrollToPosition(
                            adapter.getItemCount() - 1
                    )
            );
        }
    }

    private void setLoading(boolean loading) {

        isGenerating = loading;

        if (progressBar != null) {
            progressBar.setVisibility(
                    loading ? View.VISIBLE : View.GONE
            );
        }

        btnSend.setEnabled(!loading);
        etMessage.setEnabled(!loading);

        btnSend.setAlpha(loading ? 0.5f : 1f);
    }

    private void updateEmptyState() {

        boolean isEmpty = messages.isEmpty();

        if (emptyStateContainer != null) {
            emptyStateContainer.setVisibility(
                    isEmpty ? View.VISIBLE : View.GONE
            );
        }

        rvChatMessages.setVisibility(
                isEmpty ? View.GONE : View.VISIBLE
        );
    }
}
