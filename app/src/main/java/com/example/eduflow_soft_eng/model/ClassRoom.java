package com.example.eduflow_soft_eng.model;

import java.util.ArrayList;
import java.util.List;

public class ClassRoom {
    public String classId;
    public String subjectName;
    public String subjectCode;
    public String semester;
    public String section;
    public String department;
    public String facultyId;
    public String facultyName;
    public long createdAt;
    public List<String> studentIds;
    public List<String> studentNames;

    public ClassRoom() {
        this.studentIds = new ArrayList<>();
        this.studentNames = new ArrayList<>();
    }

    public ClassRoom(String classId, String subjectName, String subjectCode, String semester,
                     String section, String department, String facultyId, String facultyName) {
        this.classId = classId;
        this.subjectName = subjectName;
        this.subjectCode = subjectCode;
        this.semester = semester;
        this.section = section;
        this.department = department;
        this.facultyId = facultyId;
        this.facultyName = facultyName;
        this.createdAt = System.currentTimeMillis();
        this.studentIds = new ArrayList<>();
        this.studentNames = new ArrayList<>();
    }
}
