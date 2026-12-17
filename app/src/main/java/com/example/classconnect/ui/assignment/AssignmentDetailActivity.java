package com.example.classconnect.ui.assignment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.classconnect.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.core.content.ContextCompat;
import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.model.Submission;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityAssignmentDetailBinding;
import com.example.classconnect.ui.submission.SubmissionListActivity;
import com.example.classconnect.utils.Constants;
import com.example.classconnect.utils.DateUtils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.UUID;

public class AssignmentDetailActivity extends AppCompatActivity {

    private ActivityAssignmentDetailBinding binding;
    private String assignmentId;
    private String classroomId;
    private String currentUid;
    private Assignment currentAssignment;
    private Uri selectedFileUri;

    private final ActivityResultLauncher<Intent> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedFileUri = result.getData().getData();
                    if (selectedFileUri != null) {
                        String fileName = selectedFileUri.getLastPathSegment();
                        binding.tvSelectedFile.setText(fileName != null ? fileName : "File selected");
                        binding.tvSelectedFile.setVisibility(View.VISIBLE);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAssignmentDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        assignmentId = getIntent().getStringExtra(Constants.EXTRA_ASSIGNMENT_ID);
        classroomId = getIntent().getStringExtra(Constants.EXTRA_CLASSROOM_ID);
        currentUid = FirebaseRepository.getInstance().getCurrentUserId();
        if (currentUid == null) currentUid = "";

        setupToolbar();
        loadAssignment();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Assignment Details");
            if (com.example.classconnect.utils.AppConfig.DEMO_MODE) {
                getSupportActionBar().setSubtitle("Offline Demo Mode");
            } else {
                getSupportActionBar().setSubtitle("Online • Live Firebase");
            }
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadAssignment() {
        showLoading(true);

        FirebaseRepository.getInstance().getAssignmentById(assignmentId, new FirebaseRepository.DataCallback<Assignment>() {
            @Override
            public void onSuccess(Assignment assignment) {
                showLoading(false);
                currentAssignment = assignment;
                if (currentAssignment != null) {
                    displayAssignment(currentAssignment);
                    setupRoleBasedUI(currentAssignment);
                } else {
                    Toast.makeText(AssignmentDetailActivity.this, "Assignment not found", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onError(String message) {
                showLoading(false);
                Toast.makeText(AssignmentDetailActivity.this, "Error loading assignment: " + message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void displayAssignment(Assignment assignment) {
        binding.tvTitle.setText(assignment.getTitle());
        binding.tvInstructions.setText(assignment.getInstructions());

        long dueDate = assignment.getDueDate();
        String formattedDue = DateUtils.formatDateTime(dueDate);
        if (DateUtils.isOverdue(dueDate)) {
            binding.tvDueDate.setText("Due: " + formattedDue + " (Past Due)");
            binding.tvDueDate.setTextColor(ContextCompat.getColor(this, R.color.error));
        } else {
            binding.tvDueDate.setText("Due: " + formattedDue);
            binding.tvDueDate.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
        binding.tvTotalMarks.setText(assignment.getTotalMarks() + " pts");
    }

    private void setupRoleBasedUI(Assignment assignment) {
        boolean isTeacher = currentUid.equals(assignment.getTeacherId());

        if (isTeacher) {
            binding.teacherSection.setVisibility(View.VISIBLE);
            binding.studentSection.setVisibility(View.GONE);

            binding.btnViewSubmissions.setOnClickListener(v -> {
                Intent intent = new Intent(this, SubmissionListActivity.class);
                intent.putExtra(Constants.EXTRA_ASSIGNMENT_ID, assignmentId);
                startActivity(intent);
            });
        } else {
            binding.teacherSection.setVisibility(View.GONE);
            binding.studentSection.setVisibility(View.VISIBLE);

            setupStudentSection();
        }
    }

    private void setupStudentSection() {
        binding.btnUpload.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            filePickerLauncher.launch(Intent.createChooser(intent, "Select File"));
        });

        binding.btnSubmit.setOnClickListener(v -> submitAssignment());

        checkExistingSubmission();
    }

    private void checkExistingSubmission() {
        FirebaseRepository.getInstance().getSubmission(assignmentId, currentUid,
                new FirebaseRepository.DataCallback<Submission>() {
                    @Override
                    public void onSuccess(Submission submission) {
                        if (submission != null) {
                            binding.btnUpload.setVisibility(View.GONE);
                            binding.btnSubmit.setVisibility(View.GONE);
                            binding.tvSelectedFile.setVisibility(View.GONE);
                            binding.tvSubmissionStatus.setVisibility(View.VISIBLE);
                            binding.tvSubmissionBadge.setVisibility(View.VISIBLE);

                            long dueDate = currentAssignment != null ? currentAssignment.getDueDate() : 0;
                            boolean isLate = Constants.STATUS_TURNED_IN_LATE.equalsIgnoreCase(submission.getSubmissionStatus())
                                    || DateUtils.isLate(submission.getSubmittedAt(), dueDate);
                            boolean isGraded = Constants.STATUS_GRADED.equalsIgnoreCase(submission.getSubmissionStatus())
                                    || submission.getMarksObtained() >= 0;

                            String submittedTimeText = submission.getSubmittedAt() > 0
                                    ? "\nSubmitted: " + DateUtils.formatDateTime(submission.getSubmittedAt())
                                    : "";

                            if (isGraded && submission.getMarksObtained() >= 0) {
                                binding.tvSubmissionBadge.setText(isLate ? "Graded (Late)" : "Graded");
                                binding.tvSubmissionBadge.setBackgroundResource(R.drawable.bg_badge_graded);
                                binding.tvSubmissionBadge.setTextColor(
                                        ContextCompat.getColor(AssignmentDetailActivity.this, R.color.status_graded_text));

                                StringBuilder statusMsg = new StringBuilder();
                                statusMsg.append("Marks: ").append(submission.getMarksObtained())
                                        .append("/").append(currentAssignment != null ? currentAssignment.getTotalMarks() : "")
                                        .append(submittedTimeText);
                                if (submission.getFeedback() != null && !submission.getFeedback().isEmpty()) {
                                    statusMsg.append("\nFeedback: ").append(submission.getFeedback());
                                }
                                binding.tvSubmissionStatus.setText(statusMsg.toString());
                            } else if (isLate) {
                                binding.tvSubmissionBadge.setText("Turned In Late");
                                binding.tvSubmissionBadge.setBackgroundResource(R.drawable.bg_badge_error);
                                binding.tvSubmissionBadge.setTextColor(
                                        ContextCompat.getColor(AssignmentDetailActivity.this, R.color.error));
                                binding.tvSubmissionStatus.setText("Your assignment was turned in after the due time." + submittedTimeText);
                            } else {
                                binding.tvSubmissionBadge.setText("Submitted");
                                binding.tvSubmissionBadge.setBackgroundResource(R.drawable.bg_badge_submitted);
                                binding.tvSubmissionBadge.setTextColor(
                                        ContextCompat.getColor(AssignmentDetailActivity.this, R.color.status_submitted_text));
                                binding.tvSubmissionStatus.setText("Your assignment has been turned in on time." + submittedTimeText);
                            }
                        } else if (currentAssignment != null && DateUtils.isOverdue(currentAssignment.getDueDate())) {
                            binding.tvSubmissionBadge.setVisibility(View.VISIBLE);
                            binding.tvSubmissionBadge.setText("Missing • Past Due");
                            binding.tvSubmissionBadge.setBackgroundResource(R.drawable.bg_badge_error);
                            binding.tvSubmissionBadge.setTextColor(
                                    ContextCompat.getColor(AssignmentDetailActivity.this, R.color.error));
                            binding.tvSubmissionStatus.setText("Due date has passed. You can still turn in your work (will be marked as late).");
                        } else {
                            binding.tvSubmissionBadge.setVisibility(View.VISIBLE);
                            binding.tvSubmissionBadge.setText("Assigned");
                            binding.tvSubmissionBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                            binding.tvSubmissionBadge.setTextColor(
                                    ContextCompat.getColor(AssignmentDetailActivity.this, R.color.status_pending_text));
                            binding.tvSubmissionStatus.setText("Not submitted yet");
                        }
                    }

                    @Override
                    public void onError(String message) {
                        // No existing submission, student can submit
                    }
                });
    }

    private void submitAssignment() {
        if (selectedFileUri == null) {
            if (com.example.classconnect.utils.AppConfig.DEMO_MODE) {
                selectedFileUri = Uri.parse("file:///mock/student_submission.pdf");
                binding.tvSelectedFile.setText("student_submission.pdf");
                binding.tvSelectedFile.setVisibility(View.VISIBLE);
            } else {
                Toast.makeText(this, "Please select a file first", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        boolean isLate = currentAssignment != null
                && currentAssignment.getDueDate() > 0
                && System.currentTimeMillis() > currentAssignment.getDueDate();
        String dialogMessage = isLate
                ? "The due date & time has passed. Your submission will be marked as Turned In Late. Continue?"
                : "Are you sure you want to turn in your work for this assignment?";

        new MaterialAlertDialogBuilder(this)
                .setTitle(isLate ? "Late Submission" : "Submit Assignment")
                .setMessage(dialogMessage)
                .setPositiveButton("Turn In", (dialog, which) -> executeSubmission())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void executeSubmission() {
        showLoading(true);
        binding.btnSubmit.setEnabled(false);
        binding.btnUpload.setEnabled(false);

        String filePath = "submissions/" + assignmentId + "/" + currentUid + "/" + UUID.randomUUID().toString();

        FirebaseRepository.getInstance().uploadFile(selectedFileUri, filePath,
                new FirebaseRepository.DataCallback<String>() {
                    @Override
                    public void onSuccess(String downloadUrl) {
                        long now = System.currentTimeMillis();
                        boolean isLate = currentAssignment != null
                                && currentAssignment.getDueDate() > 0
                                && now > currentAssignment.getDueDate();

                        Submission submission = new Submission();
                        submission.setId(UUID.randomUUID().toString());
                        submission.setAssignmentId(assignmentId);
                        submission.setStudentId(currentUid);
                        submission.setAttachmentUrls(new ArrayList<>(Collections.singletonList(downloadUrl)));
                        submission.setSubmittedAt(now);
                        submission.setSubmissionStatus(isLate
                                ? Constants.STATUS_TURNED_IN_LATE
                                : Constants.STATUS_SUBMITTED);
                        submission.setMarksObtained(-1);
                        submission.setFeedback("");

                        FirebaseRepository.getInstance().submitAssignment(submission,
                                new FirebaseRepository.DataCallback<Void>() {
                                    @Override
                                    public void onSuccess(Void result) {
                                        showLoading(false);
                                        Toast.makeText(AssignmentDetailActivity.this,
                                                isLate ? "Assignment turned in late" : "Assignment submitted successfully",
                                                Toast.LENGTH_SHORT).show();
                                        checkExistingSubmission();
                                    }

                                    @Override
                                    public void onError(String message) {
                                        showLoading(false);
                                        binding.btnSubmit.setEnabled(true);
                                        binding.btnUpload.setEnabled(true);
                                        Toast.makeText(AssignmentDetailActivity.this,
                                                "Error submitting: " + message, Toast.LENGTH_SHORT).show();
                                    }
                                });
                    }

                    @Override
                    public void onError(String message) {
                        showLoading(false);
                        binding.btnSubmit.setEnabled(true);
                        binding.btnUpload.setEnabled(true);
                        Toast.makeText(AssignmentDetailActivity.this,
                                "Error uploading file: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
    }
}
