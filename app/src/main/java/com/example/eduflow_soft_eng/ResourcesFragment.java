package com.example.eduflow_soft_eng;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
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

import com.example.eduflow_soft_eng.adapter.ResourceAdapter;
import com.example.eduflow_soft_eng.model.Resource;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class ResourcesFragment extends Fragment {

    private static final String ARG_CLASS_ID = "classId";
    private static final String ARG_USERNAME = "username";
    private static final String ARG_ROLE = "role";

    private String classId;
    private String username;
    private String role;
    private FirebaseHelperV2 firebaseHelper;

    private RecyclerView recyclerView;
    private ResourceAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private FloatingActionButton fabAdd;

    public static ResourcesFragment newInstance(String classId, String username, String role) {
        ResourcesFragment f = new ResourcesFragment();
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
        View v = inflater.inflate(R.layout.fragment_resources, container, false);
        recyclerView = v.findViewById(R.id.recyclerResources);
        swipeRefresh = v.findViewById(R.id.swipeRefresh);
        progressBar = v.findViewById(R.id.progressBar);
        tvEmpty = v.findViewById(R.id.tvEmpty);
        fabAdd = v.findViewById(R.id.fabAddResource);

        if ("faculty".equals(role)) {
            fabAdd.setVisibility(View.VISIBLE);
            fabAdd.setOnClickListener(view -> showUploadDialog());
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ResourceAdapter(new ResourceAdapter.OnResourceClickListener() {
            @Override public void onResourceClick(Resource resource, int position) {
                if (resource.fileUrl != null && !resource.fileUrl.isEmpty()) {
                    downloadResource(resource);
                }
            }
            @Override public void onResourceLongClick(Resource resource, int position) {
                if ("faculty".equals(role)) {
                    new AlertDialog.Builder(getContext())
                        .setTitle("Delete Resource?")
                        .setMessage(resource.title)
                        .setPositiveButton("Delete", (d, w) -> {
                            firebaseHelper.deleteResource(resource.resourceId, new FirebaseHelperV2.SimpleCallback() {
                                @Override public void onSuccess() {
                                    if (getActivity() != null) {
                                        getActivity().runOnUiThread(() -> {
                                            Toast.makeText(getContext(), "Deleted", Toast.LENGTH_SHORT).show();
                                            loadData();
                                        });
                                    }
                                }
                                @Override public void onFailure(String error) {}
                            });
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                }
            }
        });
        recyclerView.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadData);
        loadData();
        return v;
    }

    private void showUploadDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_announcement, null);
        TextInputEditText etTitle = dialogView.findViewById(R.id.etTitle);
        TextInputEditText etMessage = dialogView.findViewById(R.id.etMessage);
        dialogView.findViewById(R.id.cbPin).setVisibility(View.GONE);
        com.google.android.material.button.MaterialButton btnPost = dialogView.findViewById(R.id.btnPost);
        btnPost.setText("Pick File & Upload");

        AlertDialog dialog = new AlertDialog.Builder(getContext())
            .setTitle("Upload Resource")
            .setView(dialogView)
            .create();

        btnPost.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String desc = etMessage.getText().toString().trim();
            if (title.isEmpty()) { etTitle.setError("Required"); return; }

            dialog.dismiss();
            pendingResourceTitle = title;
            pendingResourceDesc = desc;
            pickFile();
        });

        dialog.show();
    }

    private String pendingResourceTitle;
    private String pendingResourceDesc;

    private void downloadResource(Resource resource) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(resource.fileUrl));
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Failed to open file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        String[] mimeTypes = {"application/pdf", "application/vnd.ms-powerpoint", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/zip", "image/*"};
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        filePickerLauncher.launch(intent);
    }

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == getActivity().RESULT_OK && result.getData() != null) {
                Uri fileUri = result.getData().getData();
                if (fileUri != null) uploadResource(fileUri);
            }
        }
    );

    private void uploadResource(Uri fileUri) {
        ProgressDialog pd = new ProgressDialog(getContext());
        pd.setMessage("Uploading resource...");
        pd.setProgressStyle(ProgressDialog.STYLE_SPINNER);
        pd.setCancelable(false);
        pd.show();

        String fileName = getFileName(fileUri);
        String mimeType = getContext().getContentResolver().getType(fileUri);
        String objectKey = "resources/" + classId + "_" + System.currentTimeMillis() + "_" + fileName;

        // Use R2 for non-image files, Cloudinary for images
        if (mimeType != null && mimeType.startsWith("image/")) {
            String publicId = "resources/" + classId + "_" + System.currentTimeMillis();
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
                        String resourceType = guessResourceType(fileName);
                        Resource resource = new Resource(null, classId, pendingResourceTitle, pendingResourceDesc, fileUrl, mimeType, fileName, username, username, resourceType);
                        firebaseHelper.createResource(resource, new FirebaseHelperV2.SimpleCallback() {
                            @Override public void onSuccess() {
                                if (getActivity() != null) {
                                    getActivity().runOnUiThread(() -> {
                                        Toast.makeText(getContext(), "Resource uploaded", Toast.LENGTH_SHORT).show();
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
                        String resourceType = guessResourceType(fileName);
                        Resource resource = new Resource(null, classId, pendingResourceTitle, pendingResourceDesc, fileUrl, mimeType, fileName, username, username, resourceType);
                        firebaseHelper.createResource(resource, new FirebaseHelperV2.SimpleCallback() {
                            @Override public void onSuccess() {
                                if (getActivity() != null) {
                                    getActivity().runOnUiThread(() -> {
                                        Toast.makeText(getContext(), "Resource uploaded", Toast.LENGTH_SHORT).show();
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

    private String guessResourceType(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.contains("note")) return "Notes";
        if (lower.contains("ppt") || lower.contains("presentation")) return "PPT";
        if (lower.contains("lab")) return "Lab Manual";
        if (lower.contains("paper") || lower.contains("prev")) return "Previous Paper";
        if (lower.endsWith(".pdf")) return "PDF";
        return "Document";
    }

    private String getFileName(Uri uri) {
        String result = "file";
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
        firebaseHelper.getResourcesForClass(classId, new FirebaseHelperV2.ResourceListCallback() {
            @Override public void onSuccess(List<Resource> list) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        adapter.setResources(list);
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
