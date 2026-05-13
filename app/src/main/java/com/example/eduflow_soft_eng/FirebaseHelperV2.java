package com.example.eduflow_soft_eng;

import com.example.eduflow_soft_eng.model.Announcement;
import com.example.eduflow_soft_eng.model.AssignmentV2;
import com.example.eduflow_soft_eng.model.ClassRoom;
import com.example.eduflow_soft_eng.model.NotificationModel;
import com.example.eduflow_soft_eng.model.Resource;
import com.example.eduflow_soft_eng.model.SubmissionV2;
import com.example.eduflow_soft_eng.model.UserV2;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseHelperV2 {
    private final DatabaseReference db;

    public FirebaseHelperV2() {
        db = FirebaseDatabase.getInstance().getReference();
    }

    // ========== USER METHODS ==========

    public void createUserV2(UserV2 user, SimpleCallback callback) {
        String sanitized = sanitize(user.username);
        db.child("users_v2").child(sanitized).setValue(user)
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getUserV2(String username, UserV2Callback callback) {
        db.child("users_v2").child(sanitize(username)).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                UserV2 u = snap.getValue(UserV2.class);
                if (u != null) callback.onSuccess(u);
                else callback.onFailure("User not found");
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void getAllUsers(String role, UserV2ListCallback callback) {
        String node = "student".equals(role) ? "users" : "faculty".equals(role) ? "faculty" : "users";
        db.child(node).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                List<UserV2> list = new ArrayList<>();
                for (DataSnapshot child : snap.getChildren()) {
                    UserV2 u = child.getValue(UserV2.class);
                    if (u != null) {
                        if (u.role == null || u.role.isEmpty()) u.role = role;
                        if (u.fullName == null || u.fullName.isEmpty()) u.fullName = u.username;
                        if (u.rollNumber == null || u.rollNumber.isEmpty()) u.rollNumber = u.username;
                        list.add(u);
                    }
                }
                callback.onSuccess(list);
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void deleteUser(String username, SimpleCallback callback) {
        db.child("users_v2").child(sanitize(username)).removeValue()
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ========== CLASS METHODS ==========

    public void createClass(ClassRoom cls, SimpleCallback callback) {
        if (cls.classId == null) cls.classId = db.child("classes").push().getKey();
        db.child("classes").child(cls.classId).setValue(cls)
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void updateClass(ClassRoom cls, SimpleCallback callback) {
        db.child("classes").child(cls.classId).setValue(cls)
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void deleteClass(String classId, SimpleCallback callback) {
        db.child("classes").child(classId).removeValue()
            .addOnSuccessListener(a -> {
                db.child("assignments_v2").orderByChild("classId").equalTo(classId).getRef().removeValue();
                db.child("submissions_v2").orderByChild("classId").equalTo(classId).getRef().removeValue();
                db.child("resources").orderByChild("classId").equalTo(classId).getRef().removeValue();
                db.child("announcements").orderByChild("classId").equalTo(classId).getRef().removeValue();
                callback.onSuccess();
            })
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getClassById(String classId, ClassCallback callback) {
        db.child("classes").child(classId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                ClassRoom c = snap.getValue(ClassRoom.class);
                if (c != null) callback.onSuccess(c);
                else callback.onFailure("Class not found");
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void getClassesForFaculty(String facultyId, ClassListCallback callback) {
        db.child("classes").orderByChild("facultyId").equalTo(facultyId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                List<ClassRoom> list = new ArrayList<>();
                for (DataSnapshot child : snap.getChildren()) {
                    ClassRoom c = child.getValue(ClassRoom.class);
                    if (c != null) list.add(c);
                }
                Collections.sort(list, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                callback.onSuccess(list);
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void getClassesForStudent(String studentId, ClassListCallback callback) {
        db.child("classes").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                List<ClassRoom> list = new ArrayList<>();
                for (DataSnapshot child : snap.getChildren()) {
                    ClassRoom c = child.getValue(ClassRoom.class);
                    if (c != null && c.studentIds != null && c.studentIds.contains(studentId)) {
                        list.add(c);
                    }
                }
                Collections.sort(list, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                callback.onSuccess(list);
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void getAllClasses(ClassListCallback callback) {
        db.child("classes").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                List<ClassRoom> list = new ArrayList<>();
                for (DataSnapshot child : snap.getChildren()) {
                    ClassRoom c = child.getValue(ClassRoom.class);
                    if (c != null) list.add(c);
                }
                Collections.sort(list, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                callback.onSuccess(list);
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void addStudentToClass(String classId, String studentId, String studentName, SimpleCallback callback) {
        db.child("classes").child(classId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                ClassRoom c = snap.getValue(ClassRoom.class);
                if (c == null) { callback.onFailure("Class not found"); return; }
                if (c.studentIds == null) c.studentIds = new ArrayList<>();
                if (c.studentNames == null) c.studentNames = new ArrayList<>();
                if (!c.studentIds.contains(studentId)) {
                    c.studentIds.add(studentId);
                    c.studentNames.add(studentName);
                }
                db.child("classes").child(classId).setValue(c)
                    .addOnSuccessListener(a -> callback.onSuccess())
                    .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void removeStudentFromClass(String classId, String studentId, SimpleCallback callback) {
        db.child("classes").child(classId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                ClassRoom c = snap.getValue(ClassRoom.class);
                if (c == null || c.studentIds == null) { callback.onFailure("Class not found"); return; }
                int idx = c.studentIds.indexOf(studentId);
                if (idx >= 0) {
                    c.studentIds.remove(idx);
                    if (c.studentNames != null && idx < c.studentNames.size()) c.studentNames.remove(idx);
                }
                db.child("classes").child(classId).setValue(c)
                    .addOnSuccessListener(a -> callback.onSuccess())
                    .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    // ========== ASSIGNMENT METHODS ==========

    public void createAssignment(AssignmentV2 assignment, SimpleCallback callback) {
        if (assignment.assignmentId == null) assignment.assignmentId = db.child("assignments_v2").push().getKey();
        db.child("assignments_v2").child(assignment.assignmentId).setValue(assignment)
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void deleteAssignment(String assignmentId, SimpleCallback callback) {
        db.child("assignments_v2").child(assignmentId).removeValue()
            .addOnSuccessListener(a -> {
                db.child("submissions_v2").orderByChild("assignmentId").equalTo(assignmentId).getRef().removeValue();
                callback.onSuccess();
            })
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getAssignmentById(String assignmentId, AssignmentCallback callback) {
        db.child("assignments_v2").child(assignmentId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                AssignmentV2 a = snap.getValue(AssignmentV2.class);
                if (a != null) callback.onSuccess(a);
                else callback.onFailure("Assignment not found");
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void getAssignmentsForClass(String classId, AssignmentListCallback callback) {
        db.child("assignments_v2").orderByChild("classId").equalTo(classId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                List<AssignmentV2> list = new ArrayList<>();
                for (DataSnapshot child : snap.getChildren()) {
                    AssignmentV2 a = child.getValue(AssignmentV2.class);
                    if (a != null) list.add(a);
                }
                Collections.sort(list, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                callback.onSuccess(list);
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    // ========== SUBMISSION METHODS ==========

    public void submitAssignment(SubmissionV2 submission, SimpleCallback callback) {
        if (submission.submissionId == null) submission.submissionId = db.child("submissions_v2").push().getKey();
        db.child("submissions_v2").child(submission.submissionId).setValue(submission)
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void updateSubmissionStatus(String submissionId, String status, String feedback, int marks, SimpleCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("submissionStatus", status);
        updates.put("feedback", feedback);
        updates.put("marks", marks);
        updates.put("reviewedAt", System.currentTimeMillis());
        db.child("submissions_v2").child(submissionId).updateChildren(updates)
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getSubmissionsForAssignment(String assignmentId, SubmissionListCallback callback) {
        db.child("submissions_v2").orderByChild("assignmentId").equalTo(assignmentId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                List<SubmissionV2> list = new ArrayList<>();
                for (DataSnapshot child : snap.getChildren()) {
                    SubmissionV2 s = child.getValue(SubmissionV2.class);
                    if (s != null) list.add(s);
                }
                Collections.sort(list, (a, b) -> Long.compare(b.submittedAt, a.submittedAt));
                callback.onSuccess(list);
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void getSubmissionForStudent(String assignmentId, String studentId, SubmissionCallback callback) {
        db.child("submissions_v2").orderByChild("assignmentId").equalTo(assignmentId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                for (DataSnapshot child : snap.getChildren()) {
                    SubmissionV2 s = child.getValue(SubmissionV2.class);
                    if (s != null && studentId.equals(s.studentId)) {
                        callback.onSuccess(s);
                        return;
                    }
                }
                callback.onFailure("No submission found");
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    // ========== RESOURCE METHODS ==========

    public void createResource(Resource resource, SimpleCallback callback) {
        if (resource.resourceId == null) resource.resourceId = db.child("resources").push().getKey();
        db.child("resources").child(resource.resourceId).setValue(resource)
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void deleteResource(String resourceId, SimpleCallback callback) {
        db.child("resources").child(resourceId).removeValue()
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getResourcesForClass(String classId, ResourceListCallback callback) {
        db.child("resources").orderByChild("classId").equalTo(classId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                List<Resource> list = new ArrayList<>();
                for (DataSnapshot child : snap.getChildren()) {
                    Resource r = child.getValue(Resource.class);
                    if (r != null) list.add(r);
                }
                Collections.sort(list, (a, b) -> Long.compare(b.uploadedAt, a.uploadedAt));
                callback.onSuccess(list);
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    // ========== ANNOUNCEMENT METHODS ==========

    public void createAnnouncement(Announcement announcement, SimpleCallback callback) {
        if (announcement.announcementId == null) announcement.announcementId = db.child("announcements").push().getKey();
        db.child("announcements").child(announcement.announcementId).setValue(announcement)
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void deleteAnnouncement(String announcementId, SimpleCallback callback) {
        db.child("announcements").child(announcementId).removeValue()
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getAnnouncementsForClass(String classId, AnnouncementListCallback callback) {
        db.child("announcements").orderByChild("classId").equalTo(classId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                List<Announcement> list = new ArrayList<>();
                for (DataSnapshot child : snap.getChildren()) {
                    Announcement a = child.getValue(Announcement.class);
                    if (a != null) list.add(a);
                }
                Collections.sort(list, (a, b) -> {
                    if (a.isPinned != b.isPinned) return a.isPinned ? -1 : 1;
                    return Long.compare(b.postedAt, a.postedAt);
                });
                callback.onSuccess(list);
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    // ========== NOTIFICATION METHODS ==========

    public void createNotification(NotificationModel notification, SimpleCallback callback) {
        if (notification.notificationId == null) notification.notificationId = db.child("notifications").push().getKey();
        db.child("notifications").child(notification.userId).child(notification.notificationId).setValue(notification)
            .addOnSuccessListener(a -> { if (callback != null) callback.onSuccess(); })
            .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    public void getNotificationsForUser(String userId, NotificationListCallback callback) {
        db.child("notifications").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                List<NotificationModel> list = new ArrayList<>();
                for (DataSnapshot child : snap.getChildren()) {
                    NotificationModel n = child.getValue(NotificationModel.class);
                    if (n != null) list.add(n);
                }
                Collections.sort(list, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                callback.onSuccess(list);
            }
            @Override public void onCancelled(DatabaseError error) {
                callback.onFailure(error.getMessage());
            }
        });
    }

    public void markNotificationRead(String userId, String notificationId, SimpleCallback callback) {
        db.child("notifications").child(userId).child(notificationId).child("isRead").setValue(true)
            .addOnSuccessListener(a -> callback.onSuccess())
            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ========== FCM TOPICS - NO TOKEN MANAGEMENT NEEDED ==========

    
    // ========== ANALYTICS METHODS ==========

    public void getFacultyAnalytics(String facultyId, FacultyAnalyticsCallback callback) {
        getClassesForFaculty(facultyId, new ClassListCallback() {
            @Override public void onSuccess(List<ClassRoom> classes) {
                int totalStudents = 0;
                for (ClassRoom c : classes) {
                    if (c.studentIds != null) totalStudents += c.studentIds.size();
                }
                final int finalTotalStudents = totalStudents;
                final int[] totalAssignments = {0};
                final int[] pendingSubmissions = {0};
                final int[] totalMarks = {0};
                final int[] markedCount = {0};
                final int[] lateCount = {0};
                if (classes.isEmpty()) {
                    callback.onSuccess(finalTotalStudents, 0, 0, 0, 0, 0);
                    return;
                }
                final int[] processed = {0};
                for (ClassRoom c : classes) {
                    db.child("assignments_v2").orderByChild("classId").equalTo(c.classId).addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override public void onDataChange(DataSnapshot snap) {
                            for (DataSnapshot child : snap.getChildren()) {
                                AssignmentV2 a = child.getValue(AssignmentV2.class);
                                if (a != null) {
                                    totalAssignments[0]++;
                                    if (c.studentIds != null) pendingSubmissions[0] += c.studentIds.size();
                                }
                            }
                            db.child("submissions_v2").orderByChild("classId").equalTo(c.classId).addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override public void onDataChange(DataSnapshot subSnap) {
                                    for (DataSnapshot sub : subSnap.getChildren()) {
                                        SubmissionV2 s = sub.getValue(SubmissionV2.class);
                                        if (s != null) {
                                            pendingSubmissions[0]--;
                                            if (s.isLate) lateCount[0]++;
                                            if (s.marks >= 0) {
                                                totalMarks[0] += s.marks;
                                                markedCount[0]++;
                                            }
                                        }
                                    }
                                    processed[0]++;
                                    if (processed[0] >= classes.size()) {
                                        int avgMarks = markedCount[0] > 0 ? totalMarks[0] / markedCount[0] : 0;
                                        callback.onSuccess(finalTotalStudents, totalAssignments[0], Math.max(0, pendingSubmissions[0]), avgMarks, lateCount[0], markedCount[0]);
                                    }
                                }
                                @Override public void onCancelled(DatabaseError error) {}
                            });
                        }
                        @Override public void onCancelled(DatabaseError error) {}
                    });
                }
            }
            @Override public void onFailure(String error) { callback.onFailure(error); }
        });
    }

    public void getStudentAnalytics(String studentId, StudentAnalyticsCallback callback) {
        db.child("submissions_v2").orderByChild("studentId").equalTo(studentId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(DataSnapshot snap) {
                int totalSubmissions = 0;
                int totalMarks = 0;
                int markedCount = 0;
                int lateCount = 0;
                for (DataSnapshot child : snap.getChildren()) {
                    SubmissionV2 s = child.getValue(SubmissionV2.class);
                    if (s != null) {
                        totalSubmissions++;
                        if (s.isLate) lateCount++;
                        if (s.marks >= 0) {
                            totalMarks += s.marks;
                            markedCount++;
                        }
                    }
                }
                final int finalTotalSubmissions = totalSubmissions;
                final int finalTotalMarks = totalMarks;
                final int finalMarkedCount = markedCount;
                final int finalLateCount = lateCount;
                final int[] totalAssignments = {0};
                db.child("assignments_v2").addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override public void onDataChange(DataSnapshot assignSnap) {
                        for (DataSnapshot child : assignSnap.getChildren()) {
                            AssignmentV2 a = child.getValue(AssignmentV2.class);
                            if (a != null) {
                                db.child("classes").child(a.classId).addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override public void onDataChange(DataSnapshot classSnap) {
                                        ClassRoom c = classSnap.getValue(ClassRoom.class);
                                        if (c != null && c.studentIds != null && c.studentIds.contains(studentId)) {
                                            totalAssignments[0]++;
                                        }
                                    }
                                    @Override public void onCancelled(DatabaseError error) {}
                                });
                            }
                        }
                        int completion = totalAssignments[0] > 0 ? (finalTotalSubmissions * 100 / totalAssignments[0]) : 0;
                        int avgMarks = finalMarkedCount > 0 ? finalTotalMarks / finalMarkedCount : 0;
                        int pending = totalAssignments[0] - finalTotalSubmissions;
                        callback.onSuccess(completion, avgMarks, pending, finalTotalSubmissions, finalLateCount, totalAssignments[0]);
                    }
                    @Override public void onCancelled(DatabaseError error) {}
                });
            }
            @Override public void onCancelled(DatabaseError error) { callback.onFailure(error.getMessage()); }
        });
    }

    // ========== UTILS ==========

    private String sanitize(String input) {
        return input != null ? input.replaceAll("[^a-zA-Z0-9_]", "_") : "";
    }

    // ========== CALLBACK INTERFACES ==========

    public interface SimpleCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public interface UserV2Callback {
        void onSuccess(UserV2 user);
        void onFailure(String error);
    }

    public interface UserV2ListCallback {
        void onSuccess(List<UserV2> users);
        void onFailure(String error);
    }

    public interface ClassCallback {
        void onSuccess(ClassRoom cls);
        void onFailure(String error);
    }

    public interface ClassListCallback {
        void onSuccess(List<ClassRoom> classes);
        void onFailure(String error);
    }

    public interface AssignmentCallback {
        void onSuccess(AssignmentV2 assignment);
        void onFailure(String error);
    }

    public interface AssignmentListCallback {
        void onSuccess(List<AssignmentV2> assignments);
        void onFailure(String error);
    }

    public interface SubmissionCallback {
        void onSuccess(SubmissionV2 submission);
        void onFailure(String error);
    }

    public interface SubmissionListCallback {
        void onSuccess(List<SubmissionV2> submissions);
        void onFailure(String error);
    }

    public interface ResourceListCallback {
        void onSuccess(List<Resource> resources);
        void onFailure(String error);
    }

    public interface AnnouncementListCallback {
        void onSuccess(List<Announcement> announcements);
        void onFailure(String error);
    }

    public interface NotificationListCallback {
        void onSuccess(List<NotificationModel> notifications);
        void onFailure(String error);
    }

    public interface TokenCallback {
        void onSuccess(String token);
        void onFailure(String error);
    }

    public interface TokenListCallback {
        void onSuccess(List<String> tokens);
        void onFailure(String error);
    }

    public interface FacultyAnalyticsCallback {
        void onSuccess(int totalStudents, int totalAssignments, int pendingSubmissions, int avgMarks, int lateSubmissions, int totalReviewed);
        void onFailure(String error);
    }

    public interface StudentAnalyticsCallback {
        void onSuccess(int completionPercent, int avgMarks, int pending, int submitted, int late, int total);
        void onFailure(String error);
    }
}
