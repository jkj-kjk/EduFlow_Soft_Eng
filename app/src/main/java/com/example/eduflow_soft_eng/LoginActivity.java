package com.example.eduflow_soft_eng;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Log;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.FirebaseDatabase;

public class LoginActivity extends AppCompatActivity {
    
    private TextInputEditText etUsername, etPassword;
    private CheckBox cbRememberMe;
    private Spinner spinnerRole;
    private Button btnLogin;
    private ProgressBar progressBar;
    private FirebaseHelper firebaseHelper;
    private SharedPreferences sharedPreferences;
    private ArrayAdapter<CharSequence> roleAdapter;
    private static final String PREFS_NAME = "EduFlowPrefs";
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        try {
            sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            initializeViews();
            setupClickListeners();

            // Initialize FirebaseHelper (Firebase is auto-initialized by google-services.json)
            firebaseHelper = new FirebaseHelper();

            // Initialize admin password in database
            initializeAdminPassword();

            // Load saved credentials if Remember Me was checked
            loadSavedCredentials();
        } catch (Exception e) {
            Toast.makeText(this, "Error initializing app: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void initializeViews() {
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        cbRememberMe = findViewById(R.id.cbRememberMe);
        spinnerRole = findViewById(R.id.spinnerRole);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);

        roleAdapter = ArrayAdapter.createFromResource(this,
                R.array.roles_array, android.R.layout.simple_spinner_item);
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRole.setAdapter(roleAdapter);
    }

    private void loadSavedCredentials() {
        boolean rememberMe = sharedPreferences.getBoolean("remember_me", false);
        if (rememberMe) {
            String savedUsername = sharedPreferences.getString("saved_username", "");
            String savedPassword = sharedPreferences.getString("saved_password", "");
            String savedRole = sharedPreferences.getString("saved_role", "Student");
            if (!savedUsername.isEmpty() && !savedPassword.isEmpty()) {
                etUsername.setText(savedUsername);
                etPassword.setText(savedPassword);
                cbRememberMe.setChecked(true);
                int position = roleAdapter.getPosition(savedRole);
                if (position >= 0) spinnerRole.setSelection(position);
                // Auto-login
                attemptLogin();
            }
        }
    }
    
    private void initializeAdminPassword() {
        // Set admin password in Firebase database safely
        try {
            FirebaseDatabase.getInstance()
                .getReference("admin/password").setValue("admin123")
                .addOnSuccessListener(aVoid -> {
                    // Admin password set successfully
                })
                .addOnFailureListener(e -> {
                    // Handle failure silently
                });
        } catch (Exception e) {
            // Handle initialization error
        }
    }
    
    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> attemptLogin());
    }
    
    private void attemptLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String role = spinnerRole.getSelectedItem().toString().toLowerCase();

        if (validateInput(username, password)) {
            showLoading(true);

            // Check if FirebaseHelper is initialized
            if (firebaseHelper == null) {
                showLoading(false);
                Toast.makeText(this, "Firebase not initialized. Please restart app.", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                // Use Firebase authentication
                firebaseHelper.authenticateUser(username, password, role, new FirebaseHelper.AuthCallback() {
                    @Override
                    public void onSuccess(String authRole) {
                        runOnUiThread(() -> {
                            showLoading(false);

                            // Save or clear credentials based on Remember Me
                            saveOrClearCredentials(username, password, authRole);

                            // Save current username for topic subscription
                            sharedPreferences.edit().putString("current_username", username).apply();

                            Log.d("LoginActivity", "Login successful for user: " + username);

                            Intent intent = getNotificationTargetIntent(authRole, username);
                            if (intent == null) {
                                if ("admin".equals(authRole)) {
                                    intent = new Intent(LoginActivity.this, SuccessActivity.class);
                                } else {
                                    intent = new Intent(LoginActivity.this, DashboardActivity.class);
                                }
                                intent.putExtra("ROLE", authRole);
                                intent.putExtra("USERNAME", username);
                            }
                            startActivity(intent);
                            finish();
                        });
                    }

                    @Override
                    public void onFailure(String error) {
                        runOnUiThread(() -> {
                            showLoading(false);
                            Toast.makeText(LoginActivity.this, error, Toast.LENGTH_SHORT).show();
                        });
                    }
                });
            } catch (Exception e) {
                showLoading(false);
                Toast.makeText(this, "Authentication error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void saveOrClearCredentials(String username, String password, String role) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        if (cbRememberMe.isChecked()) {
            editor.putBoolean("remember_me", true);
            editor.putString("saved_username", username);
            editor.putString("saved_password", password);
            editor.putString("saved_role", role);
        } else {
            editor.putBoolean("remember_me", false);
            editor.remove("saved_username");
            editor.remove("saved_password");
            editor.remove("saved_role");
        }
        editor.apply();
    }
    
    private Intent getNotificationTargetIntent(String role, String username) {
        if (getIntent() == null || getIntent().getExtras() == null) return null;
        String type = getIntent().getStringExtra("type");
        if (type == null) return null;

        String assignmentId = getIntent().getStringExtra("assignmentId");
        String classId = getIntent().getStringExtra("classId");

        Intent intent;
        if ("assignment".equals(type) || "deadline_reminder".equals(type) || "feedback".equals(type) || "review".equals(type)) {
            intent = new Intent(this, AssignmentDetailActivity.class);
            intent.putExtra("ASSIGNMENT_ID", assignmentId);
            intent.putExtra("CLASS_ID", classId);
        } else if ("announcement".equals(type)) {
            intent = new Intent(this, ClassDetailActivity.class);
            intent.putExtra("CLASS_ID", classId);
        } else {
            return null;
        }
        intent.putExtra("USERNAME", username);
        intent.putExtra("ROLE", role);
        return intent;
    }

    private boolean validateInput(String username, String password) {
        if (username.isEmpty()) {
            etUsername.setError("Username is required");
            etUsername.requestFocus();
            return false;
        }
        
        if (password.isEmpty()) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return false;
        }
        
        return true;
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!show);
    }
}
