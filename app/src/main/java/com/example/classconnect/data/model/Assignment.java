package com.example.classconnect.data.model;

import java.util.ArrayList;
import java.util.List;

public class Assignment {

    private String assignmentId;
    private String classroomId;
    private String teacherId;
    private String title;
    private String instructions;
    private List<String> attachmentUrls;
    private int totalMarks;
    private long dueDate;
    private long createdAt;

    public Assignment() {
        // Empty constructor required for Firebase
        this.attachmentUrls = new ArrayList<>();
    }

    public Assignment(String assignmentId, String classroomId, String teacherId, String title,
                      String instructions, List<String> attachmentUrls, int totalMarks,
                      long dueDate, long createdAt) {
        this.assignmentId = assignmentId;
        this.classroomId = classroomId;
        this.teacherId = teacherId;
        this.title = title;
        this.instructions = instructions;
        this.attachmentUrls = attachmentUrls != null ? attachmentUrls : new ArrayList<>();
        this.totalMarks = totalMarks;
        this.dueDate = dueDate;
        this.createdAt = createdAt;
    }

    public String getId() {
        return assignmentId;
    }

    public void setId(String id) {
        this.assignmentId = id;
    }

    public String getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(String assignmentId) {
        this.assignmentId = assignmentId;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public void setClassroomId(String classroomId) {
        this.classroomId = classroomId;
    }

    public String getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(String teacherId) {
        this.teacherId = teacherId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public List<String> getAttachmentUrls() {
        return attachmentUrls;
    }

    public void setAttachmentUrls(List<String> attachmentUrls) {
        this.attachmentUrls = attachmentUrls;
    }

    public int getTotalMarks() {
        return totalMarks;
    }

    public void setTotalMarks(int totalMarks) {
        this.totalMarks = totalMarks;
    }

    public long getDueDate() {
        return dueDate;
    }

    public void setDueDate(long dueDate) {
        this.dueDate = dueDate;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
