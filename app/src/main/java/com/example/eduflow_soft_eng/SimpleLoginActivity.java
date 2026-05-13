package com.example.eduflow_soft_eng;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.FirebaseDatabase;

public class SimpleLoginActivity extends AppCompatActivity {
    
    private TextInputEditText etUsername, etPassword;
    private Button btnLogin;
    private ProgressBar progressBar;
    private FirebaseHelper firebaseHelper;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        
        initializeViews();
        initializeFirebase();
        setupClickListeners();
        
        // Initialize admin password if not exists
        initializeAdminPassword();
    }
    
    private void initializeViews() {
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);
    }
    
    private void initializeFirebase() {
        firebaseHelper = new FirebaseHelper();
    }
    
    private void initializeAdminPassword() {
        // Set admin password in Firebase database
        FirebaseDatabase.getInstance("https://eduflow-b830a-default-rtdb.asia-southeast1.firebasedatabase.app/")
            .getReference("admin/password").setValue("admin123");
    }
    
    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> attemptLogin());
    }
    
    private void attemptLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        
        if (validateInput(username, password)) {
            showLoading(true);
            
            // Use Firebase authentication
            firebaseHelper.authenticateUser(username, password, "student", new FirebaseHelper.AuthCallback() {
                @Override
                public void onSuccess(String authRole) {
                    runOnUiThread(() -> {
                        showLoading(false);
                        // FCM Topics auto-subscription handled by EduFlowFCMService

                        Intent intent = new Intent(SimpleLoginActivity.this, SimpleSuccessActivity.class);
                        intent.putExtra("ROLE", authRole);
                        intent.putExtra("USERNAME", username);
                        startActivity(intent);
                        finish();
                    });
                }
                
                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> {
                        showLoading(false);
                        Toast.makeText(SimpleLoginActivity.this, error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        }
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
