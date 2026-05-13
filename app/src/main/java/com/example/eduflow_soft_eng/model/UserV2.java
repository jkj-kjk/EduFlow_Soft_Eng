package com.example.eduflow_soft_eng.model;

public class UserV2 {
    public String userId;
    public String username;
    public String password;
    public String role;
    public String fullName;
    public String email;
    public String phone;
    public String department;
    public String rollNumber;
    public String year;
    public String profilePhotoUrl;
    public long createdAt;

    public UserV2() {}

    public UserV2(String userId, String username, String password, String role,
                  String fullName, String email, String phone, String department,
                  String rollNumber, String year) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.role = role;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.department = department;
        this.rollNumber = rollNumber;
        this.year = year;
        this.profilePhotoUrl = "";
        this.createdAt = System.currentTimeMillis();
    }
}
