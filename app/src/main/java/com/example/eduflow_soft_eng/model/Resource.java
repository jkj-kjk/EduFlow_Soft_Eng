package com.example.eduflow_soft_eng.model;

public class Resource {
    public String resourceId;
    public String classId;
    public String title;
    public String description;
    public String fileUrl;
    public String fileType;
    public String fileName;
    public String uploadedBy;
    public String uploadedByName;
    public long uploadedAt;
    public String resourceType;

    public Resource() {}

    public Resource(String resourceId, String classId, String title, String description,
                    String fileUrl, String fileType, String fileName,
                    String uploadedBy, String uploadedByName, String resourceType) {
        this.resourceId = resourceId;
        this.classId = classId;
        this.title = title;
        this.description = description;
        this.fileUrl = fileUrl;
        this.fileType = fileType;
        this.fileName = fileName;
        this.uploadedBy = uploadedBy;
        this.uploadedByName = uploadedByName;
        this.uploadedAt = System.currentTimeMillis();
        this.resourceType = resourceType;
    }
}
