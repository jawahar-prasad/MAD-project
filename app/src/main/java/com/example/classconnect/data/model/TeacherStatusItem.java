package com.example.classconnect.data.model;

import java.util.Objects;

/**
 * UI projection combining non-PII teacher identity, summarized subjects, and effective
 * presence status for display on the Student Dashboard.
 */
public class TeacherStatusItem {

    private String teacherId;
    private String fullName;
    private String profilePicUrl;
    private String subjectSummary;
    private boolean online;
    private long lastSeen;

    public TeacherStatusItem() {
        // Empty constructor required for Firestore and Gson
    }

    public TeacherStatusItem(String teacherId, String fullName, String profilePicUrl,
                             String subjectSummary, boolean online, long lastSeen) {
        this.teacherId = teacherId;
        this.fullName = fullName;
        this.profilePicUrl = profilePicUrl;
        this.subjectSummary = subjectSummary;
        this.online = online;
        this.lastSeen = lastSeen;
    }

    public String getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(String teacherId) {
        this.teacherId = teacherId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getProfilePicUrl() {
        return profilePicUrl;
    }

    public void setProfilePicUrl(String profilePicUrl) {
        this.profilePicUrl = profilePicUrl;
    }

    public String getSubjectSummary() {
        return subjectSummary;
    }

    public void setSubjectSummary(String subjectSummary) {
        this.subjectSummary = subjectSummary;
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

    /**
     * Checks whether identity-related fields match another item so adapter payload diffing
     * can update presence status without unnecessary avatar reloads.
     *
     * @param other the item to compare against
     * @return true if teacherId, fullName, profilePicUrl, and subjectSummary all match
     */
    public boolean hasSameIdentity(TeacherStatusItem other) {
        if (other == null) {
            return false;
        }
        return Objects.equals(teacherId, other.teacherId)
                && Objects.equals(fullName, other.fullName)
                && Objects.equals(profilePicUrl, other.profilePicUrl)
                && Objects.equals(subjectSummary, other.subjectSummary);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TeacherStatusItem)) {
            return false;
        }
        TeacherStatusItem that = (TeacherStatusItem) o;
        return online == that.online
                && lastSeen == that.lastSeen
                && Objects.equals(teacherId, that.teacherId)
                && Objects.equals(fullName, that.fullName)
                && Objects.equals(profilePicUrl, that.profilePicUrl)
                && Objects.equals(subjectSummary, that.subjectSummary);
    }

    @Override
    public int hashCode() {
        return Objects.hash(teacherId, fullName, profilePicUrl, subjectSummary, online, lastSeen);
    }
}
