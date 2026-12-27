package com.example.classconnect.data.model;

import java.util.Objects;

/**
 * Pure-Java domain model representing a teacher's live presence state.
 * Callers writing to Realtime Database should serialize an explicit map containing
 * only {@code online} and {@code lastSeen} to comply with strict key validation rules.
 */
public class TeacherPresence {

    private String teacherId;
    private boolean online;
    private long lastSeen;

    public TeacherPresence() {
        // Empty constructor required for Firestore and Gson
    }

    public TeacherPresence(String teacherId, boolean online, long lastSeen) {
        this.teacherId = teacherId;
        this.online = online;
        this.lastSeen = lastSeen;
    }

    public String getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(String teacherId) {
        this.teacherId = teacherId;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public long getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(long lastSeen) {
        this.lastSeen = lastSeen;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TeacherPresence)) {
            return false;
        }
        TeacherPresence that = (TeacherPresence) o;
        return online == that.online
                && lastSeen == that.lastSeen
                && Objects.equals(teacherId, that.teacherId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(teacherId, online, lastSeen);
    }

    @Override
    public String toString() {
        return "TeacherPresence{"
                + "teacherId='" + teacherId + '\''
                + ", online=" + online
                + ", lastSeen=" + lastSeen
                + '}';
    }
}
