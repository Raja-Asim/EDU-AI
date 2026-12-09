package com.edusmart.ai.models;

public class Student {

    private String id;
    private String fullName;
    private String email;
    private String studentId;
    private String department;
    private String status;

    public Student() {
        // Required empty constructor for Firestore
    }

    public Student(
            String id,
            String fullName,
            String email,
            String studentId,
            String department,
            String status) {

        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.studentId = studentId;
        this.department = department;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}