package com.example.classconnect.ui.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.example.classconnect.adapters.ClassroomAdapter;
import com.example.classconnect.data.model.Classroom;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityTeacherDashboardBinding;
import com.example.classconnect.ui.auth.LoginActivity;
import com.example.classconnect.ui.classroom.ClassroomDetailActivity;
import com.example.classconnect.ui.classroom.CreateClassroomActivity;
import com.example.classconnect.ui.profile.ProfileActivity;
import com.example.classconnect.utils.AppConfig;
import com.example.classconnect.utils.Constants;

import java.util.ArrayList;
import java.util.List;

public class TeacherDashboardActivity extends AppCompatActivity {

    private ActivityTeacherDashboardBinding binding;
    private FirebaseRepository firebaseRepository;
    private ClassroomAdapter classroomAdapter;
    private List<Classroom> classroomList;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTeacherDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        firebaseRepository = FirebaseRepository.getInstance();

        // Check login session
        if (!firebaseRepository.isUserLoggedIn()) {
            navigateToLogin();
            return;
        }
        userId = firebaseRepository.getCurrentUserId();

        // Set up toolbar
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Teacher Dashboard");
            if (AppConfig.DEMO_MODE) {
                getSupportActionBar().setSubtitle("Offline Demo Mode");
            }
        }

        // Set up RecyclerView
        classroomList = new ArrayList<>();
        classroomAdapter = new ClassroomAdapter(classroomList, classroom -> {
            Intent intent = new Intent(TeacherDashboardActivity.this, ClassroomDetailActivity.class);
            intent.putExtra(Constants.EXTRA_CLASSROOM_ID, classroom.getClassroomId());
            intent.putExtra(Constants.EXTRA_CLASSROOM_NAME, classroom.getName());
            startActivity(intent);
        });

        binding.rvClassrooms.setLayoutManager(new LinearLayoutManager(this));
        binding.rvClassrooms.setAdapter(classroomAdapter);

        // Load user data for welcome message
        loadUserData();

        // FAB click to create classroom
        binding.fabCreateClassroom.setOnClickListener(v -> {
            startActivity(new Intent(TeacherDashboardActivity.this, CreateClassroomActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadClassrooms();
    }

    private void loadUserData() {
        firebaseRepository.getUserData(userId, user -> {
            if (user != null) {
                String welcomeMessage = "Welcome, " + user.getFullName() + "!";
                binding.tvWelcome.setText(welcomeMessage);
            }
        });
    }

    private void loadClassrooms() {
        binding.progressBar.setVisibility(View.VISIBLE);

        firebaseRepository.getTeacherClassrooms(userId, classrooms -> {
            binding.progressBar.setVisibility(View.GONE);

            classroomList.clear();
            if (classrooms != null && !classrooms.isEmpty()) {
                classroomList.addAll(classrooms);
                binding.rvClassrooms.setVisibility(View.VISIBLE);
                binding.tvEmptyState.setVisibility(View.GONE);
            } else {
                binding.rvClassrooms.setVisibility(View.GONE);
                binding.tvEmptyState.setVisibility(View.VISIBLE);
                binding.tvEmptyState.setText("No classrooms yet. Tap + to create one!");
            }
            classroomAdapter.notifyDataSetChanged();
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuItem profileItem = menu.add(0, 2, 0, "Profile");
        profileItem.setIcon(android.R.drawable.ic_menu_myplaces);
        profileItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);

        if (AppConfig.DEMO_MODE) {
            menu.add(0, 3, 1, "Reset Demo Data");
        }
        menu.add(0, 1, 2, "Logout");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to log out of ClassConnect?")
                    .setPositiveButton("Logout", (dialog, which) -> {
                        firebaseRepository.signOut();
                        navigateToLogin();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        } else if (item.getItemId() == 2) {
            startActivity(new Intent(TeacherDashboardActivity.this, ProfileActivity.class));
            return true;
        } else if (item.getItemId() == 3) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Reset Demo Data")
                    .setMessage("Restore all sample classrooms, assignments, and demo accounts to default?")
                    .setPositiveButton("Reset", (dialog, which) -> {
                        firebaseRepository.resetDemoData();
                        Toast.makeText(this, "Demo data reset to default!", Toast.LENGTH_SHORT).show();
                        loadClassrooms();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void navigateToLogin() {
        Intent intent = new Intent(TeacherDashboardActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
