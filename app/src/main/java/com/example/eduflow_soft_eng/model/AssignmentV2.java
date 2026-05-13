package com.example.eduflow_soft_eng.model;

public class AssignmentV2 {
    public String assignmentId;
    public String classId;
    public String title;
    public String description;
    public String attachmentUrl;
    public String attachmentType;
    public String attachmentName;
    public String createdBy;
    public String createdByName;
    public long createdAt;
    public long dueDate;
    public long dueTime;
    public boolean allowLateSubmission;
    public int totalMarks;
    public String assignmentType;
    public String status;

    public AssignmentV2() {}

    public AssignmentV2(String assignmentId, String classId, String title, String description,
                        String createdBy, String createdByName, long dueDate, long dueTime,
                        boolean allowLateSubmission, int totalMarks, String assignmentType) {
        this.assignmentId = assignmentId;
        this.classId = classId;
        this.title = title;
        this.description = description;
        this.createdBy = createdBy;
        this.createdByName = createdByName;
        this.createdAt = System.currentTimeMillis();
        this.dueDate = dueDate;
        this.dueTime = dueTime;
        this.allowLateSubmission = allowLateSubmission;
        this.totalMarks = totalMarks;
        this.assignmentType = assignmentType;
        this.status = "Active";
    }

    public long getFullDeadlineMillis() {
        return dueDate + dueTime;
    }
}
