package com.example.eduflow_soft_eng;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

public class SuccessActivity extends AppCompatActivity {
    
    private TextView tvWelcomeMessage, tvUserRole;
    private LinearLayout adminPanel;
    private TextInputEditText etNewUsername, etNewPassword;
    private Spinner spinnerNewRole;
    private Button btnAddUser, btnLogout;
    private FirebaseHelper firebaseHelper;
    private String role;
    private String username;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_success);
        
        try {
            getIntentData();
            initializeViews();
            setupUI();
            
            // Initialize Firebase safely
            try {
                firebaseHelper = new FirebaseHelper();
            } catch (Exception e) {
                Toast.makeText(this, "Firebase initialization failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
            
            setupClickListeners();
        } catch (Exception e) {
            Toast.makeText(this, "Error initializing app: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void getIntentData() {
        role = getIntent().getStringExtra("ROLE");
        if (role == null) role = "student";
        username = getIntent().getStringExtra("USERNAME");
    }
    
    private void initializeViews() {
        tvWelcomeMessage = findViewById(R.id.tvWelcomeMessage);
        tvUserRole = findViewById(R.id.tvUserRole);
        adminPanel = findViewById(R.id.adminPanel);
        etNewUsername = findViewById(R.id.etNewUsername);
        etNewPassword = findViewById(R.id.etNewPassword);
        spinnerNewRole = findViewById(R.id.spinnerNewRole);
        btnAddUser = findViewById(R.id.btnAddUser);
        btnLogout = findViewById(R.id.btnLogout);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.roles_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerNewRole.setAdapter(adapter);
    }
    
    private void setupUI() {
        tvWelcomeMessage.setText("Welcome, " + username + "!");

        String displayRole = role.substring(0, 1).toUpperCase() + role.substring(1);
        tvUserRole.setText("Role: " + displayRole);

        if ("admin".equals(role)) {
            adminPanel.setVisibility(View.VISIBLE);
        } else {
            adminPanel.setVisibility(View.GONE);
        }
    }
    
    private void setupClickListeners() {
        btnAddUser.setOnClickListener(v -> addNewUser());
        btnLogout.setOnClickListener(v -> logout());
    }
    
    private void addNewUser() {
        String newUsername = etNewUsername.getText().toString().trim();
        String newPassword = etNewPassword.getText().toString().trim();
        String newRole = spinnerNewRole.getSelectedItem().toString().toLowerCase();

        if (validateNewUserInput(newUsername, newPassword)) {
            // Check if FirebaseHelper is initialized
            if (firebaseHelper == null) {
                Toast.makeText(this, "Firebase not initialized. Please restart app.", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                // Use Firebase to create user
                firebaseHelper.createUser(newUsername, newPassword, newRole, new FirebaseHelper.UserCreationCallback() {
                    @Override
                    public void onSuccess() {
                        runOnUiThread(() -> {
                            String roleLabel = newRole.substring(0, 1).toUpperCase() + newRole.substring(1);
                            Toast.makeText(SuccessActivity.this, roleLabel + " '" + newUsername + "' created successfully!", Toast.LENGTH_SHORT).show();
                            etNewUsername.setText("");
                            etNewPassword.setText("");
                        });
                    }

                    @Override
                    public void onFailure(String error) {
                        runOnUiThread(() ->
                            Toast.makeText(SuccessActivity.this, error, Toast.LENGTH_SHORT).show());
                    }
                });
            } catch (Exception e) {
                Toast.makeText(this, "Error creating user: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    private boolean validateNewUserInput(String username, String password) {
        if (username.isEmpty()) {
            etNewUsername.setError("Username is required");
            etNewUsername.requestFocus();
            return false;
        }
        
        if (password.isEmpty()) {
            etNewPassword.setError("Password is required");
            etNewPassword.requestFocus();
            return false;
        }
        
        if (password.length() < 6) {
            etNewPassword.setError("Password must be at least 6 characters");
            etNewPassword.requestFocus();
            return false;
        }
        
        return true;
    }
    
    private void logout() {
        SharedPreferences prefs = getSharedPreferences("EduFlowPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean("remember_me", false);
        editor.remove("saved_username");
        editor.remove("saved_password");
        editor.remove("saved_role");
        editor.apply();

        Intent intent = new Intent(SuccessActivity.this, LoginActivity.class);
        startActivity(intent);
        finish();
    }
}
