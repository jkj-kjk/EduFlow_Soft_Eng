package com.example.eduflow_soft_eng.model;

public class Announcement {
    public String announcementId;
    public String classId;
    public String title;
    public String message;
    public String postedBy;
    public String postedByName;
    public long postedAt;
    public boolean isPinned;

    public Announcement() {}

    public Announcement(String announcementId, String classId, String title, String message,
                        String postedBy, String postedByName, boolean isPinned) {
        this.announcementId = announcementId;
        this.classId = classId;
        this.title = title;
        this.message = message;
        this.postedBy = postedBy;
        this.postedByName = postedByName;
        this.postedAt = System.currentTimeMillis();
        this.isPinned = isPinned;
    }
}
