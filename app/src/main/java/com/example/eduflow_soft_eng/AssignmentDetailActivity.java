package com.example.eduflow_soft_eng;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;

import com.example.eduflow_soft_eng.model.AssignmentV2;
import com.example.eduflow_soft_eng.model.SubmissionV2;
import com.google.android.material.button.MaterialButton;

public class AssignmentDetailActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;
    private ProgressBar progressBar;
    private LinearLayout layoutContent;
    private TextView tvTitle, tvType, tvDescription, tvDueDate, tvCountdown, tvTotalMarks, tvLateInfo, tvAttachmentName;
    private MaterialButton btnDownload, btnSubmit;
    private com.google.android.material.card.MaterialCardView cardAttachment;
    private DrawerLayout drawerLayout;

    private FirebaseHelperV2 firebaseHelper;
    private String assignmentId;
    private String classId;
    private String username;
    private String role;
    private AssignmentV2 assignment;
    private SubmissionV2 existingSubmission;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assignment_detail);

        assignmentId = getIntent().getStringExtra("ASSIGNMENT_ID");
        classId = getIntent().getStringExtra("CLASS_ID");
        username = getIntent().getStringExtra("USERNAME");
        role = getIntent().getStringExtra("ROLE");

        firebaseHelper = new FirebaseHelperV2();

        initializeViews();
        setupListeners();
        loadAssignment();
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        progressBar = findViewById(R.id.progressBar);
        layoutContent = findViewById(R.id.layoutContent);
        tvTitle = findViewById(R.id.tvTitle);
        tvType = findViewById(R.id.tvType);
        tvDescription = findViewById(R.id.tvDescription);
        tvDueDate = findViewById(R.id.tvDueDate);
        tvCountdown = findViewById(R.id.tvCountdown);
        tvTotalMarks = findViewById(R.id.tvTotalMarks);
        tvLateInfo = findViewById(R.id.tvLateInfo);
        tvAttachmentName = findViewById(R.id.tvAttachmentName);
        btnDownload = findViewById(R.id.btnDownload);
        btnSubmit = findViewById(R.id.btnSubmit);
        cardAttachment = findViewById(R.id.cardAttachment);
        drawerLayout = findViewById(R.id.drawerLayout);

        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> {
            if (drawerLayout != null) drawerLayout.openDrawer(GravityCompat.START);
            else finish();
        });
        NavigationDrawerHelper.setup(this, username, role);

        if ("faculty".equals(role)) {
            btnSubmit.setVisibility(View.GONE);
        }
    }

    private void setupListeners() {
        btnDownload.setOnClickListener(v -> downloadAttachment());
        btnSubmit.setOnClickListener(v -> submitAssignment());
    }

    private void loadAssignment() {
        progressBar.setVisibility(View.VISIBLE);
        firebaseHelper.getAssignmentById(assignmentId, new FirebaseHelperV2.AssignmentCallback() {
            @Override public void onSuccess(AssignmentV2 a) {
                assignment = a;
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    layoutContent.setVisibility(View.VISIBLE);
                    displayAssignment(a);
                    loadSubmission();
                });
            }
            @Override public void onFailure(String error) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(AssignmentDetailActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void displayAssignment(AssignmentV2 a) {
        tvTitle.setText(a.title);
        tvType.setText(a.assignmentType);
        tvDescription.setText(a.description);
        tvTotalMarks.setText("Total: " + a.totalMarks);
        tvLateInfo.setText("Late submission: " + (a.allowLateSubmission ? "Allowed" : "Not allowed"));

        String dateStr = new java.text.SimpleDateFormat("dd/MM/yyyy hh:mm a", java.util.Locale.getDefault())
            .format(new java.util.Date(a.getFullDeadlineMillis()));
        tvDueDate.setText("Due: " + dateStr);

        long remaining = a.getFullDeadlineMillis() - System.currentTimeMillis();
        if (remaining > 0) {
            long days = remaining / (24 * 60 * 60 * 1000);
            long hours = (remaining % (24 * 60 * 60 * 1000)) / (60 * 60 * 1000);
            tvCountdown.setText("Time remaining: " + days + " days, " + hours + " hours");
            tvCountdown.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        } else {
            tvCountdown.setText("Deadline passed");
            tvCountdown.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        }

        if (a.attachmentUrl != null && !a.attachmentUrl.isEmpty()) {
            cardAttachment.setVisibility(View.VISIBLE);
            tvAttachmentName.setText(a.attachmentName != null ? a.attachmentName : "Attachment");
        } else {
            cardAttachment.setVisibility(View.GONE);
        }
    }

    private void loadSubmission() {
        if ("student".equals(role)) {
            firebaseHelper.getSubmissionForStudent(assignmentId, username, new FirebaseHelperV2.SubmissionCallback() {
                @Override public void onSuccess(SubmissionV2 submission) {
                    existingSubmission = submission;
                    runOnUiThread(() -> updateSubmitButton());
                }
                @Override public void onFailure(String error) {
                    existingSubmission = null;
                    runOnUiThread(() -> updateSubmitButton());
                }
            });
        }
    }

    private void updateSubmitButton() {
        if (existingSubmission != null) {
            btnSubmit.setText("Replace Submission");
            if ("Reviewed".equals(existingSubmission.submissionStatus)) {
                btnSubmit.setEnabled(false);
                btnSubmit.setText("Already Reviewed");
            }
        }
    }

    private void downloadAttachment() {
        if (assignment == null || assignment.attachmentUrl == null) return;
        Toast.makeText(this, "Downloading...", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(assignment.attachmentUrl));
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    private void submitAssignment() {
        long deadline = assignment.getFullDeadlineMillis();
        if (System.currentTimeMillis() > deadline && !assignment.allowLateSubmission) {
            Toast.makeText(this, "Deadline passed. Late submission not allowed.", Toast.LENGTH_LONG).show();
            return;
        }

        pickFile();
    }

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        String[] mimeTypes = {"application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/zip", "image/*", "text/plain"};
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        filePickerLauncher.launch(intent);
    }

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                Uri fileUri = result.getData().getData();
                if (fileUri != null) uploadFile(fileUri);
            }
        }
    );

    private void uploadFile(Uri fileUri) {
        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Uploading...");
        pd.setProgressStyle(ProgressDialog.STYLE_SPINNER);
        pd.setCancelable(false);
        pd.show();

        String fileName = getFileName(fileUri);
        String mimeType = getContentResolver().getType(fileUri);
        String objectKey = "submissions/" + assignmentId + "_" + username + "_" + System.currentTimeMillis() + "_" + fileName;

        // Use R2 for non-image files, Cloudinary for images
        if (mimeType != null && mimeType.startsWith("image/")) {
            String publicId = "submissions/" + assignmentId + "_" + username + "_" + System.currentTimeMillis();
            CloudinaryHelper.uploadFile(this, fileUri, publicId, fileName, new CloudinaryHelper.CloudinaryUploadListener() {
                @Override public void onStart(String requestId) {}
                @Override public void onProgress(long bytes, long totalBytes) {
                    if (totalBytes > 0) {
                        runOnUiThread(() -> pd.setProgress((int)((bytes * 100) / totalBytes)));
                    }
                }
                @Override public void onSuccess(String fileUrl) {
                    runOnUiThread(() -> {
                        pd.dismiss();
                        boolean isLate = System.currentTimeMillis() > assignment.getFullDeadlineMillis();
                        SubmissionV2 submission = new SubmissionV2(null, assignmentId, classId,
                            username, username, fileUrl, mimeType, fileName, isLate);
                        firebaseHelper.submitAssignment(submission, new FirebaseHelperV2.SimpleCallback() {
                            @Override public void onSuccess() {
                                Toast.makeText(AssignmentDetailActivity.this, isLate ? "Late submission successful!" : "Submitted successfully!", Toast.LENGTH_SHORT).show();
                                finish();
                            }
                            @Override public void onFailure(String error) {
                                Toast.makeText(AssignmentDetailActivity.this, error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                }
                @Override public void onError(String error) {
                    runOnUiThread(() -> {
                        pd.dismiss();
                        Toast.makeText(AssignmentDetailActivity.this, "Upload failed: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            });
        } else {
            GoogleAppsScriptHelper.uploadFile(this, fileUri, fileName, new GoogleAppsScriptHelper.GASUploadListener() {
                @Override public void onStart(String taskId) {}
                @Override public void onProgress(long bytesTransferred, long totalBytes) {
                    if (totalBytes > 0) {
                        runOnUiThread(() -> pd.setProgress((int)((bytesTransferred * 100) / totalBytes)));
                    }
                }
                @Override public void onSuccess(String fileUrl) {
                    runOnUiThread(() -> {
                        pd.dismiss();
                        boolean isLate = System.currentTimeMillis() > assignment.getFullDeadlineMillis();
                        SubmissionV2 submission = new SubmissionV2(null, assignmentId, classId,
                            username, username, fileUrl, mimeType, fileName, isLate);
                        firebaseHelper.submitAssignment(submission, new FirebaseHelperV2.SimpleCallback() {
                            @Override public void onSuccess() {
                                Toast.makeText(AssignmentDetailActivity.this, isLate ? "Late submission successful!" : "Submitted successfully!", Toast.LENGTH_SHORT).show();
                                finish();
                            }
                            @Override public void onFailure(String error) {
                                Toast.makeText(AssignmentDetailActivity.this, error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                }
                @Override public void onError(String error) {
                    runOnUiThread(() -> {
                        pd.dismiss();
                        Toast.makeText(AssignmentDetailActivity.this, "Upload failed: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            });
        }
    }

    private String getFileName(Uri uri) {
        String result = "file";
        if (uri != null && uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) result = cursor.getString(index);
                }
            }
        }
        return result;
    }
}
