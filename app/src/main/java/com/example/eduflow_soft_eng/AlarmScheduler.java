package com.example.eduflow_soft_eng;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/**
 * Schedules and cancels alarms for assignment notifications via AlarmManager.
 *
 * Two alarms per assignment:
 *   1. Immediate  – fires ~10 seconds after scheduling (for testing: every minute)
 *   2. Reminder   – fires 24 hours before the deadline
 *
 * Request-code convention to avoid PendingIntent collisions:
 *   Immediate : abs(assignmentId.hashCode()) * 2
 *   Reminder  : abs(assignmentId.hashCode()) * 2 + 1
 */
public class AlarmScheduler {

    private static final String TAG = "AlarmScheduler";

    // Extras keys sent to the BroadcastReceiver
    public static final String EXTRA_ASSIGNMENT_ID    = "assignmentId";
    public static final String EXTRA_ASSIGNMENT_TITLE = "assignmentTitle";
    public static final String EXTRA_DESCRIPTION      = "description";
    public static final String EXTRA_CLASS_ID         = "classId";
    public static final String EXTRA_TYPE             = "notifType"; // "immediate" | "reminder"

    public static final String TYPE_IMMEDIATE = "immediate";
    public static final String TYPE_REMINDER  = "reminder";

    // ── Delay for the "immediate" alarm (10 seconds). ─────────────────────
    // Change to  60_000L  to test one-per-minute behaviour.
    private static final long IMMEDIATE_DELAY_MS  = 10_000L;      // 10 s
    private static final long REMINDER_BEFORE_MS  = 24 * 60 * 60 * 1000L; // 24 h

    // ─────────────────────────────────────────────────────────────────────
    // Schedule both alarms for an assignment
    // ─────────────────────────────────────────────────────────────────────

    public static void scheduleForAssignment(Context context,
                                             String assignmentId,
                                             String title,
                                             String description,
                                             String classId,
                                             long deadlineMillis) {

        long now = System.currentTimeMillis();

        // 1. Immediate alarm
        long immediateAt = now + IMMEDIATE_DELAY_MS;
        schedule(context, assignmentId, title, description, classId,
                immediateAt, TYPE_IMMEDIATE);

        // 2. Reminder alarm (24 h before deadline) – only schedule if in the future
        long reminderAt = deadlineMillis - REMINDER_BEFORE_MS;
        if (reminderAt > now) {
            schedule(context, assignmentId, title, description, classId,
                    reminderAt, TYPE_REMINDER);
        } else {
            Log.d(TAG, "Reminder skipped – deadline is within 24 h or already past");
        }

        // Persist so BootReceiver can re-schedule after reboot
        AssignmentAlarmStore.save(context, assignmentId, title, description,
                classId, deadlineMillis);

        Log.d(TAG, "Scheduled alarms for assignment: " + assignmentId);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Cancel both alarms (call when assignment is deleted, etc.)
    // ─────────────────────────────────────────────────────────────────────

    public static void cancelForAssignment(Context context, String assignmentId) {
        cancelAlarm(context, assignmentId, TYPE_IMMEDIATE);
        cancelAlarm(context, assignmentId, TYPE_REMINDER);
        AssignmentAlarmStore.remove(context, assignmentId);
        Log.d(TAG, "Cancelled alarms for assignment: " + assignmentId);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Internal: set a single exact alarm
    // ─────────────────────────────────────────────────────────────────────

    private static void schedule(Context context,
                                 String assignmentId,
                                 String title,
                                 String description,
                                 String classId,
                                 long triggerAtMillis,
                                 String type) {

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        PendingIntent pi = buildPendingIntent(context, assignmentId, title,
                description, classId, type);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+: need SCHEDULE_EXACT_ALARM or use setAndAllowWhileIdle
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
            } else {
                // Fall back – still works but may be slightly delayed
                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        }

        Log.d(TAG, "Alarm set [" + type + "] for " + assignmentId
                + " at " + new java.util.Date(triggerAtMillis));
    }

    private static void cancelAlarm(Context context, String assignmentId, String type) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        PendingIntent pi = buildPendingIntent(context, assignmentId,
                "", "", "", type);
        alarmManager.cancel(pi);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Build PendingIntent pointing at AssignmentNotificationReceiver
    // ─────────────────────────────────────────────────────────────────────

    public static PendingIntent buildPendingIntent(Context context,
                                                    String assignmentId,
                                                    String title,
                                                    String description,
                                                    String classId,
                                                    String type) {
        Intent intent = new Intent(context, AssignmentNotificationReceiver.class);
        intent.setAction("com.example.eduflow.NOTIFY_" + assignmentId + "_" + type);
        intent.putExtra(EXTRA_ASSIGNMENT_ID,    assignmentId);
        intent.putExtra(EXTRA_ASSIGNMENT_TITLE, title);
        intent.putExtra(EXTRA_DESCRIPTION,      description);
        intent.putExtra(EXTRA_CLASS_ID,         classId);
        intent.putExtra(EXTRA_TYPE,             type);

        int requestCode = computeRequestCode(assignmentId, type);

        return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );
    }

    // Use a deterministic, unique request code per assignment+type
    private static int computeRequestCode(String assignmentId, String type) {
        int hash = Math.abs(assignmentId.hashCode());
        return TYPE_IMMEDIATE.equals(type) ? hash * 2 : hash * 2 + 1;
    }
}
