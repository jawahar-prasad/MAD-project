package com.example.classconnect.ui.assignment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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
        binding.tvDueDate.setText("Due: " + DateUtils.formatDate(assignment.getDueDate()));
        binding.tvTotalMarks.setText("Total Marks: " + assignment.getTotalMarks());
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

                            if (submission.getMarksObtained() >= 0 && submission.getFeedback() != null && !submission.getFeedback().isEmpty()) {
                                binding.tvSubmissionStatus.setText("Status: Graded\nMarks: " +
                                        submission.getMarksObtained() + "/" +
                                        (currentAssignment != null ? currentAssignment.getTotalMarks() : "") +
                                        "\nFeedback: " + submission.getFeedback());
                            } else {
                                binding.tvSubmissionStatus.setText("Status: Submitted");
                            }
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

        new MaterialAlertDialogBuilder(this)
                .setTitle("Submit Assignment")
                .setMessage("Are you sure you want to turn in your work for this assignment?")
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
                        Submission submission = new Submission();
                        submission.setId(UUID.randomUUID().toString());
                        submission.setAssignmentId(assignmentId);
                        submission.setStudentId(currentUid);
                        submission.setAttachmentUrls(new ArrayList<>(Collections.singletonList(downloadUrl)));
                        submission.setSubmittedAt(System.currentTimeMillis());
                        submission.setMarksObtained(-1);
                        submission.setFeedback("");

                        FirebaseRepository.getInstance().submitAssignment(submission,
                                new FirebaseRepository.DataCallback<Void>() {
                                    @Override
                                    public void onSuccess(Void result) {
                                        showLoading(false);
                                        Toast.makeText(AssignmentDetailActivity.this,
                                                "Assignment submitted successfully", Toast.LENGTH_SHORT).show();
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
