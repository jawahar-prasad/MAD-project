package com.example.classconnect.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.classconnect.data.model.User;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityLoginBinding;
import com.example.classconnect.ui.dashboard.StudentDashboardActivity;
import com.example.classconnect.ui.dashboard.TeacherDashboardActivity;
import com.example.classconnect.utils.AppConfig;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseRepository firebaseRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseRepository = FirebaseRepository.getInstance();

        // Check if user is already logged in
        if (firebaseRepository.isUserLoggedIn()) {
            binding.progressBar.setVisibility(View.VISIBLE);
            String userId = firebaseRepository.getCurrentUserId();
            firebaseRepository.getUserData(userId, user -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                binding.progressBar.setVisibility(View.GONE);
                if (user != null) {
                    navigateToDashboard(user.getRole());
                } else {
                    Toast.makeText(LoginActivity.this,
                            "Account profile not found. Please sign in again.",
                            Toast.LENGTH_LONG).show();
                    firebaseRepository.signOut();
                }
            });
        }

        setupClickListeners();
    }

    private void setupClickListeners() {
        // Demo Mode Quick-Fill buttons
        if (AppConfig.DEMO_MODE) {
            binding.cardDemoBanner.setVisibility(View.VISIBLE);

            binding.btnDemoTeacher.setOnClickListener(v -> {
                binding.etEmail.setText(AppConfig.DEMO_TEACHER_EMAIL);
                binding.etPassword.setText(AppConfig.DEMO_TEACHER_PASSWORD);
            });

            binding.btnDemoStudent.setOnClickListener(v -> {
                binding.etEmail.setText(AppConfig.DEMO_STUDENT_EMAIL);
                binding.etPassword.setText(AppConfig.DEMO_STUDENT_PASSWORD);
            });
        } else {
            binding.cardDemoBanner.setVisibility(View.GONE);
        }

        binding.btnLogin.setOnClickListener(v -> attemptLogin());

        binding.tvForgotPassword.setOnClickListener(v -> {
            String email = binding.etEmail.getText().toString().trim();
            if (TextUtils.isEmpty(email)) {
                binding.etEmail.setError("Enter your email to reset password");
                binding.etEmail.requestFocus();
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.etEmail.setError("Enter a valid email address");
                binding.etEmail.requestFocus();
                return;
            }

            if (AppConfig.DEMO_MODE) {
                Toast.makeText(LoginActivity.this,
                        "Demo Mode: Password reset is simulated. Use password123",
                        Toast.LENGTH_LONG).show();
                return;
            }

            binding.progressBar.setVisibility(View.VISIBLE);
            FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        binding.progressBar.setVisibility(View.GONE);
                        if (task.isSuccessful()) {
                            Toast.makeText(LoginActivity.this,
                                    "Password reset email sent. Check your inbox.",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            String errorMsg = task.getException() != null
                                    ? task.getException().getMessage()
                                    : "Failed to send reset email";
                            Toast.makeText(LoginActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                        }
                    });
        });

        binding.tvRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }

    private void attemptLogin() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        // Validate email
        if (TextUtils.isEmpty(email)) {
            binding.etEmail.setError("Email is required");
            binding.etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError("Enter a valid email address");
            binding.etEmail.requestFocus();
            return;
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {
            binding.etPassword.setError("Password is required");
            binding.etPassword.requestFocus();
            return;
        }
        if (password.length() < 6) {
            binding.etPassword.setError("Password must be at least 6 characters");
            binding.etPassword.requestFocus();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnLogin.setEnabled(false);

        firebaseRepository.loginUser(email, password, new FirebaseRepository.AuthCallback() {
            @Override
            public void onSuccess(User user) {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnLogin.setEnabled(true);
                if (user != null) {
                    navigateToDashboard(user.getRole());
                } else {
                    Toast.makeText(LoginActivity.this,
                            "Failed to retrieve user data",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnLogin.setEnabled(true);
                Toast.makeText(LoginActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void navigateToDashboard(String role) {
        Intent intent;
        if ("teacher".equalsIgnoreCase(role)) {
            intent = new Intent(LoginActivity.this, TeacherDashboardActivity.class);
        } else {
            intent = new Intent(LoginActivity.this, StudentDashboardActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
