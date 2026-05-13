package com.example.eduflow_soft_eng;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;

public class AnalyticsActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;
    private ProgressBar progressBar;
    private LinearLayout layoutFaculty, layoutStudent;
    private TextView tvTotalStudents, tvTotalAssignments, tvPendingSubmissions, tvAvgMarks, tvLateSubmissions;
    private TextView tvCompletion, tvStudentAvgMarks, tvStudentPending, tvStudentSubmitted, tvStudentLate;

    private FirebaseHelperV2 firebaseHelper;
    private String username;
    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        username = getIntent().getStringExtra("USERNAME");
        role = getIntent().getStringExtra("ROLE");

        firebaseHelper = new FirebaseHelperV2();

        initializeViews();
        loadAnalytics();
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        progressBar = findViewById(R.id.progressBar);
        layoutFaculty = findViewById(R.id.layoutFaculty);
        layoutStudent = findViewById(R.id.layoutStudent);
        tvTotalStudents = findViewById(R.id.tvTotalStudents);
        tvTotalAssignments = findViewById(R.id.tvTotalAssignments);
        tvPendingSubmissions = findViewById(R.id.tvPendingSubmissions);
        tvAvgMarks = findViewById(R.id.tvAvgMarks);
        tvLateSubmissions = findViewById(R.id.tvLateSubmissions);
        tvCompletion = findViewById(R.id.tvCompletion);
        tvStudentAvgMarks = findViewById(R.id.tvStudentAvgMarks);
        tvStudentPending = findViewById(R.id.tvStudentPending);
        tvStudentSubmitted = findViewById(R.id.tvStudentSubmitted);
        tvStudentLate = findViewById(R.id.tvStudentLate);

        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> {
            DrawerLayout drawer = findViewById(R.id.drawerLayout);
            if (drawer != null) drawer.openDrawer(GravityCompat.START);
            else finish();
        });
        NavigationDrawerHelper.setup(this, username, role);
    }

    private void loadAnalytics() {
        progressBar.setVisibility(View.VISIBLE);
        if ("faculty".equals(role) || "admin".equals(role)) {
            layoutFaculty.setVisibility(View.VISIBLE);
            layoutStudent.setVisibility(View.GONE);
            firebaseHelper.getFacultyAnalytics(username, new FirebaseHelperV2.FacultyAnalyticsCallback() {
                @Override public void onSuccess(int totalStudents, int totalAssignments, int pendingSubmissions, int avgMarks, int lateSubmissions, int totalReviewed) {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        tvTotalStudents.setText("Total Students: " + totalStudents);
                        tvTotalAssignments.setText("Total Assignments: " + totalAssignments);
                        tvPendingSubmissions.setText("Pending Submissions: " + pendingSubmissions);
                        tvAvgMarks.setText("Average Marks: " + avgMarks);
                        tvLateSubmissions.setText("Late Submissions: " + lateSubmissions);
                    });
                }
                @Override public void onFailure(String error) {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(AnalyticsActivity.this, error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } else {
            layoutFaculty.setVisibility(View.GONE);
            layoutStudent.setVisibility(View.VISIBLE);
            firebaseHelper.getStudentAnalytics(username, new FirebaseHelperV2.StudentAnalyticsCallback() {
                @Override public void onSuccess(int completionPercent, int avgMarks, int pending, int submitted, int late, int total) {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        tvCompletion.setText("Completion: " + completionPercent + "%");
                        tvStudentAvgMarks.setText("Average Marks: " + avgMarks);
                        tvStudentPending.setText("Pending: " + pending);
                        tvStudentSubmitted.setText("Submitted: " + submitted);
                        tvStudentLate.setText("Late: " + late);
                    });
                }
                @Override public void onFailure(String error) {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(AnalyticsActivity.this, error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        }
    }
}
