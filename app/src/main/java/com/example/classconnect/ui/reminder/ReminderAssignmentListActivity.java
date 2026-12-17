package com.example.classconnect.ui.reminder;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.classconnect.R;
import com.example.classconnect.adapters.AssignmentAdapter;
import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.model.Classroom;
import com.example.classconnect.data.model.Reminder;
import com.example.classconnect.data.model.User;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityReminderAssignmentListBinding;
import com.example.classconnect.utils.AppConfig;
import com.example.classconnect.utils.Constants;
import com.example.classconnect.utils.DateUtils;
import com.example.classconnect.worker.ReminderWorker;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Displays all assignments across a student's enrolled classrooms and lets the student
 * pick a future date and time to schedule an email + local notification reminder.
 */
public class ReminderAssignmentListActivity extends AppCompatActivity {

    private ActivityReminderAssignmentListBinding binding;
    private FirebaseRepository repo;
    private AssignmentAdapter assignmentAdapter;
    private final List<Assignment> assignmentList = new ArrayList<>();
    private final Map<String, String> classroomNamesById = new HashMap<>();

    private String currentUid = "";
    private String studentEmail = "";
    private String studentName = "";
    private boolean isSaving = false;

    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReminderAssignmentListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repo = FirebaseRepository.getInstance();
        if (!repo.isUserLoggedIn()) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentUid = repo.getCurrentUserId();
        if (currentUid == null || currentUid.trim().isEmpty()) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (!granted) {
                        Toast.makeText(this, R.string.reminder_permission_denied,
                                Toast.LENGTH_LONG).show();
                    }
                });

        setupToolbar();
        setupRecyclerView();
        loadStudentAndAssignments();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.reminders_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v ->
                getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupRecyclerView() {
        assignmentAdapter = new AssignmentAdapter(assignmentList, this::openDatePicker);
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerView.setAdapter(assignmentAdapter);
    }

    private void loadStudentAndAssignments() {
        showLoading(true);
        repo.getUserProfile(currentUid, new FirebaseRepository.DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (user == null || !Constants.ROLE_STUDENT.equalsIgnoreCase(user.getRole())) {
                    showLoading(false);
                    finish();
                    return;
                }

                studentEmail = user.getEmail() != null ? user.getEmail().trim() : "";
                if (studentEmail.isEmpty() && !AppConfig.DEMO_MODE) {
                    FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
                    if (fbUser != null && fbUser.getEmail() != null) {
                        studentEmail = fbUser.getEmail().trim();
                    }
                }
                String fullName = user.getFullName() != null ? user.getFullName() : user.getName();
                studentName = (fullName != null && !fullName.trim().isEmpty())
                        ? fullName.trim() : "Student";

                loadClassroomNames();
                loadAllEnrolledAssignments();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                showLoading(false);
                Toast.makeText(ReminderAssignmentListActivity.this,
                        message != null ? message : "Failed to load user profile",
                        Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void loadClassroomNames() {
        repo.getStudentClassroomsWithCallback(currentUid,
                new FirebaseRepository.DataCallback<List<Classroom>>() {
                    @Override
                    public void onSuccess(List<Classroom> classrooms) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        classroomNamesById.clear();
                        if (classrooms != null) {
                            for (Classroom classroom : classrooms) {
                                if (classroom != null && classroom.getClassroomId() != null) {
                                    String name = classroom.getClassroomName() != null
                                            ? classroom.getClassroomName()
                                            : classroom.getName();
                                    classroomNamesById.put(classroom.getClassroomId(),
                                            name != null ? name : "");
                                }
                            }
                        }
                    }

                    @Override
                    public void onError(String message) {
                        // Classroom names enrich reminder metadata; assignment listing continues
                    }
                });
    }

    private void loadAllEnrolledAssignments() {
        repo.getAllAssignmentsForStudent(currentUid,
                new FirebaseRepository.DataCallback<List<Assignment>>() {
                    @Override
                    public void onSuccess(List<Assignment> assignments) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        showLoading(false);
                        List<Assignment> safeList = assignments != null ? assignments : new ArrayList<>();
                        assignmentAdapter.updateList(safeList);
                        boolean empty = safeList.isEmpty();
                        binding.recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
                        binding.layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        showLoading(false);
                        Toast.makeText(ReminderAssignmentListActivity.this,
                                message != null ? message : "Failed to load assignments",
                                Toast.LENGTH_SHORT).show();
                        boolean empty = assignmentList.isEmpty();
                        binding.recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
                        binding.layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                    }
                });
    }

    private void openDatePicker(Assignment assignment) {
        if (isSaving || assignment == null) {
            return;
        }
        Calendar now = Calendar.getInstance();
        int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH);
        int day = now.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) ->
                        openTimePicker(assignment, selectedYear, selectedMonth, selectedDay),
                year,
                month,
                day
        );
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000L);
        datePickerDialog.show();
    }

    private void openTimePicker(Assignment assignment, int year, int month, int day) {
        Calendar defaultTime = Calendar.getInstance();
        defaultTime.add(Calendar.HOUR_OF_DAY, 1);

        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(defaultTime.get(Calendar.HOUR_OF_DAY))
                .setMinute(defaultTime.get(Calendar.MINUTE))
                .setTitleText(getString(R.string.reminder_select_time_title))
                .setPositiveButtonText(getString(R.string.reminder_done_button))
                .build();

        timePicker.addOnPositiveButtonClickListener(v -> {
            Calendar chosen = Calendar.getInstance();
            chosen.set(year, month, day, timePicker.getHour(), timePicker.getMinute(), 0);
            chosen.set(Calendar.MILLISECOND, 0);

            long reminderTime = chosen.getTimeInMillis();
            if (reminderTime <= System.currentTimeMillis()) {
                Toast.makeText(this, R.string.reminder_error_past_time, Toast.LENGTH_SHORT).show();
                return;
            }
            saveAndScheduleReminder(assignment, reminderTime);
        });

        timePicker.show(getSupportFragmentManager(), "REMINDER_TIME_PICKER");
    }

    private void saveAndScheduleReminder(Assignment assignment, long reminderTime) {
        if (studentEmail == null || studentEmail.trim().isEmpty()) {
            Toast.makeText(this, "Account email is required to schedule email reminders",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        isSaving = true;
        showLoading(true);

        String assignmentId = assignment.getAssignmentId() != null
                ? assignment.getAssignmentId()
                : assignment.getId();
        String classroomId = assignment.getClassroomId() != null ? assignment.getClassroomId() : "";
        String classroomName = classroomNamesById.get(classroomId);
        if (classroomName == null) {
            classroomName = "";
        }
        String assignmentTitle = assignment.getTitle() != null ? assignment.getTitle() : "";

        Reminder reminder = new Reminder();
        reminder.setReminderId(UUID.randomUUID().toString());
        reminder.setStudentId(currentUid);
        reminder.setStudentEmail(studentEmail);
        reminder.setStudentName(studentName);
        reminder.setAssignmentId(assignmentId != null ? assignmentId : "");
        reminder.setAssignmentTitle(assignmentTitle);
        reminder.setClassroomId(classroomId);
        reminder.setClassroomName(classroomName);
        reminder.setDueDate(assignment.getDueDate());
        reminder.setReminderTime(reminderTime);
        reminder.setStatus(Constants.REMINDER_STATUS_PENDING);
        reminder.setCreatedAt(System.currentTimeMillis());
        reminder.setSentAt(0L);

        repo.scheduleAssignmentReminder(reminder, new FirebaseRepository.DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                isSaving = false;
                showLoading(false);

                ReminderWorker.enqueue(ReminderAssignmentListActivity.this, reminder);
                Toast.makeText(
                        ReminderAssignmentListActivity.this,
                        getString(R.string.reminder_scheduled_success,
                                DateUtils.formatDateTime(reminderTime)),
                        Toast.LENGTH_LONG
                ).show();

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && ContextCompat.checkSelfPermission(
                                ReminderAssignmentListActivity.this,
                                Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                isSaving = false;
                showLoading(false);
                Toast.makeText(ReminderAssignmentListActivity.this,
                        message != null ? message : "Failed to schedule reminder",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
