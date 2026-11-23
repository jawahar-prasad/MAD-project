package com.example.classconnect.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.classconnect.data.model.User;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityProfileBinding;
import com.example.classconnect.ui.auth.LoginActivity;
import com.example.classconnect.utils.AppConfig;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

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
                binding.progressBar.setVisibility(View.GONE);
                if (user != null) {
                    String name = user.getFullName() != null ? user.getFullName() : user.getName();
                    binding.tvName.setText(name != null ? name : "N/A");
                    binding.tvEmail.setText(user.getEmail() != null ? user.getEmail() : "N/A");
                    String role = user.getRole() != null ? user.getRole().toUpperCase() : "N/A";
                    if (com.example.classconnect.utils.AppConfig.DEMO_MODE) {
                        binding.tvRole.setText(role + " (DEMO)");
                    } else {
                        binding.tvRole.setText(role);
                    }
                } else {
                    binding.tvName.setText("N/A");
                    binding.tvEmail.setText("N/A");
                    binding.tvRole.setText("N/A");
                }
            }

            @Override
            public void onError(String message) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(ProfileActivity.this, "Error loading profile: " + message,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupListeners() {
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

    private void performLogout() {
        FirebaseRepository.getInstance().signOut();

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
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
