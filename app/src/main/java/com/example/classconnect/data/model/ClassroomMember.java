package com.example.classconnect.data.model;

public class ClassroomMember {

    private String membershipId;
    private String classroomId;
    private String studentId;
    private String status;
    private long joinedAt;

    public ClassroomMember() {
        // Empty constructor required for Firebase
    }

    public ClassroomMember(String membershipId, String classroomId, String studentId,
                           String status, long joinedAt) {
        this.membershipId = membershipId;
        this.classroomId = classroomId;
        this.studentId = studentId;
        this.status = status;
        this.joinedAt = joinedAt;
    }

    public String getMembershipId() {
        return membershipId;
    }

    public void setMembershipId(String membershipId) {
        this.membershipId = membershipId;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public void setClassroomId(String classroomId) {
        this.classroomId = classroomId;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(long joinedAt) {
        this.joinedAt = joinedAt;
    }
}
