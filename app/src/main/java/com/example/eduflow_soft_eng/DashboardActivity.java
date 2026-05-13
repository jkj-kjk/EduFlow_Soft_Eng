package com.example.eduflow_soft_eng;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.google.android.material.textfield.TextInputEditText;
import com.squareup.picasso.Picasso;

public class DashboardActivity extends AppCompatActivity {
    
    private TextView tvWelcome;
    private ImageView ivProfilePhoto;
    private TextInputEditText etFullName, etEmail, etPhone, etDepartment, etRollNumber, etYear;
    private Button btnSaveProfile, btnUploadPhoto, btnLogout;
    private ImageButton btnOpenDrawer;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private FirebaseHelper firebaseHelper;
    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "EduFlowPrefs";
    private String username;
    private String role;
    private Uri selectedImageUri;
    private String profilePhotoUrl = "";
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        
        try {
            sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            getIntentData();
            initializeViews();
            initializeFirebase();
            setupUI();
            setupClickListeners();
            loadExistingProfile();
        } catch (Exception e) {
            Toast.makeText(this, "Error initializing dashboard: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void getIntentData() {
        username = getIntent().getStringExtra("USERNAME");
        role = getIntent().getStringExtra("ROLE");
        if (role == null) role = "student";
    }
    
    private void initializeViews() {
        tvWelcome = findViewById(R.id.tvWelcome);
        ivProfilePhoto = findViewById(R.id.ivProfilePhoto);
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etDepartment = findViewById(R.id.etDepartment);
        etRollNumber = findViewById(R.id.etRollNumber);
        etYear = findViewById(R.id.etYear);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnUploadPhoto = findViewById(R.id.btnUploadPhoto);
        btnLogout = findViewById(R.id.btnLogout);
        btnOpenDrawer = findViewById(R.id.btnOpenDrawer);
        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
    }
    
    private void initializeFirebase() {
        try {
            firebaseHelper = new FirebaseHelper();
        } catch (Exception e) {
            Toast.makeText(this, "Firebase initialization failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void setupUI() {
        String displayRole = role.substring(0, 1).toUpperCase() + role.substring(1);
        tvWelcome.setText("Welcome, " + username + "!");
        // Update the dashboard header title based on role
        TextView tvDashTitle = findViewById(R.id.tvDashTitle);
        if (tvDashTitle != null) tvDashTitle.setText(displayRole + " Dashboard");
    }
    
    private void setupClickListeners() {
        btnSaveProfile.setOnClickListener(v -> saveProfile());
        btnUploadPhoto.setOnClickListener(v -> selectImage());
        btnLogout.setOnClickListener(v -> signOut());
        btnOpenDrawer.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                Toast.makeText(this, "Home (Announcements)", Toast.LENGTH_SHORT).show();
            } else if (id == R.id.nav_academic) {
                Intent intent = new Intent(DashboardActivity.this, ClassListActivity.class);
                intent.putExtra("USERNAME", username);
                intent.putExtra("ROLE", role);
                startActivity(intent);
            } else if (id == R.id.nav_placement) {
                Intent intent = new Intent(DashboardActivity.this, PlacementActivity.class);
                intent.putExtra("USERNAME", username);
                intent.putExtra("ROLE", role);
                startActivity(intent);
            } else if (id == R.id.nav_resource) {
                Intent intent = new Intent(DashboardActivity.this, ClassListActivity.class);
                intent.putExtra("USERNAME", username);
                intent.putExtra("ROLE", role);
                startActivity(intent);
            } else if (id == R.id.nav_ai_assistant) {
                Intent intent = new Intent(DashboardActivity.this, AIAssistantActivity.class);
                startActivity(intent);
            } else if (id == R.id.nav_profile) {
                Intent intent = new Intent(DashboardActivity.this, AnalyticsActivity.class);
                intent.putExtra("USERNAME", username);
                intent.putExtra("ROLE", role);
                startActivity(intent);
            } else if (id == R.id.nav_signout) {
                signOut();
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });
    }
    
    private void loadExistingProfile() {
        if (firebaseHelper != null) {
            firebaseHelper.getStudentProfile(username, new FirebaseHelper.ProfileCallback() {
                @Override
                public void onSuccess(FirebaseHelper.StudentProfile profile) {
                    runOnUiThread(() -> {
                        etFullName.setText(profile.fullName);
                        etEmail.setText(profile.email);
                        etPhone.setText(profile.phone);
                        etDepartment.setText(profile.department);
                        etRollNumber.setText(profile.rollNumber);
                        etYear.setText(profile.year);
                        profilePhotoUrl = profile.profilePhotoUrl != null ? profile.profilePhotoUrl : "";

                        // Update drawer header with user info
                        View headerView = navigationView.getHeaderView(0);
                        TextView navHeaderName = headerView.findViewById(R.id.navHeaderName);
                        TextView navHeaderRoll = headerView.findViewById(R.id.navHeaderRoll);
                        ImageView navHeaderImage = headerView.findViewById(R.id.navHeaderImage);
                        navHeaderName.setText(profile.fullName != null && !profile.fullName.isEmpty() ? profile.fullName : username);
                        navHeaderRoll.setText(profile.rollNumber != null && !profile.rollNumber.isEmpty() ? profile.rollNumber : username);
                        if (!profilePhotoUrl.isEmpty()) {
                            Picasso.get().load(profilePhotoUrl).placeholder(R.drawable.ic_person).into(navHeaderImage);
                        }
                        android.util.Log.d("Dashboard", "Loaded photo URL from Firebase: " + profilePhotoUrl);

                        // Load profile photo if URL exists
                        if (!profilePhotoUrl.isEmpty()) {
                            android.util.Log.d("Dashboard", "Loading image with Picasso: " + profilePhotoUrl);
                            Picasso.get()
                                .load(profilePhotoUrl)
                                .placeholder(R.drawable.ic_person)
                                .error(R.drawable.ic_person)
                                .into(ivProfilePhoto);
                        } else {
                            // No photo URL, show default
                            android.util.Log.d("Dashboard", "No photo URL found, showing default");
                            ivProfilePhoto.setImageResource(R.drawable.ic_person);
                        }
                    });
                }
                
                @Override
                public void onFailure(String error) {
                    // Profile doesn't exist yet, that's okay
                    runOnUiThread(() -> {
                        // Keep fields empty for new profile
                        ivProfilePhoto.setImageResource(R.drawable.ic_person);
                    });
                }
            });
        }
    }
    
    private void saveProfile() {
        if (validateInput()) {
            FirebaseHelper.StudentProfile profile = new FirebaseHelper.StudentProfile(
                etFullName.getText().toString().trim(),
                etEmail.getText().toString().trim(),
                etPhone.getText().toString().trim(),
                etDepartment.getText().toString().trim(),
                etRollNumber.getText().toString().trim(),
                etYear.getText().toString().trim(),
                profilePhotoUrl
            );
            
            if (firebaseHelper != null) {
                firebaseHelper.saveStudentProfile(username, profile, new FirebaseHelper.ProfileSaveCallback() {
                    @Override
                    public void onSuccess() {
                        runOnUiThread(() -> {
                            Toast.makeText(DashboardActivity.this, "Profile saved successfully!", Toast.LENGTH_SHORT).show();
                        });
                    }
                    
                    @Override
                    public void onFailure(String error) {
                        runOnUiThread(() -> {
                            Toast.makeText(DashboardActivity.this, "Failed to save profile: " + error, Toast.LENGTH_SHORT).show();
                        });
                    }
                });
            }
        }
    }
    
    private boolean validateInput() {
        if (etFullName.getText().toString().trim().isEmpty()) {
            etFullName.setError("Full name is required");
            etFullName.requestFocus();
            return false;
        }
        
        if (etEmail.getText().toString().trim().isEmpty()) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return false;
        }
        
        if (etPhone.getText().toString().trim().isEmpty()) {
            etPhone.setError("Phone number is required");
            etPhone.requestFocus();
            return false;
        }
        
        if (etDepartment.getText().toString().trim().isEmpty()) {
            etDepartment.setError("Department is required");
            etDepartment.requestFocus();
            return false;
        }
        
        if (etRollNumber.getText().toString().trim().isEmpty()) {
            etRollNumber.setError("Roll number is required");
            etRollNumber.requestFocus();
            return false;
        }
        
        if (etYear.getText().toString().trim().isEmpty()) {
            etYear.setError("Year is required");
            etYear.requestFocus();
            return false;
        }
        
        return true;
    }
    
