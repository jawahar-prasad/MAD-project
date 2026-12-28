package com.example.classconnect.ui.submission;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.model.Submission;
import com.example.classconnect.data.model.User;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityGradeSubmissionBinding;
import com.example.classconnect.utils.Constants;
import com.example.classconnect.utils.DateUtils;

import java.util.List;

public class GradeSubmissionActivity extends AppCompatActivity {

    private ActivityGradeSubmissionBinding binding;
    private String submissionId;
    private String studentId;
    private Submission currentSubmission;
    private Assignment currentAssignment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityGradeSubmissionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        submissionId = getIntent().getStringExtra(Constants.EXTRA_SUBMISSION_ID);
        studentId = getIntent().getStringExtra(Constants.EXTRA_STUDENT_ID);

        setupToolbar();
        loadStudentInfo();
        loadSubmission();
        setupListeners();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Grade Submission");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadStudentInfo() {
        String passedName = getIntent().getStringExtra(Constants.EXTRA_RECEIVER_NAME);
        String fallbackName = (passedName != null && !passedName.trim().isEmpty())
                ? passedName.trim() : "Student";
        binding.tvStudentName.setText(fallbackName);

        FirebaseRepository.getInstance().getDisplayProfile(studentId, new FirebaseRepository.DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (user != null) {
                    String name = user.getFullName() != null ? user.getFullName() : user.getName();
                    if (name != null && !name.trim().isEmpty()) {
                        binding.tvStudentName.setText(name.trim());
                    }
                }
            }

            @Override
            public void onError(String message) {
                // Keep passedName / "Student" fallback
            }
        });
    }

    private void loadSubmission() {
        binding.progressBar.setVisibility(View.VISIBLE);

        FirebaseRepository.getInstance().getSubmissionById(submissionId, new FirebaseRepository.DataCallback<Submission>() {
            @Override
            public void onSuccess(Submission submission) {
                binding.progressBar.setVisibility(View.GONE);
                currentSubmission = submission;
                if (currentSubmission != null) {
                    binding.tvSubmissionTime.setText("Submitted: " +
                            DateUtils.formatDateTime(currentSubmission.getSubmittedAt()));

                    if (currentSubmission.getMarksObtained() >= 0) {
                        binding.etMarks.setText(String.valueOf(currentSubmission.getMarksObtained()));
                    }
                    if (currentSubmission.getFeedback() != null && !currentSubmission.getFeedback().isEmpty()) {
                        binding.etFeedback.setText(currentSubmission.getFeedback());
                    }

                    if (currentSubmission.getAssignmentId() != null) {
                        FirebaseRepository.getInstance().getAssignmentById(currentSubmission.getAssignmentId(),
                                new FirebaseRepository.DataCallback<Assignment>() {
                                    @Override
                                    public void onSuccess(Assignment assignment) {
                                        currentAssignment = assignment;
                                        if (assignment != null && binding.tilMarks != null) {
                                            binding.tilMarks.setHint("Marks (Max: " + assignment.getTotalMarks() + ")");
                                        }
                                    }
                                });
                    }
                } else {
                    Toast.makeText(GradeSubmissionActivity.this, "Submission not found", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onError(String message) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(GradeSubmissionActivity.this, "Error loading submission: " + message,
                        Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void setupListeners() {
        binding.btnViewFile.setOnClickListener(v -> {
            if (currentSubmission != null) {
                List<String> urls = currentSubmission.getAttachmentUrls();
                if (urls != null && !urls.isEmpty()) {
                    String fileUrl = urls.get(0);
                    if (com.example.classconnect.utils.AppConfig.DEMO_MODE) {
                        Toast.makeText(this, "Demo File Attached:\n" + fileUrl, Toast.LENGTH_LONG).show();
                    } else {
                        try {
                            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(fileUrl));
                            startActivity(browserIntent);
                        } catch (Exception e) {
                            Toast.makeText(this, "Cannot open URL: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                } else {
                    Toast.makeText(this, "No file attached", Toast.LENGTH_SHORT).show();
                }
            }
        });

        binding.btnReturn.setOnClickListener(v -> gradeSubmission());
    }

    private void gradeSubmission() {
        String marksStr = binding.etMarks.getText().toString().trim();
        String feedback = binding.etFeedback.getText().toString().trim();

        if (TextUtils.isEmpty(marksStr)) {
            binding.etMarks.setError("Marks are required");
            binding.etMarks.requestFocus();
            return;
        }

        int marks;
        try {
            marks = Integer.parseInt(marksStr);
        } catch (NumberFormatException e) {
            binding.etMarks.setError("Enter valid marks");
            binding.etMarks.requestFocus();
            return;
        }

        if (marks < 0) {
            binding.etMarks.setError("Marks cannot be negative");
            binding.etMarks.requestFocus();
            return;
        }

        int maxMarks = (currentAssignment != null && currentAssignment.getTotalMarks() > 0)
                ? currentAssignment.getTotalMarks() : 100;

        if (marks > maxMarks) {
            binding.etMarks.setError("Marks cannot exceed maximum (" + maxMarks + ")");
            binding.etMarks.requestFocus();
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Return Grade")
                .setMessage("Are you sure you want to return grade " + marks + "/" + maxMarks + " to the student?")
                .setPositiveButton("Return", (dialog, which) -> executeGrading(marks, feedback))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void executeGrading(int marks, String feedback) {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnReturn.setEnabled(false);

        FirebaseRepository.getInstance().gradeSubmission(submissionId, marks, feedback,
                new FirebaseRepository.DataCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(GradeSubmissionActivity.this,
                                "Grade returned successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnReturn.setEnabled(true);
                        Toast.makeText(GradeSubmissionActivity.this,
                                "Error: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
