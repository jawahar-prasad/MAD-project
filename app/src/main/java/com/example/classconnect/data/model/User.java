package com.example.classconnect.data.model;

public class User {

    private String userId;
    private String fullName;
    private String email;
    private String role;
    private String profileImageUrl;
    private String profilePicUrl;
    private long createdAt;

    public User() {
        // Empty constructor required for Firebase
    }

    public User(String userId, String fullName, String email, String role, String profileImageUrl, long createdAt) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.profileImageUrl = profileImageUrl;
        this.profilePicUrl = profileImageUrl;
        this.createdAt = createdAt;
    }

    public String getId() {
        return userId;
    }

    public void setId(String id) {
        this.userId = id;
    }

    public String getName() {
        return fullName;
    }

    public void setName(String name) {
        this.fullName = name;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getProfileImageUrl() {
        return (profilePicUrl != null && !profilePicUrl.isEmpty()) ? profilePicUrl : profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
        if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
            this.profilePicUrl = profileImageUrl;
        }
    }

    public String getProfilePicUrl() {
        return (profilePicUrl != null && !profilePicUrl.isEmpty()) ? profilePicUrl : profileImageUrl;
    }

    public void setProfilePicUrl(String profilePicUrl) {
        this.profilePicUrl = profilePicUrl;
        this.profileImageUrl = profilePicUrl;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
