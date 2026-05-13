package com.example.eduflow_soft_eng;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * BroadcastReceiver fired by AlarmManager when a scheduled alarm triggers.
 * Builds the notification text and delegates to NotificationHelper.
 *
 * Works even when the app is killed – the receiver is declared in the manifest
 * and Android wakes the process just to run onReceive().
 */
public class AssignmentNotificationReceiver extends BroadcastReceiver {

    private static final String TAG = "NotifReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        String assignmentId = intent.getStringExtra(AlarmScheduler.EXTRA_ASSIGNMENT_ID);
        String title        = intent.getStringExtra(AlarmScheduler.EXTRA_ASSIGNMENT_TITLE);
        String description  = intent.getStringExtra(AlarmScheduler.EXTRA_DESCRIPTION);
        String classId      = intent.getStringExtra(AlarmScheduler.EXTRA_CLASS_ID);
        String type         = intent.getStringExtra(AlarmScheduler.EXTRA_TYPE);

        if (assignmentId == null || title == null) {
            Log.e(TAG, "Missing extras – ignoring alarm");
            return;
        }

        Log.d(TAG, "Alarm fired [" + type + "] for: " + title);

        // Ensure notification channels exist (needed on first cold-start)
        NotificationHelper.createChannels(context);

        if (AlarmScheduler.TYPE_IMMEDIATE.equals(type)) {
            showImmediate(context, assignmentId, title, description, classId);
        } else {
            showReminder(context, assignmentId, title, classId);
        }
    }

    // ── Immediate notification ────────────────────────────────────────────

    private void showImmediate(Context context,
                               String assignmentId,
                               String title,
                               String description,
                               String classId) {

        String notifTitle = "New Assignment";
        String body = "\"" + title + "\" has been posted."
                + (description != null && !description.isEmpty()
                   ? "\n" + truncate(description, 80) : "");

        int notifId = Math.abs(assignmentId.hashCode()) * 2;

        NotificationHelper.showNotification(context, notifId,
                NotificationHelper.CHANNEL_ID_ASSIGNMENTS,
                notifTitle, body, assignmentId, classId);
    }

    // ── 24-hour reminder notification ─────────────────────────────────────

    private void showReminder(Context context,
                              String assignmentId,
                              String title,
                              String classId) {

        String notifTitle = "Deadline Reminder";
        String body = "\"" + title + "\" is due in 24 hours. Submit before the deadline!";

        int notifId = Math.abs(assignmentId.hashCode()) * 2 + 1;

        NotificationHelper.showNotification(context, notifId,
                NotificationHelper.CHANNEL_ID_REMINDERS,
                notifTitle, body, assignmentId, classId);
    }

    // ── Utility ───────────────────────────────────────────────────────────

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}
