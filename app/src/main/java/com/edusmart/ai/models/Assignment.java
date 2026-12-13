package com.edusmart.ai.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

public class Assignment {

    private String documentId;
    private String title;
    private String courseName;
    private String courseCode;
    private String topic;
    private String assignmentType;
    private String difficulty;
    private String status;
    private String instructions;

    private int totalMarks;
    private int questionCount;

    private Timestamp createdAt;
    private Timestamp dueDate;

    public Assignment() {
    }

    public static Assignment fromDocument(DocumentSnapshot document) {

        Assignment assignment = new Assignment();

        assignment.documentId = document.getId();
        assignment.title = document.getString("title");
        assignment.courseName = document.getString("courseName");
        assignment.courseCode = document.getString("courseCode");
        assignment.topic = document.getString("topic");
        assignment.assignmentType = document.getString("assignmentType");
        assignment.difficulty = document.getString("difficulty");
        assignment.status = document.getString("status");
        assignment.instructions = document.getString("instructions");

        Long marks = document.getLong("totalMarks");
        Long questions = document.getLong("questionCount");

        assignment.totalMarks = marks != null ? marks.intValue() : 0;
        assignment.questionCount = questions != null ? questions.intValue() : 0;

        assignment.createdAt = document.getTimestamp("createdAt");
        assignment.dueDate = document.getTimestamp("dueDate");

        return assignment;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getTitle() {
        return title != null ? title : topic;
    }

    public String getCourseName() {
        return courseName;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getTopic() {
        return topic;
    }

    public String getAssignmentType() {
        return assignmentType;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public String getStatus() {
        return status;
    }

    public String getInstructions() {
        return instructions;
    }

    public int getTotalMarks() {
        return totalMarks;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public Timestamp getDueDate() {
        return dueDate;
    }
}
