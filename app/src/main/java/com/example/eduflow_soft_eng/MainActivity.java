package com.example.eduflow_soft_eng;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Handle FCM notification routing
        if (getIntent() != null && getIntent().getExtras() != null && getIntent().getStringExtra("type") != null) {
            routeFromNotification();
            return;
        }

        // Normal flow - just route to Dashboard (this activity is not a real screen)
        SharedPreferences prefs = getSharedPreferences("EduFlowPrefs", MODE_PRIVATE);
        String username = prefs.getString("saved_username", "");
        String role = prefs.getString("saved_role", "student");
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.putExtra("USERNAME", username);
        intent.putExtra("ROLE", role);
        startActivity(intent);
        finish();
    }

    private void routeFromNotification() {
        String type = getIntent().getStringExtra("type");
        String assignmentId = getIntent().getStringExtra("assignmentId");
        String classId = getIntent().getStringExtra("classId");

        SharedPreferences prefs = getSharedPreferences("EduFlowPrefs", MODE_PRIVATE);
        String username = prefs.getString("saved_username", "");
        String role = prefs.getString("saved_role", "student");

        Intent intent;
        if ("assignment".equals(type) || "deadline_reminder".equals(type) || "feedback".equals(type) || "review".equals(type)) {
            intent = new Intent(this, AssignmentDetailActivity.class);
            intent.putExtra("ASSIGNMENT_ID", assignmentId);
            intent.putExtra("CLASS_ID", classId);
        } else if ("announcement".equals(type)) {
            intent = new Intent(this, ClassDetailActivity.class);
            intent.putExtra("CLASS_ID", classId);
        } else {
            intent = new Intent(this, DashboardActivity.class);
        }
        intent.putExtra("USERNAME", username);
        intent.putExtra("ROLE", role);
        startActivity(intent);
        finish();
    }
}