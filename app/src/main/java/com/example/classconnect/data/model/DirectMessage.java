package com.example.classconnect.data.model;

/**
 * Represents a private 1-on-1 message between a student and teacher within a classroom.
 */
public class DirectMessage {

    private String messageId;
    private String threadId;
    private String classroomId;
    private String senderId;
    private String senderName;
    private String receiverId;
    private String text;
    private long timestamp;

    public DirectMessage() {
        // Empty constructor required for Firebase
    }

    public DirectMessage(String messageId, String threadId, String classroomId,
                         String senderId, String senderName, String receiverId,
                         String text, long timestamp) {
        this.messageId = messageId;
        this.threadId = threadId;
        this.classroomId = classroomId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.receiverId = receiverId;
        this.text = text;
        this.timestamp = timestamp;
    }

    /**
     * Builds a deterministic 1-on-1 thread identifier scoped to a classroom, student, and teacher.
     */
    public static String buildThreadId(String classroomId, String studentId, String teacherId) {
        return classroomId + "_" + studentId + "_" + teacherId;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getThreadId() {
        return threadId;
    }

    public void setThreadId(String threadId) {
        this.threadId = threadId;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public void setClassroomId(String classroomId) {
        this.classroomId = classroomId;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(String receiverId) {
        this.receiverId = receiverId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