    @SuppressLint("GestureBackNavigation")
    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }

    private void signOut() {
        // Clear saved credentials from SharedPreferences
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean("remember_me", false);
        editor.remove("saved_username");
        editor.remove("saved_password");
        editor.remove("saved_role");
        editor.apply();

        Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
        startActivity(intent);
        finish();
    }
    
    // Image selection and upload methods
    private void selectImage() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        imagePickerLauncher.launch(intent);
    }
    
    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                selectedImageUri = result.getData().getData();
                ivProfilePhoto.setImageURI(selectedImageUri);
                uploadImageToCloudinary();
            }
        }
    );
    
    private void uploadImageToCloudinary() {
        if (selectedImageUri != null) {
            String sanitizedUsername = username.replaceAll("[^a-zA-Z0-9_]", "_");
            String publicId = "id_cards/" + sanitizedUsername;

            Toast.makeText(this, "Uploading ID Card...", Toast.LENGTH_SHORT).show();

            CloudinaryHelper.uploadImage(this, selectedImageUri, publicId, new CloudinaryHelper.CloudinaryUploadListener() {
                @Override
                public void onStart(String requestId) {
                    runOnUiThread(() -> {
                        Toast.makeText(DashboardActivity.this, "Upload started", Toast.LENGTH_SHORT).show();
                    });
                }

                @Override
                public void onProgress(long bytes, long totalBytes) {
                    runOnUiThread(() -> {
                        if (totalBytes > 0) {
                            int progress = (int) ((bytes * 100) / totalBytes);
                            Toast.makeText(DashboardActivity.this, "Upload: " + progress + "%", Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                @Override
                public void onSuccess(String imageUrl) {
                    runOnUiThread(() -> {
                        profilePhotoUrl = imageUrl;
                        Toast.makeText(DashboardActivity.this, "ID Card uploaded successfully!", Toast.LENGTH_LONG).show();

                        // Auto-save the photo URL to Firebase so it persists across sessions
                        if (firebaseHelper != null) {
                            firebaseHelper.saveProfilePhotoUrl(username, imageUrl, new FirebaseHelper.ProfileSaveCallback() {
                                @Override
                                public void onSuccess() {
                                    android.util.Log.d("Dashboard", "Photo URL saved to Firebase: " + imageUrl);
                                }

                                @Override
                                public void onFailure(String error) {
                                    android.util.Log.e("Dashboard", "Failed to save photo URL: " + error);
                                }
                            });
                        }
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        Toast.makeText(DashboardActivity.this, "Upload failed: " + error, Toast.LENGTH_LONG).show();
                        android.util.Log.e("CloudinaryUpload", "Upload failed: " + error);
                    });
                }
            });
        } else {
            Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show();
        }
    }
}
