
package com.edusmart.ai.models;

public class Course {

    private String id;
    private String courseName;
    private String courseCode;
    private String department;
    private int creditHours;
    private String description;
    private String status;

    // Required empty constructor for Firestore
    public Course() {
    }

    public Course(
            String id,
            String courseName,
            String courseCode,
            String department,
            int creditHours,
            String description,
            String status
    ) {
        this.id = id;
        this.courseName = courseName;
        this.courseCode = courseCode;
        this.department = department;
        this.creditHours = creditHours;
        this.description = description;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public int getCreditHours() {
        return creditHours;
    }

    public void setCreditHours(int creditHours) {
        this.creditHours = creditHours;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
