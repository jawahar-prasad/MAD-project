package com.example.classconnect.ui.assignment;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityCreateAssignmentBinding;
import com.example.classconnect.utils.Constants;
import com.example.classconnect.utils.DateUtils;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.auth.FirebaseAuth;

import java.util.Calendar;
import java.util.UUID;

public class CreateAssignmentActivity extends AppCompatActivity {

    private ActivityCreateAssignmentBinding binding;
    private String classroomId;
    private long dueDateMillis = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateAssignmentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        classroomId = getIntent().getStringExtra(Constants.EXTRA_CLASSROOM_ID);

        setupToolbar();
        setupListeners();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Create Assignment");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupListeners() {
        binding.etDueDate.setOnClickListener(v -> showDatePicker());
        binding.etDueDate.setFocusable(false);
        binding.etDueDate.setClickable(true);

        binding.btnPublish.setOnClickListener(v -> publishAssignment());
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    // Default to 23:59 on selected date
                    updateDueDateTime(selectedYear, selectedMonth, selectedDay, 23, 59);
                    showTimePicker(selectedYear, selectedMonth, selectedDay);
                }, year, month, day);

        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis());
        datePickerDialog.show();
    }

    private void showTimePicker(int year, int month, int day) {
        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(23)
                .setMinute(59)
                .setTitleText("Select Due Time")
                .build();

        timePicker.addOnPositiveButtonClickListener(v ->
                updateDueDateTime(year, month, day, timePicker.getHour(), timePicker.getMinute()));

        timePicker.show(getSupportFragmentManager(), "DUE_TIME_PICKER");
    }

    private void updateDueDateTime(int year, int month, int day, int hourOfDay, int minute) {
        Calendar selectedCalendar = Calendar.getInstance();
        selectedCalendar.set(year, month, day, hourOfDay, minute, 59);
        dueDateMillis = selectedCalendar.getTimeInMillis();
        binding.etDueDate.setText(DateUtils.formatDateTime(dueDateMillis));
    }

    private void publishAssignment() {
        String title = binding.etTitle.getText().toString().trim();
        String instructions = binding.etInstructions.getText().toString().trim();
        String marksStr = binding.etTotalMarks.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            binding.etTitle.setError("Title is required");
            binding.etTitle.requestFocus();
            return;
        }

        int totalMarks;
        try {
            totalMarks = Integer.parseInt(marksStr);
            if (totalMarks <= 0) {
                binding.etTotalMarks.setError("Marks must be greater than 0");
                binding.etTotalMarks.requestFocus();
                return;
            }
            if (totalMarks > 1000) {
                binding.etTotalMarks.setError("Marks cannot exceed 1000");
                binding.etTotalMarks.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            binding.etTotalMarks.setError("Enter valid marks");
            binding.etTotalMarks.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(instructions)) {
            binding.etInstructions.setError("Instructions are required");
            binding.etInstructions.requestFocus();
            return;
        }

        if (dueDateMillis <= 0) {
            Toast.makeText(this, "Please select a due date", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);

        String currentUid = FirebaseRepository.getInstance().getCurrentUserId();
        if (currentUid == null) currentUid = "";

        Assignment assignment = new Assignment();
        assignment.setId(UUID.randomUUID().toString());
        assignment.setClassroomId(classroomId);
        assignment.setTeacherId(currentUid);
        assignment.setTitle(title);
        assignment.setInstructions(instructions);
        assignment.setTotalMarks(totalMarks);
        assignment.setDueDate(dueDateMillis);
        assignment.setCreatedAt(System.currentTimeMillis());

        FirebaseRepository.getInstance().createAssignment(assignment, new FirebaseRepository.DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                showLoading(false);
                Toast.makeText(CreateAssignmentActivity.this, "Assignment published successfully", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                showLoading(false);
                Toast.makeText(CreateAssignmentActivity.this, "Error: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnPublish.setEnabled(!isLoading);
    }
}
