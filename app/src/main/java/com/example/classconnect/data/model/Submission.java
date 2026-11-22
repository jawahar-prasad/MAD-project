package com.example.classconnect.data.model;

import java.util.ArrayList;
import java.util.List;

public class Submission {

    private String submissionId;
    private String assignmentId;
    private String studentId;
    private List<String> attachmentUrls;
    private long submittedAt;
    private String submissionStatus;
    private int marks;
    private String feedback;
    private long gradedAt;

    public Submission() {
        // Empty constructor required for Firebase
        this.attachmentUrls = new ArrayList<>();
    }

    public Submission(String submissionId, String assignmentId, String studentId,
                      List<String> attachmentUrls, long submittedAt, String submissionStatus,
                      int marks, String feedback, long gradedAt) {
        this.submissionId = submissionId;
        this.assignmentId = assignmentId;
        this.studentId = studentId;
        this.attachmentUrls = attachmentUrls != null ? attachmentUrls : new ArrayList<>();
        this.submittedAt = submittedAt;
        this.submissionStatus = submissionStatus;
        this.marks = marks;
        this.feedback = feedback;
        this.gradedAt = gradedAt;
    }

    public String getId() {
        return submissionId;
    }

    public void setId(String id) {
        this.submissionId = id;
    }

    public int getMarksObtained() {
        return marks;
    }

    public void setMarksObtained(int marks) {
        this.marks = marks;
    }

    public String getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(String submissionId) {
        this.submissionId = submissionId;
    }

    public String getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(String assignmentId) {
        this.assignmentId = assignmentId;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public List<String> getAttachmentUrls() {
        return attachmentUrls;
    }

    public void setAttachmentUrls(List<String> attachmentUrls) {
        this.attachmentUrls = attachmentUrls;
    }

    public long getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(long submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getSubmissionStatus() {
        return submissionStatus;
    }

    public void setSubmissionStatus(String submissionStatus) {
        this.submissionStatus = submissionStatus;
    }

    public int getMarks() {
        return marks;
    }

    public void setMarks(int marks) {
        this.marks = marks;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public long getGradedAt() {
        return gradedAt;
    }

    public void setGradedAt(long gradedAt) {
        this.gradedAt = gradedAt;
    }
}
