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

import com.example.classconnect.adapters.AssignmentAdapter;
import com.example.classconnect.adapters.ClassroomAdapter;
import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.model.Classroom;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityStudentDashboardBinding;
import com.example.classconnect.ui.assignment.AssignmentDetailActivity;
import com.example.classconnect.ui.auth.LoginActivity;
import com.example.classconnect.ui.classroom.ClassroomDetailActivity;
import com.example.classconnect.ui.classroom.JoinClassroomActivity;
import com.example.classconnect.ui.profile.ProfileActivity;
import com.example.classconnect.utils.AppConfig;
import com.example.classconnect.utils.Constants;

import java.util.ArrayList;
import java.util.List;

public class StudentDashboardActivity extends AppCompatActivity {

    private ActivityStudentDashboardBinding binding;
    private FirebaseRepository firebaseRepository;
    private ClassroomAdapter classroomAdapter;
    private List<Classroom> classroomList;
    private AssignmentAdapter upcomingAdapter;
    private List<Assignment> upcomingList;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentDashboardBinding.inflate(getLayoutInflater());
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
            getSupportActionBar().setTitle("Student Dashboard");
            if (AppConfig.DEMO_MODE) {
                getSupportActionBar().setSubtitle("Offline Demo Mode");
            } else {
                getSupportActionBar().setSubtitle("Online • Live Firebase");
            }
        }

        // Set up RecyclerView
        classroomList = new ArrayList<>();
        classroomAdapter = new ClassroomAdapter(classroomList, classroom -> {
            Intent intent = new Intent(StudentDashboardActivity.this, ClassroomDetailActivity.class);
            intent.putExtra(Constants.EXTRA_CLASSROOM_ID, classroom.getClassroomId());
            intent.putExtra(Constants.EXTRA_CLASSROOM_NAME, classroom.getName());
            startActivity(intent);
        });

        binding.rvClassrooms.setLayoutManager(new LinearLayoutManager(this));
        binding.rvClassrooms.setAdapter(classroomAdapter);

        // Set up Upcoming Assignments RecyclerView
        upcomingList = new ArrayList<>();
        upcomingAdapter = new AssignmentAdapter(upcomingList, assignment -> {
            Intent intent = new Intent(StudentDashboardActivity.this, AssignmentDetailActivity.class);
            intent.putExtra(Constants.EXTRA_ASSIGNMENT_ID, assignment.getId());
            intent.putExtra(Constants.EXTRA_CLASSROOM_ID, assignment.getClassroomId());
            startActivity(intent);
        });
        binding.rvUpcoming.setLayoutManager(new LinearLayoutManager(this));
        binding.rvUpcoming.setAdapter(upcomingAdapter);

        // Load user data for welcome message
        loadUserData();

        // FAB click to join classroom
        binding.fabJoinClassroom.setOnClickListener(v -> {
            startActivity(new Intent(StudentDashboardActivity.this, JoinClassroomActivity.class));
        });

        // Quick Profile click in Search Bar
        binding.btnQuickProfile.setOnClickListener(v -> {
            startActivity(new Intent(StudentDashboardActivity.this, ProfileActivity.class));
        });

        // Google Classroom Search Filtering
        binding.etSearchClassrooms.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int count, int after) {
                filterClassrooms(s.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        // Bottom Navigation
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == com.example.classconnect.R.id.nav_classes) {
                binding.nestedScrollView.smoothScrollTo(0, 0);
                return true;
            } else if (itemId == com.example.classconnect.R.id.nav_todo) {
                binding.nestedScrollView.smoothScrollTo(0, binding.layoutUpcomingHeader.getTop());
                return true;
            } else if (itemId == com.example.classconnect.R.id.nav_profile) {
                startActivity(new Intent(StudentDashboardActivity.this, ProfileActivity.class));
                return true;
            }
            return false;
        });
    }

    private void filterClassrooms(String query) {
        if (query == null || query.trim().isEmpty()) {
            classroomAdapter.updateList(classroomList);
            return;
        }
        String lowerQuery = query.toLowerCase().trim();
        List<Classroom> filtered = new ArrayList<>();
        for (Classroom c : classroomList) {
            String name = c.getClassroomName() != null ? c.getClassroomName().toLowerCase() : "";
            String subject = c.getSubject() != null ? c.getSubject().toLowerCase() : "";
            if (name.contains(lowerQuery) || subject.contains(lowerQuery)) {
                filtered.add(c);
            }
        }
        classroomAdapter.updateList(filtered);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding.bottomNavigation != null) {
            binding.bottomNavigation.setSelectedItemId(com.example.classconnect.R.id.nav_classes);
        }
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

        firebaseRepository.getStudentClassrooms(userId, classrooms -> {
            binding.progressBar.setVisibility(View.GONE);

            classroomList.clear();
            if (classrooms != null && !classrooms.isEmpty()) {
                classroomList.addAll(classrooms);
                binding.rvClassrooms.setVisibility(View.VISIBLE);
                binding.tvEmptyState.setVisibility(View.GONE);
            } else {
                binding.rvClassrooms.setVisibility(View.GONE);
                binding.tvEmptyState.setVisibility(View.VISIBLE);
                binding.tvEmptyState.setText("Not enrolled in any classrooms yet. Tap + to join one!");
            }
            classroomAdapter.notifyDataSetChanged();
        });

        firebaseRepository.getUpcomingAssignments(userId, assignments -> {
            upcomingList.clear();
            if (assignments != null && !assignments.isEmpty()) {
                upcomingList.addAll(assignments);
            }
            upcomingAdapter.notifyDataSetChanged();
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
            startActivity(new Intent(StudentDashboardActivity.this, ProfileActivity.class));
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
        Intent intent = new Intent(StudentDashboardActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
