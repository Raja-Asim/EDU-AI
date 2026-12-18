
package com.edusmart.ai.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

public class StudentSubmission {

    private String documentId;
    private String studentId;
    private String registrationNumber;
    private String assignmentId;
    private String facultyId;
    private String courseId;
    private String answerText;
    private String status;
    private String feedback;
    private String studentName;
    private String gradedBy;

    private Long marksObtained;

    private Timestamp submittedAt;
    private Timestamp gradedAt;

    public StudentSubmission() {
    }

    public static StudentSubmission fromDocument(
            DocumentSnapshot document) {

        StudentSubmission submission = new StudentSubmission();

        submission.documentId = document.getId();

        submission.studentId = document.getString("studentId");
        submission.registrationNumber =
                document.getString("registrationNumber");

        submission.assignmentId =
                document.getString("assignmentId");
        submission.facultyId =
                document.getString("facultyId");

        submission.courseId = document.getString("courseId");
        submission.answerText = document.getString("answerText");
        submission.status = document.getString("status");
        submission.feedback = document.getString("feedback");
        submission.studentName = document.getString("studentName");
        submission.gradedBy = document.getString("gradedBy");

        submission.marksObtained =
                document.getLong("marksObtained");

        submission.submittedAt =
                document.getTimestamp("submittedAt");

        submission.gradedAt =
                document.getTimestamp("gradedAt");

        return submission;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getAssignmentId() {
        return assignmentId;
    }

    public String getFacultyId() {
        return facultyId;
    }

    public String getCourseId() {
        return courseId;
    }

    public String getAnswerText() {
        return answerText;
    }

    public String getStatus() {
        return status;
    }

    public String getFeedback() {
        return feedback;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getGradedBy() {
        return gradedBy;
    }

    public Long getMarksObtained() {
        return marksObtained;
    }

    public Timestamp getSubmittedAt() {
        return submittedAt;
    }

    public Timestamp getGradedAt() {
        return gradedAt;
    }
}
