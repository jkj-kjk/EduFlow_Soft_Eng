package com.example.eduflow_soft_eng;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class StudentAssignmentActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AssignmentAdapter adapter;
    private ProgressBar progressBar;

    private FirebaseHelper firebaseHelper;
    private String username;
    private FirebaseHelper.Assignment pendingAssignment;
    private int pendingPosition;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_assignment);

        username = getIntent().getStringExtra("USERNAME");
        if (username == null) username = "";

        initializeViews();
        initializeFirebase();
        setupRecyclerView();
        loadData();
    }

    private void initializeViews() {
        recyclerView = findViewById(R.id.recyclerStudentAssignments);
        progressBar = findViewById(R.id.progressBarStudent);
    }

    private void initializeFirebase() {
        try {
            firebaseHelper = new FirebaseHelper();
        } catch (Exception e) {
            Toast.makeText(this, "Firebase init failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AssignmentAdapter(false, new AssignmentAdapter.OnAssignmentActionListener() {
            @Override
            public void onSubmitClicked(FirebaseHelper.Assignment assignment, int position) {
                pendingAssignment = assignment;
                pendingPosition = position;
                pickFile();
            }

            @Override
            public void onViewSubmissionsClicked(FirebaseHelper.Assignment assignment, int position) {
                // Not used for student
            }

            @Override
            public void onDownloadClicked(FirebaseHelper.Assignment assignment) {
                openUrl(assignment.fileUrl);
            }
        });
        recyclerView.setAdapter(adapter);
    }

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                Uri fileUri = result.getData().getData();
                if (pendingAssignment != null && fileUri != null) {
                    submitAssignment(fileUri);
                }
            }
        }
    );

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        String[] mimeTypes = {"application/pdf", "application/vnd.ms-powerpoint", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"};
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        filePickerLauncher.launch(intent);
    }

    private void submitAssignment(Uri fileUri) {
        showLoading(true);
        String fileName = getFileName(fileUri);
        String publicId = "submissions/" + pendingAssignment.id + "_" + username + "_" + System.currentTimeMillis();

        CloudinaryHelper.uploadFile(this, fileUri, publicId, fileName, new CloudinaryHelper.CloudinaryUploadListener() {
            @Override
            public void onStart(String requestId) {}

            @Override
            public void onProgress(long bytes, long totalBytes) {}

            @Override
            public void onSuccess(String fileUrl) {
                runOnUiThread(() -> {
                    FirebaseHelper.Submission submission = new FirebaseHelper.Submission(
                            pendingAssignment.id, username, fileUrl, fileName
                    );
                    firebaseHelper.submitAssignment(submission, new FirebaseHelper.AssignmentCallback() {
                        @Override
                        public void onSuccess() {
                            runOnUiThread(() -> {
                                showLoading(false);
                                Toast.makeText(StudentAssignmentActivity.this, "Submitted successfully!", Toast.LENGTH_SHORT).show();
                                loadData();
                            });
                        }

                        @Override
                        public void onFailure(String error) {
                            runOnUiThread(() -> {
                                showLoading(false);
                                Toast.makeText(StudentAssignmentActivity.this, error, Toast.LENGTH_SHORT).show();
                            });
                        }
                    });
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(StudentAssignmentActivity.this, "Upload failed: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private String getFileName(Uri uri) {
        String result = "submission";
        if (uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) result = cursor.getString(index);
                }
            }
        }
        return result;
    }

    private void loadData() {
        showLoading(true);
        firebaseHelper.getAllAssignments(new FirebaseHelper.AssignmentListCallback() {
            @Override
            public void onSuccess(List<FirebaseHelper.Assignment> assignments) {
                adapter.setAssignments(assignments);
                loadStudentSubmissions();
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(StudentAssignmentActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void loadStudentSubmissions() {
        firebaseHelper.getSubmissionsForStudent(username, new FirebaseHelper.SubmissionCallback() {
            @Override
            public void onSuccess(List<FirebaseHelper.Submission> submissions) {
                runOnUiThread(() -> {
                    adapter.setStudentSubmissions(submissions);
                    showLoading(false);
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(StudentAssignmentActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void openUrl(String url) {
        if (url != null && !url.isEmpty()) {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        }
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }
}
