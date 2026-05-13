package com.example.eduflow_soft_eng;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import androidx.core.app.NotificationCompat;

/**
 * Centralized helper for creating notification channels and posting notifications.
 * No FCM / OneSignal dependency – uses only Android's NotificationManager.
 */
public class NotificationHelper {

    public static final String CHANNEL_ID_ASSIGNMENTS  = "ch_assignments";
    public static final String CHANNEL_ID_REMINDERS    = "ch_reminders";

    // ───────────────────────────────────────────────────────────────────────
    // Channel creation  (call once from Application.onCreate)
    // ───────────────────────────────────────────────────────────────────────

    public static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        // New-assignment channel
        NotificationChannel assignments = new NotificationChannel(
                CHANNEL_ID_ASSIGNMENTS,
                "New Assignments",
                NotificationManager.IMPORTANCE_HIGH
        );
        assignments.setDescription("Alerts when a teacher posts a new assignment");
        assignments.enableVibration(true);
        nm.createNotificationChannel(assignments);

        // Deadline-reminder channel
        NotificationChannel reminders = new NotificationChannel(
                CHANNEL_ID_REMINDERS,
                "Deadline Reminders",
                NotificationManager.IMPORTANCE_HIGH
        );
        reminders.setDescription("Reminders 24 hours before assignment deadline");
        reminders.enableVibration(true);
        nm.createNotificationChannel(reminders);
    }

    // ───────────────────────────────────────────────────────────────────────
    // Show notification
    // ───────────────────────────────────────────────────────────────────────

    /**
     * Post a notification to the system tray.
     *
     * @param context        application context
     * @param notificationId unique id (use different ids for immediate vs reminder)
     * @param channelId      one of CHANNEL_ID_ASSIGNMENTS or CHANNEL_ID_REMINDERS
     * @param title          notification title
     * @param body           notification body text
     * @param assignmentId   passed to AssignmentDetailActivity on tap (may be null)
     * @param classId        passed to AssignmentDetailActivity on tap (may be null)
     */
    public static void showNotification(Context context,
                                        int notificationId,
                                        String channelId,
                                        String title,
                                        String body,
                                        String assignmentId,
                                        String classId) {

        // Tap opens AssignmentDetailActivity
        Intent tapIntent = new Intent(context, AssignmentDetailActivity.class);
        tapIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        tapIntent.putExtra("ASSIGNMENT_ID", assignmentId);
        tapIntent.putExtra("CLASS_ID",      classId);
        tapIntent.putExtra("USERNAME",      "");   // will be filled by the activity from prefs
        tapIntent.putExtra("ROLE",          "student");

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                tapIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        Uri soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        Notification notification = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setSound(soundUri)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build();

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.notify(notificationId, notification);
    }
}
