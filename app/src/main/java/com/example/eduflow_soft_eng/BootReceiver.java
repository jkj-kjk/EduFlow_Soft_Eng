package com.example.eduflow_soft_eng;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Fires on BOOT_COMPLETED and QUICKBOOT_POWERON.
 * AlarmManager alarms are wiped when the device reboots; this receiver
 * re-schedules every alarm that was saved in AssignmentAlarmStore.
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }

        Log.d(TAG, "Device booted – re-scheduling assignment alarms");

        // Re-create notification channels
        NotificationHelper.createChannels(context);

        // Restore all stored alarms
        JSONArray alarms = AssignmentAlarmStore.loadAll(context);
        long now = System.currentTimeMillis();

        for (int i = 0; i < alarms.length(); i++) {
            try {
                JSONObject obj          = alarms.getJSONObject(i);
                String assignmentId     = obj.getString("id");
                String title            = obj.getString("title");
                String description      = obj.optString("description", "");
                String classId          = obj.getString("classId");
                long deadlineMillis     = obj.getLong("deadlineMillis");

                if (deadlineMillis < now) {
                    // Deadline already passed – clean up
                    AssignmentAlarmStore.remove(context, assignmentId);
                    Log.d(TAG, "Skipped expired assignment: " + assignmentId);
                    continue;
                }

                AlarmScheduler.scheduleForAssignment(context,
                        assignmentId, title, description, classId, deadlineMillis);
                Log.d(TAG, "Re-scheduled: " + assignmentId);

            } catch (Exception e) {
                Log.e(TAG, "Failed to re-schedule alarm at index " + i, e);
            }
        }
    }
}
