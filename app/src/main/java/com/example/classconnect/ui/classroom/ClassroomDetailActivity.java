package com.example.classconnect.ui.classroom;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.classconnect.adapters.AnnouncementAdapter;
import com.example.classconnect.adapters.AssignmentAdapter;
import com.example.classconnect.adapters.MaterialAdapter;
import com.example.classconnect.adapters.MemberAdapter;
import com.example.classconnect.data.model.Announcement;
import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.model.Classroom;
import com.example.classconnect.data.model.DirectMessage;
import com.example.classconnect.data.model.LearningMaterial;
import com.example.classconnect.data.model.TeacherProfile;
import com.example.classconnect.data.model.User;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityClassroomDetailBinding;
import com.example.classconnect.ui.announcement.CreateAnnouncementActivity;
import com.example.classconnect.ui.assignment.AssignmentDetailActivity;
import com.example.classconnect.ui.assignment.CreateAssignmentActivity;
import com.example.classconnect.ui.materials.UploadMaterialActivity;
import com.example.classconnect.utils.Constants;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class ClassroomDetailActivity extends AppCompatActivity {

    private ActivityClassroomDetailBinding binding;
    private FirebaseRepository repository;
    private String classroomId;
    private String classroomName;
    private String classroomTeacherId = "";
    private boolean isTeacher = false;
    private boolean isFirstResume = true;

    private AnnouncementAdapter announcementAdapter;
    private AssignmentAdapter assignmentAdapter;
    private MaterialAdapter materialAdapter;
    private MemberAdapter memberAdapter;

    private List<Announcement> announcementList = new ArrayList<>();
    private List<Assignment> assignmentList = new ArrayList<>();
    private List<LearningMaterial> materialList = new ArrayList<>();
    private List<User> memberList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityClassroomDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = FirebaseRepository.getInstance();

        classroomId = getIntent().getStringExtra(Constants.EXTRA_CLASSROOM_ID);
        classroomName = getIntent().getStringExtra(Constants.EXTRA_CLASSROOM_NAME);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(classroomName);
            if (com.example.classconnect.utils.AppConfig.DEMO_MODE) {
                getSupportActionBar().setSubtitle("Offline Demo Mode");
            } else {
                getSupportActionBar().setSubtitle("Online • Live Firebase");
            }
        }

        setupRecyclerViews();
        setupTabs();
        setupFab();

        // GCR announce prompt click
        binding.cardAnnouncePrompt.setOnClickListener(v -> {
            Intent intent = new Intent(ClassroomDetailActivity.this, CreateAnnouncementActivity.class);
            intent.putExtra(Constants.EXTRA_CLASSROOM_ID, classroomId);
            startActivity(intent);
        });

        determineUserRoleAndLoadData();
    }

    private void setupRecyclerViews() {
        announcementAdapter = new AnnouncementAdapter(announcementList);
        binding.rvAnnouncements.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAnnouncements.setAdapter(announcementAdapter);

        assignmentAdapter = new AssignmentAdapter(assignmentList, assignment -> {
            Intent intent = new Intent(ClassroomDetailActivity.this, AssignmentDetailActivity.class);
            intent.putExtra(Constants.EXTRA_ASSIGNMENT_ID, assignment.getId());
            intent.putExtra(Constants.EXTRA_CLASSROOM_ID, classroomId);
            startActivity(intent);
        });
        binding.rvAssignments.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAssignments.setAdapter(assignmentAdapter);

        materialAdapter = new MaterialAdapter(materialList, material -> {
            if (material.getFileUrl() != null && !material.getFileUrl().isEmpty()) {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(material.getFileUrl()));
                startActivity(browserIntent);
            }
        });
        binding.rvMaterials.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMaterials.setAdapter(materialAdapter);

        String currentUserId = repository.getCurrentUserId() != null ? repository.getCurrentUserId() : "";
        memberAdapter = new MemberAdapter(memberList, currentUserId, "", member -> {
            boolean viewerIsTeacher = isTeacher
                    || (classroomTeacherId != null && !classroomTeacherId.isEmpty()
                        && classroomTeacherId.equals(currentUserId));
            String teacherId = (classroomTeacherId != null && !classroomTeacherId.isEmpty())
                    ? classroomTeacherId
                    : (Constants.ROLE_TEACHER.equalsIgnoreCase(member.getRole()) ? member.getUserId() : currentUserId);
            String studentId = viewerIsTeacher ? member.getUserId() : currentUserId;
            String threadId = DirectMessage.buildThreadId(classroomId, studentId, teacherId);

            Intent intent = new Intent(ClassroomDetailActivity.this, PrivateChatActivity.class);
            intent.putExtra(Constants.EXTRA_THREAD_ID, threadId);
            intent.putExtra(Constants.EXTRA_CLASSROOM_ID, classroomId);
            intent.putExtra(Constants.EXTRA_CLASSROOM_NAME, classroomName);
            intent.putExtra(Constants.EXTRA_RECEIVER_ID, member.getUserId());
            intent.putExtra(Constants.EXTRA_RECEIVER_NAME, member.getFullName());
            startActivity(intent);
        });
        binding.rvMembers.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMembers.setAdapter(memberAdapter);
    }

    private void setupTabs() {
        binding.tabLayout.removeAllTabs();
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Stream"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("Classwork"));
        binding.tabLayout.addTab(binding.tabLayout.newTab().setText("People"));

        showStreamSection();

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0:
                        showStreamSection();
                        break;
                    case 1:
                        showClassworkSection();
                        break;
                    case 2:
                        showPeopleSection();
                        break;
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void showStreamSection() {
        binding.streamSection.setVisibility(View.VISIBLE);
        binding.classworkSection.setVisibility(View.GONE);
        binding.peopleSection.setVisibility(View.GONE);
    }

    private void showClassworkSection() {
        binding.streamSection.setVisibility(View.GONE);
        binding.classworkSection.setVisibility(View.VISIBLE);
        binding.peopleSection.setVisibility(View.GONE);
    }

    private void showPeopleSection() {
        binding.streamSection.setVisibility(View.GONE);
        binding.classworkSection.setVisibility(View.GONE);
        binding.peopleSection.setVisibility(View.VISIBLE);
    }

    private void setupFab() {
        binding.fabAction.setOnClickListener(v -> showTeacherOptions());
    }

    private void showTeacherOptions() {
        String[] options = {"Create Assignment", "Upload Material", "Create Announcement"};
        new AlertDialog.Builder(this)
                .setTitle("Choose an action")
                .setItems(options, (dialog, which) -> {
                    Intent intent;
                    switch (which) {
                        case 0:
                            intent = new Intent(ClassroomDetailActivity.this, CreateAssignmentActivity.class);
                            intent.putExtra(Constants.EXTRA_CLASSROOM_ID, classroomId);
                            startActivity(intent);
                            break;
                        case 1:
                            intent = new Intent(ClassroomDetailActivity.this, UploadMaterialActivity.class);
                            intent.putExtra(Constants.EXTRA_CLASSROOM_ID, classroomId);
                            startActivity(intent);
                            break;
                        case 2:
                            intent = new Intent(ClassroomDetailActivity.this, CreateAnnouncementActivity.class);
                            intent.putExtra(Constants.EXTRA_CLASSROOM_ID, classroomId);
                            startActivity(intent);
                            break;
                    }
                })
                .show();
    }

    private void determineUserRoleAndLoadData() {
        final String currentUserId = repository.getCurrentUserId() != null ? repository.getCurrentUserId() : "";

        repository.getClassroom(classroomId, new FirebaseRepository.DataCallback<Classroom>() {
            @Override
            public void onSuccess(Classroom classroom) {
                if (classroom != null) {
                    classroomTeacherId = classroom.getTeacherId() != null ? classroom.getTeacherId() : "";
                    isTeacher = currentUserId.equals(classroomTeacherId);
                    binding.fabAction.setVisibility(isTeacher ? View.VISIBLE : View.GONE);
                    memberAdapter.setViewerContext(
                            currentUserId,
                            isTeacher ? Constants.ROLE_TEACHER : Constants.ROLE_STUDENT);

                    binding.tvBannerClassName.setText(classroom.getClassroomName());
                    String subjectText = (classroom.getSubject() != null ? classroom.getSubject() : "")
                            + (classroom.getSection() != null && !classroom.getSection().isEmpty() ? " • Sec " + classroom.getSection() : "");
                    binding.tvBannerSubject.setText(subjectText);
                    binding.tvBannerClassCode.setText("Class Code: " + classroom.getClassroomCode() + " 📋");

                    binding.tvBannerClassCode.setOnClickListener(v -> {
                        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        android.content.ClipData clip = android.content.ClipData.newPlainText("Class Code", classroom.getClassroomCode());
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(clip);
                            Toast.makeText(ClassroomDetailActivity.this,
                                    "Classroom code copied: " + classroom.getClassroomCode(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
                loadData();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(ClassroomDetailActivity.this,
                        "Failed to load classroom: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                isTeacher = false;
                binding.fabAction.setVisibility(View.GONE);
                memberAdapter.setViewerContext(currentUserId, Constants.ROLE_STUDENT);
                loadData();
            }
        });
    }

    private void loadData() {
        loadAnnouncements();
        loadAssignments();
        loadMaterials();
        loadMembers();
    }

    private void loadAnnouncements() {
        repository.getAnnouncements(classroomId, new FirebaseRepository.DataCallback<List<Announcement>>() {
            @Override
            public void onSuccess(List<Announcement> announcements) {
                announcementList.clear();
                announcementList.addAll(announcements);
                announcementAdapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(ClassroomDetailActivity.this,
                        "Failed to load announcements", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadAssignments() {
        repository.getAssignments(classroomId, new FirebaseRepository.DataCallback<List<Assignment>>() {
            @Override
            public void onSuccess(List<Assignment> assignments) {
                assignmentList.clear();
                assignmentList.addAll(assignments);
                assignmentAdapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(ClassroomDetailActivity.this,
                        "Failed to load assignments", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadMaterials() {
        repository.getMaterials(classroomId, new FirebaseRepository.DataCallback<List<LearningMaterial>>() {
            @Override
            public void onSuccess(List<LearningMaterial> materials) {
                materialList.clear();
                materialList.addAll(materials);
                materialAdapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(ClassroomDetailActivity.this,
                        "Failed to load materials", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadMembers() {
        repository.getClassroomMembers(classroomId, new FirebaseRepository.DataCallback<List<User>>() {
            @Override
            public void onSuccess(List<User> students) {
                List<User> combined = new ArrayList<>();
                if (students != null) {
                    combined.addAll(students);
                }

                if (classroomTeacherId != null && !classroomTeacherId.isEmpty()) {
                    String currentUid = repository.getCurrentUserId();
                    if (classroomTeacherId.equals(currentUid)) {
                        repository.getUserProfile(classroomTeacherId, new FirebaseRepository.DataCallback<User>() {
                            @Override
                            public void onSuccess(User teacher) {
                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }
                                updateMemberListWithTeacher(teacher, combined);
                            }

                            @Override
                            public void onError(String message) {
                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }
                                updateMemberListWithTeacher(null, combined);
                            }
                        });
                    } else {
                        repository.getTeacherProfiles(
                                Collections.singletonList(classroomTeacherId),
                                new FirebaseRepository.DataCallback<Map<String, TeacherProfile>>() {
                                    @Override
                                    public void onSuccess(Map<String, TeacherProfile> profiles) {
                                        if (isFinishing() || isDestroyed()) {
                                            return;
                                        }
                                        TeacherProfile profile = profiles != null
                                                ? profiles.get(classroomTeacherId)
                                                : null;
                                        User teacher;
                                        if (profile != null) {
                                            String name = profile.getFullName() != null
                                                    && !profile.getFullName().trim().isEmpty()
                                                    ? profile.getFullName().trim()
                                                    : "Teacher";
                                            teacher = new User(
                                                    classroomTeacherId,
                                                    name,
                                                    "",
                                                    Constants.ROLE_TEACHER,
                                                    profile.getProfilePicUrl() != null ? profile.getProfilePicUrl() : "",
                                                    profile.getUpdatedAt());
                                        } else {
                                            // Keep teacher row visible for private chat even if teacher_profiles isn't synced yet.
                                            teacher = new User(
                                                    classroomTeacherId,
                                                    "Teacher",
                                                    "",
                                                    Constants.ROLE_TEACHER,
                                                    "",
                                                    0L);
                                        }
                                        updateMemberListWithTeacher(teacher, combined);
                                    }

                                    @Override
                                    public void onError(String message) {
                                        if (isFinishing() || isDestroyed()) {
                                            return;
                                        }
                                        User fallbackTeacher = new User(
                                                classroomTeacherId,
                                                "Teacher",
                                                "",
                                                Constants.ROLE_TEACHER,
                                                "",
                                                0L);
                                        updateMemberListWithTeacher(fallbackTeacher, combined);
                                    }
                                });
                    }
                } else {
                    updateMemberListWithTeacher(null, combined);
                }
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(ClassroomDetailActivity.this,
                        "Failed to load members", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateMemberListWithTeacher(User teacher, List<User> students) {
        memberList.clear();
        if (teacher != null) {
            memberList.add(teacher);
        }
        String teacherUid = teacher != null ? teacher.getUserId() : "";
        for (User u : students) {
            if (u != null && !teacherUid.equals(u.getUserId())) {
                memberList.add(u);
            }
        }
        memberAdapter.notifyDataSetChanged();
        binding.tvNoMembers.setVisibility(memberList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFirstResume) {
            isFirstResume = false;
            return;
        }
        if (classroomId != null) {
            loadData();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
