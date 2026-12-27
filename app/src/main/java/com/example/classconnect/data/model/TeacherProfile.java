package com.example.classconnect.data.model;

import java.util.Objects;

/**
 * Non-PII public projection of a teacher profile for student classroom views.
 * Intentionally excludes email and private account metadata.
 */
public class TeacherProfile {

    private String teacherId;
    private String fullName;
    private String profilePicUrl;
    private long updatedAt;

    public TeacherProfile() {
        // Empty constructor required for Firestore and Gson
    }

    public TeacherProfile(String teacherId, String fullName, String profilePicUrl, long updatedAt) {
        this.teacherId = teacherId;
        this.fullName = fullName;
        this.profilePicUrl = profilePicUrl;
        this.updatedAt = updatedAt;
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

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TeacherProfile)) {
            return false;
        }
        TeacherProfile that = (TeacherProfile) o;
        return updatedAt == that.updatedAt
                && Objects.equals(teacherId, that.teacherId)
                && Objects.equals(fullName, that.fullName)
                && Objects.equals(profilePicUrl, that.profilePicUrl);
    }

    @Override
    public int hashCode() {
        return Objects.hash(teacherId, fullName, profilePicUrl, updatedAt);
    }
}
