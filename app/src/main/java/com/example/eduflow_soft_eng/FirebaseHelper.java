package com.example.eduflow_soft_eng;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

public class FirebaseHelper {
    private DatabaseReference databaseReference;
    
    public FirebaseHelper() {
        try {
            // Use default Firebase instance (auto-initialized by google-services.json)
            FirebaseDatabase database = FirebaseDatabase.getInstance();
            databaseReference = database.getReference();
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize Firebase: " + e.getMessage());
        }
    }
    
    public interface AuthCallback {
        void onSuccess(String role);
        void onFailure(String error);
    }

    public void authenticateUser(String username, String password, String role, AuthCallback callback) {
        String sanitizedUsername = username.replaceAll("[^a-zA-Z0-9_]", "_");

        if ("admin".equals(role)) {
            if (!"admin".equals(username)) {
                callback.onFailure("Admin username must be 'admin'");
                return;
            }
            databaseReference.child("admin").child("password").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot dataSnapshot) {
                    String adminPassword = dataSnapshot.getValue(String.class);
                    if (adminPassword != null && adminPassword.equals(password)) {
                        callback.onSuccess("admin");
                    } else {
                        callback.onFailure("Invalid admin credentials");
                    }
                }

                @Override
                public void onCancelled(DatabaseError databaseError) {
                    callback.onFailure("Database error: " + databaseError.getMessage());
                }
            });
        } else if ("student".equals(role)) {
            databaseReference.child("users").child(sanitizedUsername).child("password").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot dataSnapshot) {
                    String userPassword = dataSnapshot.getValue(String.class);
                    if (userPassword != null && userPassword.equals(password)) {
                        callback.onSuccess("student");
                    } else {
                        callback.onFailure("Invalid student credentials");
                    }
                }

                @Override
                public void onCancelled(DatabaseError databaseError) {
                    callback.onFailure("Database error: " + databaseError.getMessage());
                }
            });
        } else if ("faculty".equals(role)) {
            databaseReference.child("faculty").child(sanitizedUsername).child("password").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot dataSnapshot) {
                    String userPassword = dataSnapshot.getValue(String.class);
                    if (userPassword != null && userPassword.equals(password)) {
                        callback.onSuccess("faculty");
                    } else {
                        callback.onFailure("Invalid faculty credentials");
                    }
                }

                @Override
                public void onCancelled(DatabaseError databaseError) {
                    callback.onFailure("Database error: " + databaseError.getMessage());
                }
            });
        } else {
            callback.onFailure("Invalid role selected");
        }
    }
    
    public interface UserCreationCallback {
        void onSuccess();
        void onFailure(String error);
    }
    
    public void createUser(String username, String password, String role, UserCreationCallback callback) {
        // Sanitize username for Firebase path (remove dots and special characters)
        String sanitizedUsername = username.replaceAll("[^a-zA-Z0-9_]", "_");

        User user = new User(sanitizedUsername, password); // Use sanitized username in User object
        String node = "student".equals(role) ? "users" : "faculty".equals(role) ? "faculty" : "users";
        databaseReference.child(node).child(sanitizedUsername).setValue(user)
            .addOnSuccessListener(aVoid -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure("Failed to create user: " + e.getMessage()));
    }
    
    public static class User {
        public String username;
        public String password;
        
        public User() {
            // Default constructor for Firebase
        }
        
        public User(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }
    
    public static class StudentProfile {
        public String fullName;
        public String email;
        public String phone;
        public String department;
        public String rollNumber;
        public String year;
        public String profilePhotoUrl;
        
        public StudentProfile() {
            // Default constructor for Firebase
        }
        
        public StudentProfile(String fullName, String email, String phone, String department, String rollNumber, String year) {
            this.fullName = fullName;
            this.email = email;
            this.phone = phone;
            this.department = department;
            this.rollNumber = rollNumber;
            this.year = year;
            this.profilePhotoUrl = "";
        }
        
        public StudentProfile(String fullName, String email, String phone, String department, String rollNumber, String year, String profilePhotoUrl) {
            this.fullName = fullName;
            this.email = email;
            this.phone = phone;
            this.department = department;
            this.rollNumber = rollNumber;
            this.year = year;
            this.profilePhotoUrl = profilePhotoUrl;
        }
    }
    
    public interface ProfileCallback {
        void onSuccess(StudentProfile profile);
        void onFailure(String error);
    }
    
    public interface ProfileSaveCallback {
        void onSuccess();
        void onFailure(String error);
    }
    
    public void getStudentProfile(String username, ProfileCallback callback) {
        String sanitizedUsername = username.replaceAll("[^a-zA-Z0-9_]", "_");
        databaseReference.child("profiles").child(sanitizedUsername).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                StudentProfile profile = dataSnapshot.getValue(StudentProfile.class);
                if (profile != null) {
                    callback.onSuccess(profile);
                } else {
                    callback.onFailure("Profile not found");
                }
            }
            
            @Override
            public void onCancelled(DatabaseError databaseError) {
                callback.onFailure("Database error: " + databaseError.getMessage());
            }
        });
    }
    
    public void saveStudentProfile(String username, StudentProfile profile, ProfileSaveCallback callback) {
        String sanitizedUsername = username.replaceAll("[^a-zA-Z0-9_]", "_");
        databaseReference.child("profiles").child(sanitizedUsername).setValue(profile)
            .addOnSuccessListener(aVoid -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure("Failed to save profile: " + e.getMessage()));
    }

    public void saveProfilePhotoUrl(String username, String photoUrl, ProfileSaveCallback callback) {
        String sanitizedUsername = username.replaceAll("[^a-zA-Z0-9_]", "_");
        databaseReference.child("profiles").child(sanitizedUsername).child("profilePhotoUrl").setValue(photoUrl)
            .addOnSuccessListener(aVoid -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure("Failed to save photo URL: " + e.getMessage()));
    }

    // ===== Assignment & Submission Methods =====

    public static class Assignment {
        public String id;
        public String title;
        public String description;
        public String createdBy;
        public long createdAt;
        public long deadline;
        public String fileUrl;
        public String fileName;

        public Assignment() {}

        public Assignment(String id, String title, String description, String createdBy, long deadline, String fileUrl, String fileName) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.createdBy = createdBy;
            this.createdAt = System.currentTimeMillis();
            this.deadline = deadline;
            this.fileUrl = fileUrl;
            this.fileName = fileName;
        }
    }

    public static class Submission {
        public String assignmentId;
        public String studentUsername;
        public long submittedAt;
        public String fileUrl;
        public String fileName;
        public int marks;
        public String status; // "submitted", "graded"

        public Submission() {}

        public Submission(String assignmentId, String studentUsername, String fileUrl, String fileName) {
            this.assignmentId = assignmentId;
            this.studentUsername = studentUsername;
            this.submittedAt = System.currentTimeMillis();
            this.fileUrl = fileUrl;
            this.fileName = fileName;
            this.marks = -1;
            this.status = "submitted";
        }
    }

    public interface AssignmentCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public interface AssignmentListCallback {
        void onSuccess(java.util.List<Assignment> assignments);
        void onFailure(String error);
    }

    public interface SubmissionCallback {
        void onSuccess(java.util.List<Submission> submissions);
        void onFailure(String error);
    }

    public void createAssignment(Assignment assignment, AssignmentCallback callback) {
        if (assignment.id == null) {
            assignment.id = databaseReference.child("assignments").push().getKey();
        }
        databaseReference.child("assignments").child(assignment.id).setValue(assignment)
            .addOnSuccessListener(aVoid -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure("Failed to create assignment: " + e.getMessage()));
    }

    public void getAllAssignments(AssignmentListCallback callback) {
        databaseReference.child("assignments").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                java.util.List<Assignment> list = new java.util.ArrayList<>();
                for (DataSnapshot snap : dataSnapshot.getChildren()) {
                    Assignment a = snap.getValue(Assignment.class);
                    if (a != null) list.add(a);
                }
                callback.onSuccess(list);
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                callback.onFailure("Database error: " + databaseError.getMessage());
            }
        });
    }

    public void submitAssignment(Submission submission, AssignmentCallback callback) {
        databaseReference.child("submissions")
            .child(submission.assignmentId)
            .child(submission.studentUsername)
            .setValue(submission)
            .addOnSuccessListener(aVoid -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure("Failed to submit: " + e.getMessage()));
    }

    public void getSubmissionsForStudent(String studentUsername, SubmissionCallback callback) {
        databaseReference.child("submissions").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                java.util.List<Submission> list = new java.util.ArrayList<>();
                for (DataSnapshot assignmentSnap : dataSnapshot.getChildren()) {
                    for (DataSnapshot studentSnap : assignmentSnap.getChildren()) {
                        Submission s = studentSnap.getValue(Submission.class);
                        if (s != null && s.studentUsername.equals(studentUsername)) {
                            list.add(s);
                        }
                    }
                }
                callback.onSuccess(list);
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                callback.onFailure("Database error: " + databaseError.getMessage());
            }
        });
    }

    public void getSubmissionsForAssignment(String assignmentId, SubmissionCallback callback) {
        databaseReference.child("submissions").child(assignmentId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                java.util.List<Submission> list = new java.util.ArrayList<>();
                for (DataSnapshot snap : dataSnapshot.getChildren()) {
                    Submission s = snap.getValue(Submission.class);
                    if (s != null) list.add(s);
                }
                callback.onSuccess(list);
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                callback.onFailure("Database error: " + databaseError.getMessage());
            }
        });
    }

    public void gradeSubmission(String assignmentId, String studentUsername, int marks, AssignmentCallback callback) {
        databaseReference.child("submissions").child(assignmentId).child(studentUsername).child("marks").setValue(marks)
            .addOnSuccessListener(aVoid -> {
                databaseReference.child("submissions").child(assignmentId).child(studentUsername).child("status").setValue("graded")
                    .addOnSuccessListener(aVoid2 -> callback.onSuccess())
                    .addOnFailureListener(e -> callback.onFailure("Failed to update status: " + e.getMessage()));
            })
            .addOnFailureListener(e -> callback.onFailure("Failed to grade: " + e.getMessage()));
    }
}
