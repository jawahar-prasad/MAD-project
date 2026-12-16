package com.example.classconnect.data.model;

/**
 * Domain model representing a scheduled assignment email reminder for a student.
 * Compatible with Cloud Firestore POJO mapping and Gson serialization.
 */
public class Reminder {

    private String reminderId;
    private String studentId;
    private String studentEmail;
    private String studentName;
    private String assignmentId;
    private String assignmentTitle;
    private String classroomId;
    private String classroomName;
    private long dueDate;
    private long reminderTime;
    private String status;
    private long createdAt;
    private long sentAt;

    public Reminder() {
        // Empty constructor required for Firestore and Gson
    }

    public Reminder(String reminderId, String studentId, String studentEmail, String studentName,
                    String assignmentId, String assignmentTitle, String classroomId,
                    String classroomName, long dueDate, long reminderTime, String status,
                    long createdAt, long sentAt) {
        this.reminderId = reminderId;
        this.studentId = studentId;
        this.studentEmail = studentEmail;
        this.studentName = studentName;
        this.assignmentId = assignmentId;
        this.assignmentTitle = assignmentTitle;
        this.classroomId = classroomId;
        this.classroomName = classroomName;
        this.dueDate = dueDate;
        this.reminderTime = reminderTime;
        this.status = status;
        this.createdAt = createdAt;
        this.sentAt = sentAt;
    }

    public String getReminderId() {
        return reminderId;
    }

    public void setReminderId(String reminderId) {
        this.reminderId = reminderId;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(String assignmentId) {
        this.assignmentId = assignmentId;
    }

    public String getAssignmentTitle() {
        return assignmentTitle;
    }

    public void setAssignmentTitle(String assignmentTitle) {
        this.assignmentTitle = assignmentTitle;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public void setClassroomId(String classroomId) {
        this.classroomId = classroomId;
    }

    public String getClassroomName() {
        return classroomName;
    }

    public void setClassroomName(String classroomName) {
        this.classroomName = classroomName;
    }

    public long getDueDate() {
        return dueDate;
    }

    public void setDueDate(long dueDate) {
        this.dueDate = dueDate;
    }

    public long getReminderTime() {
        return reminderTime;
    }

    public void setReminderTime(long reminderTime) {
        this.reminderTime = reminderTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getSentAt() {
        return sentAt;
    }

    public void setSentAt(long sentAt) {
        this.sentAt = sentAt;
    }
}
