package com.example.classconnect.data.model;

import java.util.ArrayList;
import java.util.List;

public class Classroom {

    private String classroomId;
    private String classroomName;
    private String subject;
    private String section;
    private String room;
    private String description;
    private String teacherId;
    private String classroomCode;
    private long createdAt;
    private List<String> studentIds;

    public Classroom() {
        // Empty constructor required for Firebase
        this.studentIds = new ArrayList<>();
    }

    public Classroom(String classroomId, String classroomName, String subject, String section,
                     String description, String teacherId, String classroomCode, long createdAt) {
        this.classroomId = classroomId;
        this.classroomName = classroomName;
        this.subject = subject;
        this.section = section;
        this.description = description;
        this.teacherId = teacherId;
        this.classroomCode = classroomCode;
        this.createdAt = createdAt;
        this.studentIds = new ArrayList<>();
    }

    public Classroom(String classroomId, String classroomName, String subject, String section,
                     String room, String description, String teacherId, String classroomCode,
                     long createdAt, List<String> studentIds) {
        this.classroomId = classroomId;
        this.classroomName = classroomName;
        this.subject = subject;
        this.section = section;
        this.room = room;
        this.description = description;
        this.teacherId = teacherId;
        this.classroomCode = classroomCode;
        this.createdAt = createdAt;
        this.studentIds = studentIds != null ? studentIds : new ArrayList<>();
    }

    public String getId() {
        return classroomId;
    }

    public void setId(String id) {
        this.classroomId = id;
    }

    public String getName() {
        return classroomName;
    }

    public void setName(String name) {
        this.classroomName = name;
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

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public String getRoom() {
        return room;
    }

    public void setRoom(String room) {
        this.room = room;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(String teacherId) {
        this.teacherId = teacherId;
    }

    public String getClassroomCode() {
        return classroomCode;
    }

    public void setClassroomCode(String classroomCode) {
        this.classroomCode = classroomCode;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public List<String> getStudentIds() {
        return studentIds;
    }

    public void setStudentIds(List<String> studentIds) {
        this.studentIds = studentIds;
    }
}
