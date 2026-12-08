package com.edusmart.ai.models;

public class Faculty {

    private String id;
    private String fullName;
    private String facultyId;
    private String email;
    private String department;
    private String status;

    public Faculty() {
        // Required empty constructor for Firestore
    }

    public Faculty(String id, String fullName, String facultyId,
                   String email, String department, String status) {
        this.id = id;
        this.fullName = fullName;
        this.facultyId = facultyId;
        this.email = email;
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

    public String getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(String facultyId) {
        this.facultyId = facultyId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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
