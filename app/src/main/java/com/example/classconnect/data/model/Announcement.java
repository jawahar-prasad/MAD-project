package com.example.classconnect.data.model;

public class Announcement {

    private String announcementId;
    private String classroomId;
    private String teacherId;
    private String title;
    private String message;
    private long createdAt;

    public Announcement() {
        // Empty constructor required for Firebase
    }

    public Announcement(String announcementId, String classroomId, String teacherId,
                        String title, String message, long createdAt) {
        this.announcementId = announcementId;
        this.classroomId = classroomId;
        this.teacherId = teacherId;
        this.title = title;
        this.message = message;
        this.createdAt = createdAt;
    }

    public String getId() {
        return announcementId;
    }

    public void setId(String id) {
        this.announcementId = id;
    }

    public String getAnnouncementId() {
        return announcementId;
    }

    public void setAnnouncementId(String announcementId) {
        this.announcementId = announcementId;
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

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
