package com.example.eduflow_soft_eng;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/**
 * Persists the set of assignment IDs whose alarms have been scheduled,
 * so BootReceiver can re-schedule them after a device restart.
 *
 * Format stored in SharedPreferences key "scheduled_alarms" (JSON array):
 * [
 *   { "id":"abc", "title":"HW 1", "classId":"cls1",
 *     "deadlineMillis":1700000000000 }
 * ]
 */
public class AssignmentAlarmStore {

    private static final String PREFS_NAME   = "alarm_store";
    private static final String KEY_ALARMS   = "scheduled_alarms";
    private static final String TAG          = "AlarmStore";

    // ───────────────────────────────────────────────────────────────────────
    // Save a new assignment entry
    // ───────────────────────────────────────────────────────────────────────

    public static void save(Context context,
                            String assignmentId,
                            String title,
                            String description,
                            String classId,
                            long deadlineMillis) {
        try {
            SharedPreferences prefs = getPrefs(context);
            JSONArray array = loadArray(prefs);

            // Remove old entry for same id (if any)
            array = removeById(array, assignmentId);

            JSONObject obj = new JSONObject();
            obj.put("id",             assignmentId);
            obj.put("title",          title);
            obj.put("description",    description);
            obj.put("classId",        classId);
            obj.put("deadlineMillis", deadlineMillis);
            array.put(obj);

            prefs.edit().putString(KEY_ALARMS, array.toString()).apply();
            Log.d(TAG, "Saved alarm entry for: " + assignmentId);
        } catch (Exception e) {
            Log.e(TAG, "save() failed", e);
        }
    }

    // ───────────────────────────────────────────────────────────────────────
    // Remove an entry (e.g. after deadline passed)
    // ───────────────────────────────────────────────────────────────────────

    public static void remove(Context context, String assignmentId) {
        try {
            SharedPreferences prefs = getPrefs(context);
            JSONArray array = removeById(loadArray(prefs), assignmentId);
            prefs.edit().putString(KEY_ALARMS, array.toString()).apply();
        } catch (Exception e) {
            Log.e(TAG, "remove() failed", e);
        }
    }

    // ───────────────────────────────────────────────────────────────────────
    // Load all stored entries
    // ───────────────────────────────────────────────────────────────────────

    public static JSONArray loadAll(Context context) {
        return loadArray(getPrefs(context));
    }

    // ───────────────────────────────────────────────────────────────────────
    // Private helpers
    // ───────────────────────────────────────────────────────────────────────

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static JSONArray loadArray(SharedPreferences prefs) {
        try {
            String json = prefs.getString(KEY_ALARMS, "[]");
            return new JSONArray(json);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static JSONArray removeById(JSONArray array, String id) throws Exception {
        JSONArray result = new JSONArray();
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            if (!id.equals(obj.optString("id"))) {
                result.put(obj);
            }
        }
        return result;
    }
}
