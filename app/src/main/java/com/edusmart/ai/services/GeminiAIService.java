
package com.edusmart.ai.services;

import android.os.Handler;
import android.os.Looper;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;

import org.reactivestreams.Subscriber;
import org.reactivestreams.Subscription;

public class GeminiAIService {

    private static GeminiAIService instance;

    private static final String MODEL_NAME = "gemini-3.8-flash";

    private static final String SYSTEM_PROMPT =
            "You are EduSmartAI, an intelligent academic study assistant. " +
                    "Help students understand academic topics, programming, mathematics, " +
                    "science, computer science, and general educational subjects. " +
                    "Give accurate, clear, structured explanations. " +
                    "Use examples when helpful. Format responses using Markdown. " +
                    "For programming questions, provide understandable code and explanations. " +
                    "Keep answers focused and avoid unnecessary repetition.";

    private final GenerativeModelFutures model;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private GeminiAIService() {
        GenerativeModel generativeModel =
                FirebaseAI.getInstance(GenerativeBackend.googleAI())
                        .generativeModel(MODEL_NAME);

        model = GenerativeModelFutures.from(generativeModel);
    }

    public static synchronized GeminiAIService getInstance() {
        if (instance == null) {
            instance = new GeminiAIService();
        }
        return instance;
    }

    private Content createPrompt(String question) {
        return new Content.Builder()
                .addText(
                        SYSTEM_PROMPT +
                                "\n\nStudent question:\n" +
                                question
                )
                .build();
    }

    // Existing non-streaming method.
    // Keep this for other AI features already using AiCallback.
    public void generateResponse(String question, AiCallback callback) {

        Content prompt = createPrompt(question);

        ListenableFuture<GenerateContentResponse> future =
                model.generateContent(prompt);

        Futures.addCallback(
                future,
                new FutureCallback<GenerateContentResponse>() {
                    @Override
                    public void onSuccess(GenerateContentResponse result) {
                        String response = result.getText();

                        mainHandler.post(() ->
                                callback.onSuccess(
                                        response == null ? "" : response
                                )
                        );
                    }

                    @Override
                    public void onFailure(Throwable t) {
                        mainHandler.post(() ->
                                callback.onError(getErrorMessage(t))
                        );
                    }
                },
                MoreExecutors.directExecutor()
        );
    }

    // New streaming method for Student AI Assistant.
    public void generateResponseStream(
            String question,
            StreamCallback callback
    ) {

        Content prompt = createPrompt(question);

        StringBuilder fullResponse = new StringBuilder();

        try {
            model.generateContentStream(prompt).subscribe(
                    new Subscriber<GenerateContentResponse>() {

                        private Subscription subscription;

                        @Override
                        public void onSubscribe(Subscription s) {
                            subscription = s;
                            s.request(Long.MAX_VALUE);
                        }

                        @Override
                        public void onNext(GenerateContentResponse result) {

                            String chunk = result.getText();

                            if (chunk != null && !chunk.isEmpty()) {
                                fullResponse.append(chunk);

                                mainHandler.post(() ->
                                        callback.onChunk(chunk)
                                );
                            }
                        }

                        @Override
                        public void onError(Throwable t) {
                            mainHandler.post(() ->
                                    callback.onError(
                                            getErrorMessage(t),
                                            fullResponse.toString()
                                    )
                            );
                        }

                        @Override
                        public void onComplete() {
                            mainHandler.post(() ->
                                    callback.onComplete(
                                            fullResponse.toString()
                                    )
                            );
                        }
                    }
            );

        } catch (Exception e) {
            mainHandler.post(() ->
                    callback.onError(
                            getErrorMessage(e),
                            fullResponse.toString()
                    )
            );
        }
    }

    private String getErrorMessage(Throwable t) {
        String message = t.getLocalizedMessage();

        if (message == null || message.trim().isEmpty()) {
            return "Unable to generate a response. Please try again.";
        }

        return message;
    }

    public interface AiCallback {
        void onSuccess(String response);
        void onError(String error);
    }

    public interface StreamCallback {
        void onChunk(String chunk);
        void onComplete(String fullResponse);
        void onError(String error, String partialResponse);
    }
}
