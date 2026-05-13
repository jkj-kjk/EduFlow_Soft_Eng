package com.example.eduflow_soft_eng;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.eduflow_soft_eng.adapter.AnnouncementAdapter;
import com.example.eduflow_soft_eng.model.Announcement;
import com.example.eduflow_soft_eng.model.ClassRoom;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class StreamFragment extends Fragment {

    private static final String ARG_CLASS_ID = "classId";
    private static final String ARG_USERNAME = "username";
    private static final String ARG_ROLE = "role";

    private String classId;
    private String username;
    private String role;
    private FirebaseHelperV2 firebaseHelper;

    private RecyclerView recyclerView;
    private AnnouncementAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private FloatingActionButton fabAdd;

    public static StreamFragment newInstance(String classId, String username, String role) {
        StreamFragment f = new StreamFragment();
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
        View v = inflater.inflate(R.layout.fragment_stream, container, false);
        recyclerView = v.findViewById(R.id.recyclerAnnouncements);
        swipeRefresh = v.findViewById(R.id.swipeRefresh);
        progressBar = v.findViewById(R.id.progressBar);
        tvEmpty = v.findViewById(R.id.tvEmpty);
        fabAdd = v.findViewById(R.id.fabAddAnnouncement);

        if ("faculty".equals(role)) {
            fabAdd.setVisibility(View.VISIBLE);
            fabAdd.setOnClickListener(view -> showAnnouncementDialog());
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AnnouncementAdapter((a, pos) -> {});
        recyclerView.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadData);
        loadData();
        return v;
    }

    private void loadData() {
        showLoading(true);
        firebaseHelper.getAnnouncementsForClass(classId, new FirebaseHelperV2.AnnouncementListCallback() {
            @Override public void onSuccess(List<Announcement> list) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        adapter.setAnnouncements(list);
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

    private void showAnnouncementDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_announcement, null);
        TextInputEditText etTitle = dialogView.findViewById(R.id.etTitle);
        TextInputEditText etMessage = dialogView.findViewById(R.id.etMessage);
        com.google.android.material.checkbox.MaterialCheckBox cbPin = dialogView.findViewById(R.id.cbPin);

        AlertDialog dialog = new AlertDialog.Builder(getContext())
            .setTitle("New Announcement")
            .setView(dialogView)
            .create();

        dialogView.findViewById(R.id.btnPost).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String message = etMessage.getText().toString().trim();
            if (title.isEmpty()) { etTitle.setError("Required"); return; }
            if (message.isEmpty()) { etMessage.setError("Required"); return; }

            Announcement a = new Announcement(null, classId, title, message, username, username, cbPin.isChecked());
            firebaseHelper.createAnnouncement(a, new FirebaseHelperV2.SimpleCallback() {
                @Override public void onSuccess() {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Posted!", Toast.LENGTH_SHORT).show();
                            sendAnnouncementNotification(a);
                            dialog.dismiss();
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
        });

        dialog.show();
    }

    private void showLoading(boolean show) {
        if (progressBar != null) progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showEmpty(boolean show) {
        if (tvEmpty != null) tvEmpty.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void sendAnnouncementNotification(Announcement announcement) {
        createInAppNotification(announcement);
    }

    private void createInAppNotification(Announcement announcement) {
        firebaseHelper.getClassById(classId, new FirebaseHelperV2.ClassCallback() {
            @Override public void onSuccess(ClassRoom cls) {
                if (cls.studentIds != null) {
                    for (String studentId : cls.studentIds) {
                        com.example.eduflow_soft_eng.model.NotificationModel notification = 
                            new com.example.eduflow_soft_eng.model.NotificationModel(
                                null, studentId, "New Announcement", 
                                announcement.title,
                                "announcement", classId, announcement.announcementId
                            );
                        firebaseHelper.createNotification(notification, null);
                    }
                }
            }
            @Override public void onFailure(String error) {}
        });
    }
}
