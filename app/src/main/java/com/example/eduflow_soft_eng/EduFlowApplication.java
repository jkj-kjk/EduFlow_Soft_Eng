package com.example.eduflow_soft_eng;

import android.app.Application;
import android.util.Log;

import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DatabaseReference;

import com.example.eduflow_soft_eng.model.AssignmentV2;

import androidx.annotation.NonNull;

/**
 * Application entry point.
 *
 * Responsibilities:
 *  - Create notification channels once.
 *  - Attach a Firebase Realtime Database listener on assignments_v2.
 *    When ANY new assignment is added, schedule local AlarmManager alarms.
 *
 * This listener runs as long as the process is alive.  If the process is
 * killed and a new assignment arrives, the user will NOT get a notification
 * until they next open the app – that is the expected trade-off of a purely
 * local (no server) approach.
 *
 * The BootReceiver handles the reboot case for already-seen assignments.
 */
public class EduFlowApplication extends Application {

    private static final String TAG = "EduFlowApp";

    // Track which assignment IDs we've already scheduled in this session
    // to avoid re-scheduling on reconnects / config changes.
    private final java.util.Set<String> seenAssignmentIds =
            java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    @Override
    public void onCreate() {
        super.onCreate();

        // 1. Create notification channels immediately (safe to call multiple times)
        NotificationHelper.createChannels(this);

        // 2. Attach Firebase listener for new assignments
        attachAssignmentListener();

        Log.d(TAG, "EduFlowApplication initialised");
    }

    // ─────────────────────────────────────────────────────────────────────
    // Firebase listener
    // ─────────────────────────────────────────────────────────────────────

    private void attachAssignmentListener() {
        try {
            DatabaseReference ref = FirebaseDatabase.getInstance()
                    .getReference("assignments_v2");

            ref.addChildEventListener(new ChildEventListener() {

                @Override
                public void onChildAdded(@NonNull DataSnapshot snapshot,
                                         String previousChildName) {
                    try {
                        String assignmentId = snapshot.getKey();
                        if (assignmentId == null) return;

                        // Avoid duplicate scheduling (Firebase replays all existing
                        // children when the listener first attaches)
                        if (seenAssignmentIds.contains(assignmentId)) return;
                        seenAssignmentIds.add(assignmentId);

                        AssignmentV2 assignment = snapshot.getValue(AssignmentV2.class);
                        if (assignment == null) return;

                        long deadlineMillis = assignment.getFullDeadlineMillis();
                        long now = System.currentTimeMillis();

                        if (deadlineMillis <= now) {
                            // Assignment already expired – no need to schedule
                            return;
                        }

                        Log.d(TAG, "New assignment detected: " + assignment.title);

                        AlarmScheduler.scheduleForAssignment(
                                getApplicationContext(),
                                assignmentId,
                                assignment.title,
                                assignment.description,
                                assignment.classId,
                                deadlineMillis
                        );

                    } catch (Exception e) {
                        Log.e(TAG, "onChildAdded error", e);
                    }
                }

                @Override public void onChildChanged(@NonNull DataSnapshot s, String p) {}
                @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {
                    // Cancel alarms if assignment is deleted
                    String id = snapshot.getKey();
                    if (id != null) {
                        AlarmScheduler.cancelForAssignment(getApplicationContext(), id);
                        seenAssignmentIds.remove(id);
                    }
                }
                @Override public void onChildMoved(@NonNull DataSnapshot s, String p) {}
                @Override public void onCancelled(@NonNull DatabaseError error) {
                    Log.e(TAG, "Firebase listener cancelled: " + error.getMessage());
                }
            });

            Log.d(TAG, "Firebase assignment listener attached");
        } catch (Exception e) {
            Log.e(TAG, "Failed to attach Firebase listener", e);
        }
    }
}
