package com.example.classconnect.ui.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;

import com.example.classconnect.R;
import com.example.classconnect.adapters.AssignmentAdapter;
import com.example.classconnect.adapters.ClassroomAdapter;
import com.example.classconnect.adapters.TeacherPresenceAdapter;
import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.model.Classroom;
import com.example.classconnect.data.model.TeacherPresence;
import com.example.classconnect.data.model.TeacherProfile;
import com.example.classconnect.data.model.TeacherStatusItem;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityStudentDashboardBinding;
import com.example.classconnect.ui.assignment.AssignmentDetailActivity;
import com.example.classconnect.ui.auth.LoginActivity;
import com.example.classconnect.ui.classroom.ClassroomDetailActivity;
import com.example.classconnect.ui.classroom.JoinClassroomActivity;
import com.example.classconnect.ui.profile.ProfileActivity;
import com.example.classconnect.utils.AppConfig;
import com.example.classconnect.utils.Constants;
import com.example.classconnect.utils.TeacherPresenceManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StudentDashboardActivity extends AppCompatActivity {

    private static final long RELATIVE_TIME_REFRESH_MS = 60_000L;

    private ActivityStudentDashboardBinding binding;
    private FirebaseRepository firebaseRepository;
    private ClassroomAdapter classroomAdapter;
    private List<Classroom> classroomList;
    private AssignmentAdapter upcomingAdapter;
    private List<Assignment> upcomingList;
    private TeacherPresenceAdapter teacherPresenceAdapter;
    private final Map<String, ListenerRegistration> presenceListeners = new HashMap<>();
    private final Map<String, TeacherProfile> teacherProfileCache = new HashMap<>();
    private final Map<String, TeacherPresence> latestPresenceMap = new HashMap<>();
    private final Map<String, String> teacherSubjectSummaryMap = new LinkedHashMap<>();
    private final List<String> currentTeacherIds = new ArrayList<>();
    private boolean isActivityStarted = false;
    private boolean teachersExpanded = true;
    private boolean isLoggingOut = false;
    private final Handler relativeTimeHandler = new Handler(Looper.getMainLooper());
    private final Runnable relativeTimeTickRunnable = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed() || !isActivityStarted || currentTeacherIds.isEmpty()) {
                return;
            }
            renderTeacherPresenceList(true);
            relativeTimeHandler.postDelayed(this, RELATIVE_TIME_REFRESH_MS);
        }
    };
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

        // Set up Teacher Presence RecyclerView
        teacherPresenceAdapter = new TeacherPresenceAdapter();
        binding.rvTeachers.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvTeachers.setAdapter(teacherPresenceAdapter);
        binding.layoutTeachersHeader.setOnClickListener(v -> toggleTeachersSection());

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
        String lowerQuery = query.toLowerCase(Locale.ROOT).trim();
        List<Classroom> filtered = new ArrayList<>();
        for (Classroom c : classroomList) {
            String name = c.getClassroomName() != null ? c.getClassroomName().toLowerCase(Locale.ROOT) : "";
            String subject = c.getSubject() != null ? c.getSubject().toLowerCase(Locale.ROOT) : "";
            if (name.contains(lowerQuery) || subject.contains(lowerQuery)) {
                filtered.add(c);
            }
        }
        classroomAdapter.updateList(filtered);
    }

    @Override
    protected void onStart() {
        super.onStart();
        isActivityStarted = true;
        if (!currentTeacherIds.isEmpty()) {
            attachPresenceListeners();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (userId == null || isFinishing() || isDestroyed()) {
            return;
        }
        if (binding.bottomNavigation != null) {
            binding.bottomNavigation.setSelectedItemId(com.example.classconnect.R.id.nav_classes);
        }
        loadClassrooms();
    }

    @Override
    protected void onStop() {
        isActivityStarted = false;
        detachPresenceListeners();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        detachPresenceListeners();
        if (binding != null && binding.ivTeachersChevron != null) {
            binding.ivTeachersChevron.animate().cancel();
        }
        super.onDestroy();
    }

    private void loadUserData() {
        if (userId == null) {
            return;
        }
        firebaseRepository.getUserData(userId, user -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (user != null) {
                String welcomeMessage = "Welcome, " + user.getFullName() + "!";
                binding.tvWelcome.setText(welcomeMessage);
            }
        });
    }

    private void loadClassrooms() {
        binding.progressBar.setVisibility(View.VISIBLE);

        firebaseRepository.getStudentClassrooms(userId, classrooms -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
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
            syncTeachersFromClassrooms(classrooms);
        });

        firebaseRepository.getUpcomingAssignments(userId, assignments -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            upcomingList.clear();
            if (assignments != null && !assignments.isEmpty()) {
                upcomingList.addAll(assignments);
            }
            upcomingAdapter.notifyDataSetChanged();
        });
    }

    private void toggleTeachersSection() {
        teachersExpanded = !teachersExpanded;
        binding.rvTeachers.setVisibility(teachersExpanded ? View.VISIBLE : View.GONE);
        binding.ivTeachersChevron.animate()
                .rotation(teachersExpanded ? 0f : 180f)
                .setDuration(180L)
                .start();
    }

    private void syncTeachersFromClassrooms(List<Classroom> classrooms) {
        Map<String, LinkedHashSet<String>> groupedSubjects = new LinkedHashMap<>();
        if (classrooms != null) {
            for (Classroom classroom : classrooms) {
                if (classroom == null) {
                    continue;
                }
                String teacherId = classroom.getTeacherId();
                if (teacherId == null || teacherId.trim().isEmpty()) {
                    continue;
                }
                String normalizedTeacherId = teacherId.trim();
                LinkedHashSet<String> subjects = groupedSubjects.computeIfAbsent(
                        normalizedTeacherId, k -> new LinkedHashSet<>());
                String subject = classroom.getSubject();
                if (subject != null && !subject.trim().isEmpty()) {
                    subjects.add(subject.trim());
                } else {
                    String className = classroom.getClassroomName();
                    if (className != null && !className.trim().isEmpty()) {
                        subjects.add(className.trim());
                    }
                }
            }
        }

        currentTeacherIds.clear();
        currentTeacherIds.addAll(groupedSubjects.keySet());

        teacherSubjectSummaryMap.clear();
        for (Map.Entry<String, LinkedHashSet<String>> entry : groupedSubjects.entrySet()) {
            teacherSubjectSummaryMap.put(entry.getKey(), joinWithBullet(entry.getValue()));
        }

        latestPresenceMap.keySet().retainAll(currentTeacherIds);
        teacherProfileCache.keySet().retainAll(currentTeacherIds);

        if (currentTeacherIds.isEmpty()) {
            detachPresenceListeners();
            binding.layoutTeachersSection.setVisibility(View.GONE);
            teacherPresenceAdapter.submitList(Collections.emptyList());
            return;
        }

        binding.layoutTeachersSection.setVisibility(View.VISIBLE);
        renderTeacherPresenceList(false);

        if (isActivityStarted) {
            syncPresenceListenersDiff();
        }

        List<String> requestedIds = new ArrayList<>(currentTeacherIds);
        firebaseRepository.getTeacherProfiles(requestedIds, profiles -> {
            if (isFinishing() || isDestroyed() || profiles == null || profiles.isEmpty()) {
                return;
            }
            boolean overlapsCurrent = false;
            for (Map.Entry<String, TeacherProfile> entry : profiles.entrySet()) {
                if (currentTeacherIds.contains(entry.getKey()) && entry.getValue() != null) {
                    teacherProfileCache.put(entry.getKey(), entry.getValue());
                    overlapsCurrent = true;
                }
            }
            if (overlapsCurrent) {
                renderTeacherPresenceList(false);
                if (isActivityStarted && presenceListeners.isEmpty()) {
                    syncPresenceListenersDiff();
                }
            }
        });
    }

    private void attachPresenceListeners() {
        detachPresenceListeners();
        syncPresenceListenersDiff();
    }

    private void syncPresenceListenersDiff() {
        java.util.Iterator<Map.Entry<String, ListenerRegistration>> it = presenceListeners.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, ListenerRegistration> entry = it.next();
            if (!currentTeacherIds.contains(entry.getKey())) {
                ListenerRegistration oldReg = entry.getValue();
                if (oldReg != null) {
                    try {
                        oldReg.remove();
                    } catch (Exception ignored) {
                        // Best-effort listener cleanup during diff
                    }
                }
                it.remove();
            }
        }

        for (String teacherId : currentTeacherIds) {
            if (presenceListeners.containsKey(teacherId)) {
                continue;
            }
            ListenerRegistration registration = firebaseRepository.observeTeacherPresence(
                    teacherId,
                    presence -> {
                        if (isFinishing() || isDestroyed() || !isActivityStarted
                                || !currentTeacherIds.contains(teacherId)) {
                            return;
                        }
                        if (presence != null) {
                            latestPresenceMap.put(teacherId, presence);
                        } else {
                            latestPresenceMap.remove(teacherId);
                        }
                        renderTeacherPresenceList(false);
                    });
            if (registration != null) {
                presenceListeners.put(teacherId, registration);
            }
        }
        relativeTimeHandler.removeCallbacks(relativeTimeTickRunnable);
        if (!currentTeacherIds.isEmpty()) {
            relativeTimeHandler.postDelayed(relativeTimeTickRunnable, RELATIVE_TIME_REFRESH_MS);
        }
    }

    private void detachPresenceListeners() {
        relativeTimeHandler.removeCallbacks(relativeTimeTickRunnable);
        for (ListenerRegistration registration : presenceListeners.values()) {
            if (registration != null) {
                try {
                    registration.remove();
                } catch (Exception ignored) {
                    // Best-effort listener cleanup during lifecycle transitions
                }
            }
        }
        presenceListeners.clear();
    }

    private void renderTeacherPresenceList(boolean forceRefreshRelativeLabels) {
        long serverNow = firebaseRepository.getEstimatedServerNowMs();
        List<TeacherStatusItem> onlineItems = new ArrayList<>();
        List<TeacherStatusItem> offlineItems = new ArrayList<>();

        for (String teacherId : currentTeacherIds) {
            TeacherProfile profile = teacherProfileCache.get(teacherId);
            String name = (profile != null
                    && profile.getFullName() != null
                    && !profile.getFullName().trim().isEmpty())
                    ? profile.getFullName()
                    : getString(R.string.teacher_name_fallback);
            String pic = profile != null ? profile.getProfilePicUrl() : "";
            String subjects = teacherSubjectSummaryMap.get(teacherId);
            TeacherPresence presence = latestPresenceMap.get(teacherId);
            boolean effectiveOnline = presence != null
                    && TeacherPresenceManager.isEffectivelyOnline(
                            presence.isOnline(), presence.getLastSeen(), serverNow);
            long lastSeen = presence != null ? presence.getLastSeen() : 0L;

            TeacherStatusItem item = new TeacherStatusItem(
                    teacherId, name, pic, subjects, effectiveOnline, lastSeen);
            if (effectiveOnline) {
                onlineItems.add(item);
            } else {
                offlineItems.add(item);
            }
        }

        int onlineCount = onlineItems.size();
        java.util.Comparator<TeacherStatusItem> byNameAsc = (a, b) -> {
            String na = a.getFullName() != null ? a.getFullName() : "";
            String nb = b.getFullName() != null ? b.getFullName() : "";
            int cmp = na.compareToIgnoreCase(nb);
            return cmp != 0 ? cmp : String.valueOf(a.getTeacherId()).compareTo(String.valueOf(b.getTeacherId()));
        };
        onlineItems.sort(byNameAsc);
        offlineItems.sort(byNameAsc);

        List<TeacherStatusItem> sortedItems = new ArrayList<>(onlineCount + offlineItems.size());
        sortedItems.addAll(onlineItems);
        sortedItems.addAll(offlineItems);

        teacherPresenceAdapter.setServerNowMs(serverNow);

        if (onlineCount > 0) {
            binding.tvTeachersOnlineSummary.setText(
                    getString(R.string.teachers_online_count, onlineCount));
            binding.tvTeachersOnlineSummary.setBackgroundResource(R.drawable.bg_badge_graded);
            binding.tvTeachersOnlineSummary.setTextColor(
                    ContextCompat.getColor(this, R.color.status_graded_text));
        } else {
            binding.tvTeachersOnlineSummary.setText(R.string.teachers_all_offline);
            binding.tvTeachersOnlineSummary.setBackgroundResource(R.drawable.bg_badge_offline);
            binding.tvTeachersOnlineSummary.setTextColor(
                    ContextCompat.getColor(this, R.color.text_secondary));
        }

        if (forceRefreshRelativeLabels && teachersExpanded) {
            teacherPresenceAdapter.submitList(sortedItems, () -> {
                if (!isFinishing() && !isDestroyed() && isActivityStarted && teachersExpanded) {
                    teacherPresenceAdapter.refreshPresenceLabels(firebaseRepository.getEstimatedServerNowMs());
                }
            });
        } else {
            teacherPresenceAdapter.submitList(sortedItems);
        }
    }

    private String joinWithBullet(LinkedHashSet<String> values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (builder.length() > 0) {
                builder.append(" • ");
            }
            builder.append(value);
        }
        return builder.toString();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuItem profileItem = menu.add(0, 2, 0, "Profile");
        profileItem.setIcon(android.R.drawable.ic_menu_myplaces);
        profileItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);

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
                        if (isLoggingOut) {
                            return;
                        }
                        isLoggingOut = true;
                        detachPresenceListeners();
                        firebaseRepository.signOut(() -> {
                            if (!isFinishing() && !isDestroyed()) {
                                navigateToLogin();
                            }
                        });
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
