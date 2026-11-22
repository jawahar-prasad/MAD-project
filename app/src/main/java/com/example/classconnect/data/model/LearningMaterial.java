package com.example.classconnect.data.model;

public class LearningMaterial {

    private String materialId;
    private String classroomId;
    private String teacherId;
    private String title;
    private String description;
    private String fileUrl;
    private String fileType;
    private long uploadedAt;

    public LearningMaterial() {
        // Empty constructor required for Firebase
    }

    public LearningMaterial(String materialId, String classroomId, String teacherId,
                            String title, String description, String fileUrl,
                            String fileType, long uploadedAt) {
        this.materialId = materialId;
        this.classroomId = classroomId;
        this.teacherId = teacherId;
        this.title = title;
        this.description = description;
        this.fileUrl = fileUrl;
        this.fileType = fileType;
        this.uploadedAt = uploadedAt;
    }

    public String getId() {
        return materialId;
    }

    public void setId(String id) {
        this.materialId = id;
    }

    public String getUploadedBy() {
        return teacherId;
    }

    public void setUploadedBy(String uploadedBy) {
        this.teacherId = uploadedBy;
    }

    public String getMaterialId() {
        return materialId;
    }

    public void setMaterialId(String materialId) {
        this.materialId = materialId;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public long getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(long uploadedAt) {
        this.uploadedAt = uploadedAt;
    }
}
