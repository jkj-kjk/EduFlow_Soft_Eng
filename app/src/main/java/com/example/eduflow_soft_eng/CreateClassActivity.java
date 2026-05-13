package com.example.eduflow_soft_eng;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eduflow_soft_eng.adapter.StudentSelectionAdapter;
import com.example.eduflow_soft_eng.model.ClassRoom;
import com.example.eduflow_soft_eng.model.UserV2;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class CreateClassActivity extends AppCompatActivity {

    private TextInputEditText etSubjectName, etSubjectCode, etSemester, etSection, etDepartment, etSearchStudents;
    private MaterialButton btnSelectAll, btnDeselectAll, btnCreateClass;
    private TextView tvSelectedCount;
    private RecyclerView recyclerStudents;
    private MaterialToolbar toolbar;
    private ProgressBar progressBar;

    private FirebaseHelperV2 firebaseHelper;
    private StudentSelectionAdapter adapter;
    private List<UserV2> allStudents = new ArrayList<>();
    private String username;
    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_class);

        username = getIntent().getStringExtra("USERNAME");
        role = getIntent().getStringExtra("ROLE");

        firebaseHelper = new FirebaseHelperV2();

        initializeViews();
        setupListeners();
        loadStudents();
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        etSubjectName = findViewById(R.id.etSubjectName);
        etSubjectCode = findViewById(R.id.etSubjectCode);
        etSemester = findViewById(R.id.etSemester);
        etSection = findViewById(R.id.etSection);
        etDepartment = findViewById(R.id.etDepartment);
        etSearchStudents = findViewById(R.id.etSearchStudents);
        btnSelectAll = findViewById(R.id.btnSelectAll);
        btnDeselectAll = findViewById(R.id.btnDeselectAll);
        btnCreateClass = findViewById(R.id.btnCreateClass);
        tvSelectedCount = findViewById(R.id.tvSelectedCount);
        recyclerStudents = findViewById(R.id.recyclerStudents);
        progressBar = new ProgressBar(this);

        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerStudents.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentSelectionAdapter(() -> updateSelectedCount());
        recyclerStudents.setAdapter(adapter);
    }

    private void setupListeners() {
        btnSelectAll.setOnClickListener(v -> adapter.selectAll(true));
        btnDeselectAll.setOnClickListener(v -> adapter.selectAll(false));
        btnCreateClass.setOnClickListener(v -> createClass());

        etSearchStudents.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filterStudents(s.toString()); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void loadStudents() {
        firebaseHelper.getAllUsers("student", new FirebaseHelperV2.UserV2ListCallback() {
            @Override public void onSuccess(List<UserV2> users) {
                runOnUiThread(() -> {
                    allStudents = users;
                    adapter.setStudents(users);
                    updateSelectedCount();
                });
            }
            @Override public void onFailure(String error) {
                runOnUiThread(() -> Toast.makeText(CreateClassActivity.this, error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void filterStudents(String query) {
        if (query.isEmpty()) {
            adapter.setStudents(allStudents);
        } else {
            List<UserV2> filtered = new ArrayList<>();
            for (UserV2 u : allStudents) {
                String name = u.fullName != null ? u.fullName.toLowerCase() : "";
                String roll = u.rollNumber != null ? u.rollNumber.toLowerCase() : "";
                String uname = u.username != null ? u.username.toLowerCase() : "";
                if (name.contains(query.toLowerCase()) || roll.contains(query.toLowerCase()) || uname.contains(query.toLowerCase())) {
                    filtered.add(u);
                }
            }
            adapter.setStudents(filtered);
        }
        updateSelectedCount();
    }

    private void updateSelectedCount() {
        int count = adapter.getSelectedStudents().size();
        tvSelectedCount.setText(count + " selected");
    }

    private void createClass() {
        String subjectName = etSubjectName.getText().toString().trim();
        String subjectCode = etSubjectCode.getText().toString().trim();
        String semester = etSemester.getText().toString().trim();
        String section = etSection.getText().toString().trim();
        String department = etDepartment.getText().toString().trim();

        if (subjectName.isEmpty()) { etSubjectName.setError("Required"); etSubjectName.requestFocus(); return; }
        if (subjectCode.isEmpty()) { etSubjectCode.setError("Required"); etSubjectCode.requestFocus(); return; }
        if (semester.isEmpty()) { etSemester.setError("Required"); etSemester.requestFocus(); return; }

        List<UserV2> selected = adapter.getSelectedStudents();
        ClassRoom cls = new ClassRoom(null, subjectName, subjectCode, semester, section, department, username, username);
        for (UserV2 u : selected) {
            cls.studentIds.add(u.username);
            cls.studentNames.add(u.fullName != null ? u.fullName : u.username);
        }

        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Creating class...");
        pd.setCancelable(false);
        pd.show();

        firebaseHelper.createClass(cls, new FirebaseHelperV2.SimpleCallback() {
            @Override public void onSuccess() {
                runOnUiThread(() -> {
                    pd.dismiss();
                    Toast.makeText(CreateClassActivity.this, "Class created successfully!", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
            @Override public void onFailure(String error) {
                runOnUiThread(() -> {
                    pd.dismiss();
                    Toast.makeText(CreateClassActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
}
