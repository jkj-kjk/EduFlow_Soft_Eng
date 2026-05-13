package com.example.eduflow_soft_eng;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.eduflow_soft_eng.adapter.AssignmentV2Adapter;
import com.example.eduflow_soft_eng.model.AssignmentV2;
import com.example.eduflow_soft_eng.model.SubmissionV2;
import com.google.android.material.floatingactionbutton.FloatingActionButton;


import java.util.List;

public class AssignmentsFragment extends Fragment {

    private static final String ARG_CLASS_ID = "classId";
    private static final String ARG_USERNAME = "username";
    private static final String ARG_ROLE = "role";

    private String classId;
    private String username;
    private String role;
    private FirebaseHelperV2 firebaseHelper;

    private RecyclerView recyclerView;
    private AssignmentV2Adapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private FloatingActionButton fabAdd;

    private AssignmentV2 pendingAssignment;
    private int pendingPosition;

    public static AssignmentsFragment newInstance(String classId, String username, String role) {
        AssignmentsFragment f = new AssignmentsFragment();
        Bundle b = new Bundle();
        b.putString(ARG_CLASS_ID, classId);
        b.putString(ARG_USERNAME, username);
        b.putString(ARG_ROLE, role);
        f.setArguments(b);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            classId = getArguments().getString(ARG_CLASS_ID);
            username = getArguments().getString(ARG_USERNAME);
            role = getArguments().getString(ARG_ROLE);
        }
        firebaseHelper = new FirebaseHelperV2();
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_assignments, container, false);
        recyclerView = v.findViewById(R.id.recyclerAssignments);
        swipeRefresh = v.findViewById(R.id.swipeRefresh);
        progressBar = v.findViewById(R.id.progressBar);
        tvEmpty = v.findViewById(R.id.tvEmpty);
        fabAdd = v.findViewById(R.id.fabAddAssignment);

        if ("faculty".equals(role)) {
            fabAdd.setVisibility(View.VISIBLE);
            fabAdd.setOnClickListener(view -> {
                Intent intent = new Intent(getContext(), CreateAssignmentActivity.class);
                intent.putExtra("CLASS_ID", classId);
                intent.putExtra("USERNAME", username);
                startActivity(intent);
            });
        }


        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AssignmentV2Adapter((assignment, position) -> {
            if ("faculty".equals(role)) {
                Intent intent = new Intent(getContext(), SubmissionReviewActivity.class);
                intent.putExtra("ASSIGNMENT_ID", assignment.assignmentId);
                intent.putExtra("ASSIGNMENT_TITLE", assignment.title);
                intent.putExtra("USERNAME", username);
                intent.putExtra("ROLE", role);
                startActivity(intent);
            } else {
                Intent intent = new Intent(getContext(), AssignmentDetailActivity.class);
                intent.putExtra("ASSIGNMENT_ID", assignment.assignmentId);
                intent.putExtra("CLASS_ID", classId);
                intent.putExtra("USERNAME", username);
                intent.putExtra("ROLE", role);
                startActivity(intent);
            }
        });
        recyclerView.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadData);
        loadData();
        return v;
    }

    private void showStudentActions(AssignmentV2 assignment) {
        firebaseHelper.getSubmissionForStudent(assignment.assignmentId, username, new FirebaseHelperV2.SubmissionCallback() {
            @Override public void onSuccess(SubmissionV2 submission) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        String[] options;
                        if ("Reviewed".equals(submission.submissionStatus)) {
                            options = new String[]{"View Submission", "View Marks & Feedback"};
                        } else {
                            options = new String[]{"View Submission", "Replace Submission"};
                        }
                        new AlertDialog.Builder(getContext())
                            .setTitle(assignment.title)
                            .setItems(options, (dialog, which) -> {
                                if (which == 0) {
                                    if (submission.fileUrl != null && !submission.fileUrl.isEmpty()) {
                                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(submission.fileUrl)));
                                    }
                                } else if (which == 1) {
                                    if ("Reviewed".equals(submission.submissionStatus)) {
                                        new AlertDialog.Builder(getContext())
                                            .setTitle("Marks: " + submission.marks)
                                            .setMessage("Feedback: " + (submission.feedback != null ? submission.feedback : "None"))
                                            .setPositiveButton("OK", null)
                                            .show();
                                    } else {
                                        long deadline = assignment.getFullDeadlineMillis();
                                        if (System.currentTimeMillis() > deadline && !assignment.allowLateSubmission) {
                                            Toast.makeText(getContext(), "Deadline passed. Late submission not allowed.", Toast.LENGTH_LONG).show();
                                        } else {
                                            pendingAssignment = assignment;
                                            pickFile();
                                        }
                                    }
                                }
                            })
                            .show();
                    });
                }
            }
            @Override public void onFailure(String error) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        long deadline = assignment.getFullDeadlineMillis();
                        if (System.currentTimeMillis() > deadline && !assignment.allowLateSubmission) {
                            Toast.makeText(getContext(), "Deadline passed. Late submission not allowed.", Toast.LENGTH_LONG).show();
                        } else {
                            pendingAssignment = assignment;
                            pickFile();
                        }
                    });
                }
            }
        });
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
            if (result.getResultCode() == getActivity().RESULT_OK && result.getData() != null) {
                Uri fileUri = result.getData().getData();
                if (pendingAssignment != null && fileUri != null) {
                    submitFile(fileUri);
                }
            }
        }
    );

    private void submitFile(Uri fileUri) {
        ProgressDialog pd = new ProgressDialog(getContext());
        pd.setMessage("Uploading...");
        pd.setProgressStyle(ProgressDialog.STYLE_SPINNER);
        pd.setCancelable(false);
        pd.show();

        String fileName = getFileName(fileUri);
        String mimeType = getContext().getContentResolver().getType(fileUri);
        String objectKey = "submissions/" + pendingAssignment.assignmentId + "_" + username + "_" + System.currentTimeMillis() + "_" + fileName;

        // Use R2 for non-image files, Cloudinary for images
        if (mimeType != null && mimeType.startsWith("image/")) {
            String publicId = "submissions/" + pendingAssignment.assignmentId + "_" + username + "_" + System.currentTimeMillis();
            CloudinaryHelper.uploadFile(getContext(), fileUri, publicId, fileName, new CloudinaryHelper.CloudinaryUploadListener() {
                @Override public void onStart(String requestId) {}
                @Override public void onProgress(long bytes, long totalBytes) {
                    if (getActivity() != null && totalBytes > 0) {
                        getActivity().runOnUiThread(() -> pd.setProgress((int)((bytes * 100) / totalBytes)));
                    }
                }
                @Override public void onSuccess(String fileUrl) {
                    if (getActivity() != null) {
                        pd.dismiss();
                        boolean isLate = System.currentTimeMillis() > pendingAssignment.getFullDeadlineMillis();
                        SubmissionV2 submission = new SubmissionV2(null, pendingAssignment.assignmentId, classId,
                            username, username, fileUrl, mimeType, fileName, isLate);
                        firebaseHelper.submitAssignment(submission, new FirebaseHelperV2.SimpleCallback() {
                            @Override public void onSuccess() {
                                if (getActivity() != null) {
                                    getActivity().runOnUiThread(() -> {
                                        Toast.makeText(getContext(), isLate ? "Late submission!" : "Submitted!", Toast.LENGTH_SHORT).show();
                                        loadData();
                                    });
                                }
                            }
                            @Override public void onFailure(String error) {
                                if (getActivity() != null) {
                                    getActivity().runOnUiThread(() -> Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show());
                                }
                            }
                        });
                    }
                }
                @Override public void onError(String error) {
                    if (getActivity() != null) {
                        pd.dismiss();
                        getActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Upload failed: " + error, Toast.LENGTH_SHORT).show());
                    }
                }
            });
        } else {
            GoogleAppsScriptHelper.uploadFile(getContext(), fileUri, fileName, new GoogleAppsScriptHelper.GASUploadListener() {
                @Override public void onStart(String taskId) {}
                @Override public void onProgress(long bytesTransferred, long totalBytes) {
                    if (getActivity() != null && totalBytes > 0) {
                        getActivity().runOnUiThread(() -> pd.setProgress((int)((bytesTransferred * 100) / totalBytes)));
                    }
                }
                @Override public void onSuccess(String fileUrl) {
                    if (getActivity() != null) {
                        pd.dismiss();
                        boolean isLate = System.currentTimeMillis() > pendingAssignment.getFullDeadlineMillis();
                        SubmissionV2 submission = new SubmissionV2(null, pendingAssignment.assignmentId, classId,
                            username, username, fileUrl, mimeType, fileName, isLate);
                        firebaseHelper.submitAssignment(submission, new FirebaseHelperV2.SimpleCallback() {
                            @Override public void onSuccess() {
                                if (getActivity() != null) {
                                    getActivity().runOnUiThread(() -> {
                                        Toast.makeText(getContext(), isLate ? "Late submission!" : "Submitted!", Toast.LENGTH_SHORT).show();
                                        loadData();
                                    });
                                }
                            }
                            @Override public void onFailure(String error) {
                                if (getActivity() != null) {
                                    getActivity().runOnUiThread(() -> Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show());
                                }
                            }
                        });
                    }
                }
                @Override public void onError(String error) {
                    if (getActivity() != null) {
                        pd.dismiss();
                        getActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Upload failed: " + error, Toast.LENGTH_SHORT).show());
                    }
                }
            });
        }
    }

    private String getFileName(Uri uri) {
        String result = "submission";
        if (uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = getContext().getContentResolver().query(uri, null, null, null, null)) {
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
        firebaseHelper.getAssignmentsForClass(classId, new FirebaseHelperV2.AssignmentListCallback() {
            @Override public void onSuccess(List<AssignmentV2> list) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        adapter.setAssignments(list);
                        showEmpty(list.isEmpty());
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                    });
                }
            }
            @Override public void onFailure(String error) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                        Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void showLoading(boolean show) {
        if (progressBar != null) progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showEmpty(boolean show) {
        if (tvEmpty != null) tvEmpty.setVisibility(show ? View.VISIBLE : View.GONE);
    }


    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }
}
