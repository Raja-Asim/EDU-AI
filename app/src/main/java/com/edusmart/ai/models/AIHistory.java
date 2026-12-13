package com.edusmart.ai.models;

import com.google.firebase.Timestamp;

public class AIHistory {

    private String id;
    private String userId;
    private String topic;
    private String contentType;
    private String difficulty;
    private String generatedContent;
    private Timestamp createdAt;

    public AIHistory() {
        // Required empty constructor for Firestore
    }

    public AIHistory(
            String userId,
            String topic,
            String contentType,
            String difficulty,
            String generatedContent,
            Timestamp createdAt
    ) {
        this.userId = userId;
        this.topic = topic;
        this.contentType = contentType;
        this.difficulty = difficulty;
        this.generatedContent = generatedContent;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getGeneratedContent() {
        return generatedContent;
    }

    public void setGeneratedContent(String generatedContent) {
        this.generatedContent = generatedContent;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
