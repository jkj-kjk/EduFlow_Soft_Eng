package com.example.eduflow_soft_eng;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

public class SimpleSuccessActivity extends AppCompatActivity {
    
    private TextView tvWelcomeMessage, tvUserRole;
    private LinearLayout adminPanel;
    private TextInputEditText etNewUsername, etNewPassword;
    private Button btnAddUser, btnLogout;
    private FirebaseHelper firebaseHelper;
    private String role;
    private String username;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_success);
        
        getIntentData();
        initializeViews();
        initializeFirebase();
        setupUI();
        setupClickListeners();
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
        btnAddUser = findViewById(R.id.btnAddUser);
        btnLogout = findViewById(R.id.btnLogout);
    }
    
    private void initializeFirebase() {
        firebaseHelper = new FirebaseHelper();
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
        
        if (validateNewUserInput(newUsername, newPassword)) {
            // Use Firebase to create user
            firebaseHelper.createUser(newUsername, newPassword, "student", new FirebaseHelper.UserCreationCallback() {
                @Override
                public void onSuccess() {
                    runOnUiThread(() -> {
                        Toast.makeText(SimpleSuccessActivity.this, "User '" + newUsername + "' created successfully!", Toast.LENGTH_SHORT).show();
                        etNewUsername.setText("");
                        etNewPassword.setText("");
                    });
                }
                
                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> 
                        Toast.makeText(SimpleSuccessActivity.this, error, Toast.LENGTH_SHORT).show());
                }
            });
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
        Intent intent = new Intent(SimpleSuccessActivity.this, SimpleLoginActivity.class);
        startActivity(intent);
        finish();
    }
}
