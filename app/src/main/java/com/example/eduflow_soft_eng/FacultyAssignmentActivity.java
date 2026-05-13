package com.example.eduflow_soft_eng;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FacultyAssignmentActivity extends AppCompatActivity {

    private TextInputEditText etTitle, etDescription, etDeadline;
    private TextView tvAttachmentLabel;
    private Button btnPickFile, btnCreate;
    private ProgressBar progressBar;
    private RecyclerView recyclerView;
    private AssignmentAdapter adapter;

    private FirebaseHelper firebaseHelper;
    private String username;
    private Uri selectedFileUri;
    private String selectedFileName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faculty_assignment);

        username = getIntent().getStringExtra("USERNAME");
        if (username == null) username = "";

        initializeViews();
        initializeFirebase();
        setupRecyclerView();
        setupClickListeners();
        loadAssignments();
    }

    private void initializeViews() {
        etTitle = findViewById(R.id.etAssignmentTitle);
        etDescription = findViewById(R.id.etAssignmentDescription);
        etDeadline = findViewById(R.id.etDeadline);
        tvAttachmentLabel = findViewById(R.id.tvAttachmentLabel);
        btnPickFile = findViewById(R.id.btnPickFile);
        btnCreate = findViewById(R.id.btnCreateAssignment);
        progressBar = findViewById(R.id.progressBarFaculty);
        recyclerView = findViewById(R.id.recyclerFacultyAssignments);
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
        adapter = new AssignmentAdapter(true, new AssignmentAdapter.OnAssignmentActionListener() {
            @Override
            public void onSubmitClicked(FirebaseHelper.Assignment assignment, int position) {
                // Not used for faculty
            }

            @Override
            public void onViewSubmissionsClicked(FirebaseHelper.Assignment assignment, int position) {
                showSubmissionsDialog(assignment);
            }

            @Override
            public void onDownloadClicked(FirebaseHelper.Assignment assignment) {
                openUrl(assignment.fileUrl);
            }
        });
        recyclerView.setAdapter(adapter);
    }

    private void setupClickListeners() {
        etDeadline.setOnClickListener(v -> showDatePicker());
        btnPickFile.setOnClickListener(v -> pickFile());
        btnCreate.setOnClickListener(v -> createAssignment());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, dayOfMonth);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            etDeadline.setText(sdf.format(selected.getTime()));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                selectedFileUri = result.getData().getData();
                selectedFileName = getFileName(selectedFileUri);
                tvAttachmentLabel.setText("Attachment: " + selectedFileName);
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

    private String getFileName(Uri uri) {
        String result = "file";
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

    private void createAssignment() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String deadlineStr = etDeadline.getText().toString().trim();

        if (title.isEmpty()) {
            etTitle.setError("Title required");
            etTitle.requestFocus();
            return;
        }
        if (deadlineStr.isEmpty()) {
            etDeadline.setError("Deadline required");
            etDeadline.requestFocus();
            return;
        }

        long deadlineMs;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = sdf.parse(deadlineStr);
            deadlineMs = date != null ? date.getTime() : 0;
        } catch (ParseException e) {
            etDeadline.setError("Invalid date format");
            etDeadline.requestFocus();
            return;
        }

        showLoading(true);

        if (selectedFileUri != null) {
            String publicId = "assignments/" + System.currentTimeMillis() + "_" + selectedFileName;
            CloudinaryHelper.uploadFile(this, selectedFileUri, publicId, selectedFileName, new CloudinaryHelper.CloudinaryUploadListener() {
                @Override
                public void onStart(String requestId) {}

                @Override
                public void onProgress(long bytes, long totalBytes) {}

                @Override
                public void onSuccess(String fileUrl) {
                    runOnUiThread(() -> {
                        saveAssignmentToFirebase(title, description, deadlineMs, fileUrl, selectedFileName);
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(FacultyAssignmentActivity.this, "Upload failed: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            });
        } else {
            saveAssignmentToFirebase(title, description, deadlineMs, "", "");
        }
    }

    private void saveAssignmentToFirebase(String title, String description, long deadline, String fileUrl, String fileName) {
        FirebaseHelper.Assignment assignment = new FirebaseHelper.Assignment(
                null, title, description, username, deadline, fileUrl, fileName
        );

        firebaseHelper.createAssignment(assignment, new FirebaseHelper.AssignmentCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(FacultyAssignmentActivity.this, "Assignment created!", Toast.LENGTH_SHORT).show();
                    etTitle.setText("");
                    etDescription.setText("");
                    etDeadline.setText("");
                    selectedFileUri = null;
                    selectedFileName = "";
                    tvAttachmentLabel.setText("Attachment: None");
                    loadAssignments();
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(FacultyAssignmentActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void loadAssignments() {
        if (firebaseHelper == null) return;
        firebaseHelper.getAllAssignments(new FirebaseHelper.AssignmentListCallback() {
            @Override
            public void onSuccess(List<FirebaseHelper.Assignment> assignments) {
                runOnUiThread(() -> {
                    java.util.List<FirebaseHelper.Assignment> facultyAssignments = new java.util.ArrayList<>();
                    for (FirebaseHelper.Assignment a : assignments) {
                        if (username.equals(a.createdBy)) {
                            facultyAssignments.add(a);
                        }
                    }
                    adapter.setAssignments(facultyAssignments);
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> Toast.makeText(FacultyAssignmentActivity.this, error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void showSubmissionsDialog(FirebaseHelper.Assignment assignment) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Submissions for " + assignment.title);

        RecyclerView rv = new RecyclerView(this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        final SubmissionAdapter[] subAdapterRef = new SubmissionAdapter[1];
        subAdapterRef[0] = new SubmissionAdapter((submission, marks) -> {
            firebaseHelper.gradeSubmission(submission.assignmentId, submission.studentUsername, marks, new FirebaseHelper.AssignmentCallback() {
                @Override
                public void onSuccess() {
                    runOnUiThread(() -> {
                        Toast.makeText(FacultyAssignmentActivity.this, "Graded!", Toast.LENGTH_SHORT).show();
                        loadSubmissionsForDialog(assignment, subAdapterRef[0]);
                    });
                }

                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> Toast.makeText(FacultyAssignmentActivity.this, error, Toast.LENGTH_SHORT).show());
                }
            });
        });
        rv.setAdapter(subAdapterRef[0]);
        rv.setPadding(16, 16, 16, 16);
        builder.setView(rv);
        builder.setPositiveButton("Close", (dialog, which) -> dialog.dismiss());
        builder.show();

        loadSubmissionsForDialog(assignment, subAdapterRef[0]);
    }

    private void loadSubmissionsForDialog(FirebaseHelper.Assignment assignment, SubmissionAdapter subAdapter) {
        firebaseHelper.getSubmissionsForAssignment(assignment.id, new FirebaseHelper.SubmissionCallback() {
            @Override
            public void onSuccess(List<FirebaseHelper.Submission> submissions) {
                runOnUiThread(() -> subAdapter.setSubmissions(submissions));
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> Toast.makeText(FacultyAssignmentActivity.this, error, Toast.LENGTH_SHORT).show());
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
        btnCreate.setEnabled(!show);
    }
}
