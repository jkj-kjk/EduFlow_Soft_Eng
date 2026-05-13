package com.example.eduflow_soft_eng;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.eduflow_soft_eng.adapter.ClassAdapter;
import com.example.eduflow_soft_eng.model.ClassRoom;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.List;

public class ClassListActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ClassAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private FloatingActionButton fabAddClass;
    private MaterialToolbar toolbar;

    private FirebaseHelperV2 firebaseHelper;
    private String username;
    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_class_list);

        username = getIntent().getStringExtra("USERNAME");
        role = getIntent().getStringExtra("ROLE");
        if (username == null) username = "";
        if (role == null) role = "student";

        firebaseHelper = new FirebaseHelperV2();

        initializeViews();
        NavigationDrawerHelper.setup(this, username, role);
        setupRecyclerView();
        setupListeners();
        loadClasses();
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        recyclerView = findViewById(R.id.recyclerClasses);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);
        fabAddClass = findViewById(R.id.fabAddClass);

        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> {
            DrawerLayout drawer = findViewById(R.id.drawerLayout);
            if (drawer != null) drawer.openDrawer(GravityCompat.START);
            else finish();
        });

        fabAddClass.setVisibility(View.GONE);
        if ("faculty".equals(role) || "admin".equals(role)) {
            fabAddClass.setVisibility(View.VISIBLE);
        }
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ClassAdapter(new ClassAdapter.OnClassClickListener() {
            @Override
            public void onClassClick(ClassRoom cls, int position) {
                Intent intent = new Intent(ClassListActivity.this, ClassDetailActivity.class);
                intent.putExtra("CLASS_ID", cls.classId);
                intent.putExtra("CLASS_NAME", cls.subjectName);
                intent.putExtra("USERNAME", username);
                intent.putExtra("ROLE", role);
                startActivity(intent);
            }

            @Override
            public void onClassLongClick(ClassRoom cls, int position) {
                if ("admin".equals(role)) {
                    showAdminOptions(cls);
                } else if ("faculty".equals(role) && username.equals(cls.facultyId)) {
                    showFacultyOptions(cls);
                }
            }
        });
        recyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        swipeRefresh.setOnRefreshListener(this::loadClasses);
        fabAddClass.setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateClassActivity.class);
            intent.putExtra("USERNAME", username);
            intent.putExtra("ROLE", role);
            startActivity(intent);
        });
    }

    private void loadClasses() {
        showLoading(true);
        if ("admin".equals(role)) {
            firebaseHelper.getAllClasses(new FirebaseHelperV2.ClassListCallback() {
                @Override public void onSuccess(List<ClassRoom> classes) {
                    runOnUiThread(() -> {
                        adapter.setClasses(classes);
                        showEmpty(classes.isEmpty());
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                    });
                }
                @Override public void onFailure(String error) {
                    runOnUiThread(() -> {
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                        Toast.makeText(ClassListActivity.this, error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } else if ("faculty".equals(role)) {
            firebaseHelper.getClassesForFaculty(username, new FirebaseHelperV2.ClassListCallback() {
                @Override public void onSuccess(List<ClassRoom> classes) {
                    runOnUiThread(() -> {
                        adapter.setClasses(classes);
                        showEmpty(classes.isEmpty());
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                    });
                }
                @Override public void onFailure(String error) {
                    runOnUiThread(() -> {
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                        Toast.makeText(ClassListActivity.this, error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } else {
            firebaseHelper.getClassesForStudent(username, new FirebaseHelperV2.ClassListCallback() {
                @Override public void onSuccess(List<ClassRoom> classes) {
                    runOnUiThread(() -> {
                        adapter.setClasses(classes);
                        showEmpty(classes.isEmpty());
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                    });
                }
                @Override public void onFailure(String error) {
                    runOnUiThread(() -> {
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                        Toast.makeText(ClassListActivity.this, error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        }
    }

    private void showAdminOptions(ClassRoom cls) {
        String[] options = {"Delete Class"};
        new AlertDialog.Builder(this)
            .setTitle(cls.subjectName)
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    new AlertDialog.Builder(this)
                        .setTitle("Delete Class")
                        .setMessage("Are you sure?")
                        .setPositiveButton("Delete", (d, w) -> {
                            firebaseHelper.deleteClass(cls.classId, new FirebaseHelperV2.SimpleCallback() {
                                @Override public void onSuccess() {
                                    runOnUiThread(() -> {
                                        Toast.makeText(ClassListActivity.this, "Class deleted", Toast.LENGTH_SHORT).show();
                                        loadClasses();
                                    });
                                }
                                @Override public void onFailure(String error) {
                                    runOnUiThread(() -> Toast.makeText(ClassListActivity.this, error, Toast.LENGTH_SHORT).show());
                                }
                            });
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                }
            })
            .show();
    }

    private void showFacultyOptions(ClassRoom cls) {
        String[] options = {"Delete Class"};
        new AlertDialog.Builder(this)
            .setTitle(cls.subjectName)
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    new AlertDialog.Builder(this)
                        .setTitle("Delete Class")
                        .setMessage("Are you sure?")
                        .setPositiveButton("Delete", (d, w) -> {
                            firebaseHelper.deleteClass(cls.classId, new FirebaseHelperV2.SimpleCallback() {
                                @Override public void onSuccess() {
                                    runOnUiThread(() -> {
                                        Toast.makeText(ClassListActivity.this, "Class deleted", Toast.LENGTH_SHORT).show();
                                        loadClasses();
                                    });
                                }
                                @Override public void onFailure(String error) {
                                    runOnUiThread(() -> Toast.makeText(ClassListActivity.this, error, Toast.LENGTH_SHORT).show());
                                }
                            });
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                }
            })
            .show();
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showEmpty(boolean show) {
        tvEmpty.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadClasses();
    }
}
