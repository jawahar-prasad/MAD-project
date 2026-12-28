package com.example.classconnect.ui.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.classconnect.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.classconnect.data.model.User;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityProfileBinding;
import com.example.classconnect.ui.auth.LoginActivity;
import com.example.classconnect.ui.reminder.ReminderAssignmentListActivity;
import com.example.classconnect.utils.AppConfig;
import com.example.classconnect.utils.Constants;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private ActivityResultLauncher<String> pickImageLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        uploadProfilePhoto(uri);
                    }
                });

        setupToolbar();
        loadUserProfile();
        setupListeners();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Profile");
            if (com.example.classconnect.utils.AppConfig.DEMO_MODE) {
                getSupportActionBar().setSubtitle("Offline Demo Mode");
            } else {
                getSupportActionBar().setSubtitle("Online • Live Firebase");
            }
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadUserProfile() {
        binding.cardReminders.setVisibility(View.GONE);
        binding.progressBar.setVisibility(View.VISIBLE);

        FirebaseRepository repo = FirebaseRepository.getInstance();
        if (!repo.isUserLoggedIn()) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String uid = repo.getCurrentUserId();

        repo.getUserProfile(uid, new FirebaseRepository.DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                binding.progressBar.setVisibility(View.GONE);
                if (user != null) {
                    String name = user.getFullName() != null ? user.getFullName() : user.getName();
                    binding.tvName.setText(name != null ? name : "N/A");
                    binding.tvEmail.setText(user.getEmail() != null ? user.getEmail() : "N/A");
                    String role = user.getRole() != null ? user.getRole().toUpperCase(Locale.ROOT) : "N/A";
                    if (com.example.classconnect.utils.AppConfig.DEMO_MODE) {
                        binding.tvRole.setText(role + " (DEMO)");
                    } else {
                        binding.tvRole.setText(role);
                    }
                    displayProfilePhoto(user.getProfilePicUrl());
                    binding.cardReminders.setVisibility(
                            Constants.ROLE_STUDENT.equalsIgnoreCase(user.getRole())
                                    ? View.VISIBLE
                                    : View.GONE);
                } else {
                    binding.tvName.setText("N/A");
                    binding.tvEmail.setText("N/A");
                    binding.tvRole.setText("N/A");
                    displayProfilePhoto(null);
                    binding.cardReminders.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(ProfileActivity.this, "Error loading profile: " + message,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void displayProfilePhoto(String url) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (url != null && !url.trim().isEmpty()) {
            Glide.with(this)
                    .load(url)
                    .circleCrop()
                    .placeholder(R.drawable.ic_person)
                    .error(R.drawable.ic_person)
                    .into(binding.ivProfile);
        } else {
            try {
                Glide.with(this).clear(binding.ivProfile);
            } catch (IllegalArgumentException ignored) {
                // Activity context may be tearing down
            }
            binding.ivProfile.setImageResource(R.drawable.ic_person);
        }
    }

    private void openImagePicker() {
        pickImageLauncher.launch("image/*");
    }

    private void uploadProfilePhoto(Uri imageUri) {
        FirebaseRepository repo = FirebaseRepository.getInstance();
        String uid = repo.getCurrentUserId();
        if (uid == null || uid.isEmpty()) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        setPhotoUploading(true);
        String storagePath = Constants.STORAGE_PROFILE_PICTURES + "/" + uid + ".jpg";

        repo.uploadFile(imageUri, storagePath, new FirebaseRepository.DataCallback<String>() {
            @Override
            public void onSuccess(String downloadUrl) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Map<String, Object> updates = new HashMap<>();
                updates.put(Constants.FIELD_PROFILE_PIC_URL, downloadUrl);

                repo.updateUserProfile(uid, updates, new FirebaseRepository.DataCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        setPhotoUploading(false);
                        displayProfilePhoto(downloadUrl);
                        Toast.makeText(ProfileActivity.this,
                                "Profile photo updated!", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        setPhotoUploading(false);
                        Toast.makeText(ProfileActivity.this,
                                "Failed to save profile photo: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setPhotoUploading(false);
                Toast.makeText(ProfileActivity.this,
                        "Failed to upload photo: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setPhotoUploading(boolean isUploading) {
        binding.progressBar.setVisibility(isUploading ? View.VISIBLE : View.GONE);
        binding.ivProfile.setEnabled(!isUploading);
        binding.avatarContainer.setEnabled(!isUploading);
        binding.btnChangePhoto.setEnabled(!isUploading);
    }

    private void setupListeners() {
        binding.avatarContainer.setOnClickListener(v -> openImagePicker());
        binding.ivProfile.setOnClickListener(v -> openImagePicker());
        binding.btnChangePhoto.setOnClickListener(v -> openImagePicker());

        View.OnClickListener openRemindersListener = v -> startActivity(
                new Intent(ProfileActivity.this, ReminderAssignmentListActivity.class));
        binding.cardReminders.setOnClickListener(openRemindersListener);
        binding.btnReminders.setOnClickListener(openRemindersListener);
        if (AppConfig.DEMO_MODE) {
            binding.btnResetDemo.setVisibility(View.VISIBLE);
            binding.btnResetDemo.setOnClickListener(v -> {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Reset Demo Data")
                        .setMessage("Are you sure you want to restore all pre-seeded classrooms, assignments, and submissions to their default state?")
                        .setPositiveButton("Reset", (dialog, which) -> {
                            FirebaseRepository.getInstance().resetDemoData();
                            Toast.makeText(this, "Demo data reset successfully!", Toast.LENGTH_SHORT).show();
                            loadUserProfile();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        }

        binding.btnLogout.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout of ClassConnect?")
                    .setPositiveButton("Logout", (dialog, which) -> performLogout())
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        binding.tvAbout.setOnClickListener(v -> showAboutDialog());
    }

    private boolean isLoggingOut;

    private void performLogout() {
        if (isLoggingOut) {
            return;
        }
        isLoggingOut = true;
        binding.btnLogout.setEnabled(false);
        FirebaseRepository.getInstance().signOut(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void showAboutDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("About ClassConnect")
                .setMessage("ClassConnect v1.0\n\n" +
                        "A comprehensive smart classroom and learning management platform for teachers and students.\n\n" +
                        "Features:\n" +
                        "• Create and manage classrooms with unique join codes\n" +
                        "• Post announcements and classroom discussions\n" +
                        "• Create, submit, and evaluate assignments\n" +
                        "• Upload learning materials and lecture notes\n" +
                        "• Grade submissions with marks and personalized feedback\n" +
                        "• Full offline demo mode with persistent local storage\n\n" +
                        "Engineered for Android with Material Design 3")
                .setPositiveButton("OK", null)
                .show();
    }
}
