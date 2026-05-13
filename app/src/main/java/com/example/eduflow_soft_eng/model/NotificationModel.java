package com.example.eduflow_soft_eng.model;

public class NotificationModel {
    public String notificationId;
    public String userId;
    public String title;
    public String message;
    public String type;
    public String classId;
    public String assignmentId;
    public long createdAt;
    public boolean isRead;

    public NotificationModel() {}

    public NotificationModel(String notificationId, String userId, String title, String message,
                             String type, String classId, String assignmentId) {
        this.notificationId = notificationId;
        this.userId = userId;
        this.title = title;
        this.message = message;
        this.type = type;
        this.classId = classId;
        this.assignmentId = assignmentId;
        this.createdAt = System.currentTimeMillis();
        this.isRead = false;
    }
}
