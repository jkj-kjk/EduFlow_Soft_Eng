package com.example.eduflow_soft_eng;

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

import com.example.eduflow_soft_eng.adapter.StudentSelectionAdapter;
import com.example.eduflow_soft_eng.model.ClassRoom;
import com.example.eduflow_soft_eng.model.UserV2;

import java.util.ArrayList;
import java.util.List;

public class StudentsFragment extends Fragment {

    private static final String ARG_CLASS_ID = "classId";
    private static final String ARG_USERNAME = "username";
    private static final String ARG_ROLE = "role";

    private String classId;
    private String username;
    private String role;
    private FirebaseHelperV2 firebaseHelper;

    private RecyclerView recyclerView;
    private StudentSelectionAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    public static StudentsFragment newInstance(String classId, String username, String role) {
        StudentsFragment f = new StudentsFragment();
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
        View v = inflater.inflate(R.layout.fragment_students, container, false);
        recyclerView = v.findViewById(R.id.recyclerStudents);
        swipeRefresh = v.findViewById(R.id.swipeRefresh);
        progressBar = v.findViewById(R.id.progressBar);
        tvEmpty = v.findViewById(R.id.tvEmpty);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        boolean readOnly = !"faculty".equals(role) && !"admin".equals(role);
        adapter = new StudentSelectionAdapter(() -> {}, readOnly);
        recyclerView.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadData);
        loadData();
        return v;
    }

    private void loadData() {
        showLoading(true);
        firebaseHelper.getClassById(classId, new FirebaseHelperV2.ClassCallback() {
            @Override public void onSuccess(ClassRoom cls) {
                if (getActivity() == null) return;
                List<UserV2> students = new ArrayList<>();
                if (cls.studentIds != null && cls.studentNames != null) {
                    for (int i = 0; i < cls.studentIds.size(); i++) {
                        UserV2 u = new UserV2();
                        u.username = cls.studentIds.get(i);
                        u.fullName = i < cls.studentNames.size() ? cls.studentNames.get(i) : u.username;
                        students.add(u);
                    }
                }
                getActivity().runOnUiThread(() -> {
                    adapter.setStudents(students);
                    showEmpty(students.isEmpty());
                    showLoading(false);
                    swipeRefresh.setRefreshing(false);
                });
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
