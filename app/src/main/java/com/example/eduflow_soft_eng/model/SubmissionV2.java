package com.example.eduflow_soft_eng.model;

public class SubmissionV2 {
    public String submissionId;
    public String assignmentId;
    public String classId;
    public String studentId;
    public String studentName;
    public long submittedAt;
    public String fileUrl;
    public String fileType;
    public String fileName;
    public int marks;
    public String feedback;
    public long reviewedAt;
    public String submissionStatus;
    public boolean isLate;

    public SubmissionV2() {}

    public SubmissionV2(String submissionId, String assignmentId, String classId,
                        String studentId, String studentName, String fileUrl,
                        String fileType, String fileName, boolean isLate) {
        this.submissionId = submissionId;
        this.assignmentId = assignmentId;
        this.classId = classId;
        this.studentId = studentId;
        this.studentName = studentName;
        this.submittedAt = System.currentTimeMillis();
        this.fileUrl = fileUrl;
        this.fileType = fileType;
        this.fileName = fileName;
        this.marks = -1;
        this.feedback = "";
        this.reviewedAt = 0;
        this.submissionStatus = isLate ? "Late Submission" : "Submitted";
        this.isLate = isLate;
    }
}
