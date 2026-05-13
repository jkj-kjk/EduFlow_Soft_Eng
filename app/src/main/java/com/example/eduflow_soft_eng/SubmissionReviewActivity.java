package com.example.eduflow_soft_eng;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.eduflow_soft_eng.adapter.SubmissionV2Adapter;
import com.example.eduflow_soft_eng.model.SubmissionV2;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class SubmissionReviewActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private SubmissionV2Adapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private MaterialToolbar toolbar;
    private Chip chipTotal, chipPending, chipLate;

    private FirebaseHelperV2 firebaseHelper;
    private String assignmentId;
    private String assignmentTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submission_review);

        assignmentId = getIntent().getStringExtra("ASSIGNMENT_ID");
        assignmentTitle = getIntent().getStringExtra("ASSIGNMENT_TITLE");

        firebaseHelper = new FirebaseHelperV2();

        initializeViews();
        setupRecyclerView();
        setupListeners();
        loadData();
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        recyclerView = findViewById(R.id.recyclerSubmissions);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        chipTotal = findViewById(R.id.chipTotal);
        chipPending = findViewById(R.id.chipPending);
        chipLate = findViewById(R.id.chipLate);

        setSupportActionBar(toolbar);
        toolbar.setTitle(assignmentTitle != null ? assignmentTitle : "Review");
        toolbar.setNavigationOnClickListener(v -> {
            DrawerLayout drawer = findViewById(R.id.drawerLayout);
            if (drawer != null) drawer.openDrawer(GravityCompat.START);
            else finish();
        });
        NavigationDrawerHelper.setup(this, getIntent().getStringExtra("USERNAME"), getIntent().getStringExtra("ROLE"));
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SubmissionV2Adapter(new SubmissionV2Adapter.OnSubmissionActionListener() {
            @Override public void onReviewClicked(SubmissionV2 submission, int position) {
                showReviewDialog(submission);
            }
            @Override public void onOpenFileClicked(SubmissionV2 submission, int position) {
                if (submission.fileUrl != null && !submission.fileUrl.isEmpty()) {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(submission.fileUrl)));
                }
            }
        });
        recyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        swipeRefresh.setOnRefreshListener(this::loadData);
    }

    private void showReviewDialog(SubmissionV2 submission) {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_review_submission, null);
        TextView tvStudentName = dialogView.findViewById(R.id.tvStudentName);
        TextView tvFileName = dialogView.findViewById(R.id.tvFileName);
        TextInputEditText etMarks = dialogView.findViewById(R.id.etMarks);
        TextInputEditText etFeedback = dialogView.findViewById(R.id.etFeedback);
        Spinner spinnerStatus = dialogView.findViewById(R.id.spinnerStatus);

        tvStudentName.setText(submission.studentName != null ? submission.studentName : submission.studentId);
        tvFileName.setText(submission.fileName != null ? submission.fileName : "No file");
        if (submission.marks >= 0) etMarks.setText(String.valueOf(submission.marks));
        if (submission.feedback != null) etFeedback.setText(submission.feedback);

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
            new String[]{"Reviewed", "Resubmission Requested"});
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(statusAdapter);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(dialogView)
            .create();

        dialogView.findViewById(R.id.btnOpenFile).setOnClickListener(v -> {
            if (submission.fileUrl != null && !submission.fileUrl.isEmpty()) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(submission.fileUrl)));
            }
        });

        dialogView.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String marksStr = etMarks.getText().toString().trim();
            String feedback = etFeedback.getText().toString().trim();
            String status = spinnerStatus.getSelectedItem().toString();

            int marks = -1;
            try { marks = Integer.parseInt(marksStr); } catch (Exception e) {}

            final String finalFeedback = feedback;
            final String finalStatus = status;
            final int finalMarks = marks;

            ProgressDialog pd = new ProgressDialog(this);
            pd.setMessage("Saving...");
            pd.show();

            firebaseHelper.updateSubmissionStatus(submission.submissionId, status, feedback, marks, new FirebaseHelperV2.SimpleCallback() {
                @Override public void onSuccess() {
                    runOnUiThread(() -> {
                        pd.dismiss();
                        Toast.makeText(SubmissionReviewActivity.this, "Saved!", Toast.LENGTH_SHORT).show();
                        sendFeedbackNotification(submission, finalStatus, finalFeedback, finalMarks);
                        dialog.dismiss();
                        loadData();
                    });
                }
                @Override public void onFailure(String error) {
                    runOnUiThread(() -> {
                        pd.dismiss();
                        Toast.makeText(SubmissionReviewActivity.this, error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        });

        dialog.show();
    }

    private void loadData() {
        showLoading(true);
        firebaseHelper.getSubmissionsForAssignment(assignmentId, new FirebaseHelperV2.SubmissionListCallback() {
            @Override public void onSuccess(List<SubmissionV2> list) {
                runOnUiThread(() -> {
                    adapter.setSubmissions(list);
                    showEmpty(list.isEmpty());
                    updateChips(list);
                    showLoading(false);
                    swipeRefresh.setRefreshing(false);
                });
            }
            @Override public void onFailure(String error) {
                runOnUiThread(() -> {
                    showLoading(false);
                    swipeRefresh.setRefreshing(false);
                    Toast.makeText(SubmissionReviewActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updateChips(List<SubmissionV2> list) {
        int total = list.size();
        int pending = 0;
        int late = 0;
        for (SubmissionV2 s : list) {
            if (!"Reviewed".equals(s.submissionStatus)) pending++;
            if (s.isLate) late++;
        }
        chipTotal.setText("Total: " + total);
        chipPending.setText("Pending: " + pending);
        chipLate.setText("Late: " + late);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showEmpty(boolean show) {
        tvEmpty.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void sendFeedbackNotification(SubmissionV2 submission, String status, String feedback, int marks) {
        com.example.eduflow_soft_eng.model.NotificationModel notification = 
            new com.example.eduflow_soft_eng.model.NotificationModel(
                null, submission.studentId, "Assignment Reviewed", 
                assignmentTitle + " has been reviewed. Marks: " + (marks >= 0 ? marks : "Not graded"),
                "feedback", assignmentId, submission.submissionId
            );
        firebaseHelper.createNotification(notification, null);
    }
}
