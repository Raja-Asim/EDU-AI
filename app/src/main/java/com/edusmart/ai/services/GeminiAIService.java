package com.edusmart.ai.services;

import android.os.Handler;
import android.os.Looper;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;

import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerativeBackend;

public class GeminiAIService {
    private static final String MODEL_NAME = "gemini-3.8-flash";
    private static final String SYSTEM_PROMPT =
            "You are EduSmartAI, an educational AI assistant inside a university LMS. " +
                    "Help students understand academic concepts, prepare study materials, " +
                    "and learn step by step. Be accurate, clear, professional, and supportive. " +
                    "Use headings and examples when helpful. If uncertain, say so. " +
                    "Never invent university records, grades, attendance, or course information.";

    private static GeminiAIService instance;

    private final GenerativeModelFutures model;
    private final Handler mainHandler;

    public interface AiCallback {
        void onSuccess(String response);
        void onError(String error);
    }

    private GeminiAIService() {

        GenerativeModel generativeModel =
                FirebaseAI.getInstance(
                        GenerativeBackend.googleAI()
                ).generativeModel(MODEL_NAME);

        model = GenerativeModelFutures.from(generativeModel);

        mainHandler = new Handler(Looper.getMainLooper());
    }

    public static synchronized GeminiAIService getInstance() {

        if (instance == null) {
            instance = new GeminiAIService();
        }

        return instance;
    }

    public void generateResponse(
            String userPrompt,
            AiCallback callback) {

        if (callback == null) {
            return;
        }

        if (userPrompt == null || userPrompt.trim().isEmpty()) {

            mainHandler.post(() ->
                    callback.onError("Please enter a question.")
            );

            return;
        }

        String completePrompt =
                SYSTEM_PROMPT +
                        "\n\nStudent's message:\n" +
                        userPrompt.trim();

        Content prompt = new Content.Builder()
                .addText(completePrompt)
                .build();

        ListenableFuture<GenerateContentResponse> future =
                model.generateContent(prompt);

        Futures.addCallback(
                future,
                new FutureCallback<GenerateContentResponse>() {

                    @Override
                    public void onSuccess(
                            GenerateContentResponse result) {

                        String response = result.getText();

                        mainHandler.post(() -> {

                            if (response == null ||
                                    response.trim().isEmpty()) {

                                callback.onError(
                                        "The AI returned an empty response."
                                );

                            } else {

                                callback.onSuccess(response.trim());
                            }
                        });
                    }

                    @Override
                    public void onFailure(Throwable throwable) {

                        String error = throwable != null ? throwable.getMessage() : null;
                        if (error != null && error.contains("App attestation failed")) {
                            error = "Firebase App Check attestation failed (403). Please register your debug token from Logcat in the Firebase Console (App Check -> Apps -> Manage debug tokens).";
                        }
                        final String finalError = error != null ? error : "Unable to connect to AI service.";

                        mainHandler.post(() ->
                                callback.onError(finalError)
                        );
                    }
                },
                MoreExecutors.directExecutor()
        );
    }
}
