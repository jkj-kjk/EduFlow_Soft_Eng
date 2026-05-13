package com.example.eduflow_soft_eng;

import android.app.DatePickerDialog;
import android.app.ProgressDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.eduflow_soft_eng.model.AssignmentV2;
import com.example.eduflow_soft_eng.model.ClassRoom;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Calendar;
import java.util.List;

public class CreateAssignmentActivity extends AppCompatActivity {

    private TextInputEditText etTitle, etDescription, etDueDate, etDueTime, etTotalMarks;
    private Spinner spinnerType;
    private MaterialCheckBox cbAllowLate;
    private MaterialButton btnPickFile, btnCreate;
    private TextView tvFileName;
    private MaterialToolbar toolbar;

    private FirebaseHelperV2 firebaseHelper;
    private String classId;
    private String username;
    private Uri selectedFileUri;
    private String selectedFileName;

    private long selectedDateMillis = 0;
    private long selectedTimeMillis = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_assignment);

        classId = getIntent().getStringExtra("CLASS_ID");
        username = getIntent().getStringExtra("USERNAME");

        firebaseHelper = new FirebaseHelperV2();

        initializeViews();
        setupListeners();
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etDueDate = findViewById(R.id.etDueDate);
        etDueTime = findViewById(R.id.etDueTime);
        etTotalMarks = findViewById(R.id.etTotalMarks);
        spinnerType = findViewById(R.id.spinnerAssignmentType);
        cbAllowLate = findViewById(R.id.cbAllowLate);
        btnPickFile = findViewById(R.id.btnPickFile);
        btnCreate = findViewById(R.id.btnCreateAssignment);
        tvFileName = findViewById(R.id.tvFileName);

        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
            new String[]{"Homework", "Lab", "Quiz", "Mini Project", "Viva"});
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(typeAdapter);
    }

    private void setupListeners() {
        etDueDate.setOnClickListener(v -> showDatePicker());
        etDueTime.setOnClickListener(v -> showTimePicker());
        btnPickFile.setOnClickListener(v -> pickFile());
        btnCreate.setOnClickListener(v -> createAssignment());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, day, 0, 0, 0);
            selectedDateMillis = selected.getTimeInMillis();
            etDueDate.setText(day + "/" + (month + 1) + "/" + year);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void showTimePicker() {
        Calendar cal = Calendar.getInstance();
        TimePickerDialog dialog = new TimePickerDialog(this, (view, hour, minute) -> {
            selectedTimeMillis = (hour * 3600L + minute * 60L) * 1000L;
            String ampm = hour >= 12 ? "PM" : "AM";
            int displayHour = hour % 12;
            if (displayHour == 0) displayHour = 12;
            etDueTime.setText(String.format("%02d:%02d %s", displayHour, minute, ampm));
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false);
        dialog.show();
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
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                selectedFileUri = result.getData().getData();
                selectedFileName = getFileName(selectedFileUri);
                tvFileName.setText(selectedFileName);
            }
        }
    );

    private String getFileName(Uri uri) {
        String result = "file";
        if (uri != null && uri.getScheme() != null && uri.getScheme().equals("content")) {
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
        String marksStr = etTotalMarks.getText().toString().trim();

        if (title.isEmpty()) { etTitle.setError("Required"); etTitle.requestFocus(); return; }
        if (selectedDateMillis == 0) { Toast.makeText(this, "Select due date", Toast.LENGTH_SHORT).show(); return; }
        if (selectedTimeMillis == 0) { Toast.makeText(this, "Select due time", Toast.LENGTH_SHORT).show(); return; }

        int totalMarks = 100;
        try { totalMarks = Integer.parseInt(marksStr); } catch (Exception e) {}

        String type = spinnerType.getSelectedItem().toString();

        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Creating assignment...");
        pd.setProgressStyle(ProgressDialog.STYLE_SPINNER);
        pd.setCancelable(false);
        pd.show();

        if (selectedFileUri != null) {
            final Uri fileUri = selectedFileUri;
            final String fName = selectedFileName;
            final String mimeType = getContentResolver().getType(fileUri);
            String objectKey = "assignments/" + classId + "_" + System.currentTimeMillis() + "_" + fName;
            final String t = title;
            final String d = description;
            final int marks = totalMarks;
            final String tp = type;
            
            // Use R2 for non-image files, Cloudinary for images
            if (mimeType != null && mimeType.startsWith("image/")) {
                String publicId = "assignments/" + classId + "_" + System.currentTimeMillis();
                CloudinaryHelper.uploadFile(this, fileUri, publicId, fName, new CloudinaryHelper.CloudinaryUploadListener() {
                    @Override public void onStart(String requestId) {}
                    @Override public void onProgress(long bytes, long totalBytes) {}
                    @Override public void onSuccess(String fileUrl) {
                        pd.dismiss();
                        AssignmentV2 assignment = new AssignmentV2(null, classId, t, d, username, username, selectedDateMillis, selectedTimeMillis, cbAllowLate.isChecked(), marks, tp);
                        assignment.attachmentUrl = fileUrl;
                        assignment.attachmentName = fName;
                        assignment.attachmentType = mimeType;
                        firebaseHelper.createAssignment(assignment, new FirebaseHelperV2.SimpleCallback() {
                            @Override public void onSuccess() {
                                pd.dismiss();
                                Toast.makeText(CreateAssignmentActivity.this, "Assignment created", Toast.LENGTH_SHORT).show();
                                finish();
                            }
                            @Override public void onFailure(String error) {
                                pd.dismiss();
                                Toast.makeText(CreateAssignmentActivity.this, error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                    @Override public void onError(String error) {
                        pd.dismiss();
                        Toast.makeText(CreateAssignmentActivity.this, "Upload failed: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                GoogleAppsScriptHelper.uploadFile(this, fileUri, fName, new GoogleAppsScriptHelper.GASUploadListener() {
                    @Override public void onStart(String taskId) {}
                    @Override public void onProgress(long bytesTransferred, long totalBytes) {}
                    @Override public void onSuccess(String fileUrl) {
                        pd.dismiss();
                        AssignmentV2 assignment = new AssignmentV2(null, classId, t, d, username, username, selectedDateMillis, selectedTimeMillis, cbAllowLate.isChecked(), marks, tp);
                        assignment.attachmentUrl = fileUrl;
                        assignment.attachmentName = fName;
                        assignment.attachmentType = mimeType;
                        firebaseHelper.createAssignment(assignment, new FirebaseHelperV2.SimpleCallback() {
                            @Override public void onSuccess() {
                                pd.dismiss();
                                Toast.makeText(CreateAssignmentActivity.this, "Assignment created", Toast.LENGTH_SHORT).show();
                                finish();
                            }
                            @Override public void onFailure(String error) {
                                pd.dismiss();
                                Toast.makeText(CreateAssignmentActivity.this, error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                    @Override public void onError(String error) {
                        pd.dismiss();
                        Toast.makeText(CreateAssignmentActivity.this, "Upload failed: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        } else {
            pd.dismiss();
            saveAssignment(title, description, "", "", "", totalMarks, type);
        }
    }

    private void saveAssignment(String title, String description, String fileUrl, String fileType, String fileName, int totalMarks, String type) {
        AssignmentV2 a = new AssignmentV2(null, classId, title, description, username, username,
            selectedDateMillis, selectedTimeMillis, cbAllowLate.isChecked(), totalMarks, type);
        a.attachmentUrl = fileUrl;
        a.attachmentType = fileType;
        a.attachmentName = fileName;

        firebaseHelper.createAssignment(a, new FirebaseHelperV2.SimpleCallback() {
            @Override public void onSuccess() {
                runOnUiThread(() -> {
                    Toast.makeText(CreateAssignmentActivity.this, "Assignment created!", Toast.LENGTH_SHORT).show();
                    sendAssignmentNotification(a);
                    finish();
                });
            }
            @Override public void onFailure(String error) {
                runOnUiThread(() -> Toast.makeText(CreateAssignmentActivity.this, error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void sendAssignmentNotification(AssignmentV2 assignment) {
        createInAppNotification(assignment);
    }

    private void createInAppNotification(AssignmentV2 assignment) {
        firebaseHelper.getClassById(classId, new FirebaseHelperV2.ClassCallback() {
            @Override public void onSuccess(ClassRoom cls) {
                if (cls.studentIds != null) {
                    for (String studentId : cls.studentIds) {
                        com.example.eduflow_soft_eng.model.NotificationModel notification = 
                            new com.example.eduflow_soft_eng.model.NotificationModel(
                                null, studentId, "New Assignment", 
                                "New assignment: " + assignment.title,
                                "assignment", classId, assignment.assignmentId
                            );
                        firebaseHelper.createNotification(notification, null);
                    }
                }
            }
            @Override public void onFailure(String error) {}
        });
    }
}
