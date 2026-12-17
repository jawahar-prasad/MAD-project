package com.example.classconnect.ui.submission;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.classconnect.adapters.SubmissionAdapter;
import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.model.Submission;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivitySubmissionListBinding;
import com.example.classconnect.utils.Constants;

import java.util.List;

public class SubmissionListActivity extends AppCompatActivity {

    private ActivitySubmissionListBinding binding;
    private String assignmentId;
    private SubmissionAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySubmissionListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        assignmentId = getIntent().getStringExtra(Constants.EXTRA_ASSIGNMENT_ID);

        setupToolbar();
        setupRecyclerView();
        loadSubmissions();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Submissions");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupRecyclerView() {
        adapter = new SubmissionAdapter(submission -> {
            Intent intent = new Intent(this, GradeSubmissionActivity.class);
            intent.putExtra(Constants.EXTRA_SUBMISSION_ID, submission.getId());
            intent.putExtra(Constants.EXTRA_STUDENT_ID, submission.getStudentId());
            startActivity(intent);
        });

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerView.setAdapter(adapter);
    }

    private void loadSubmissions() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.tvEmpty.setVisibility(View.GONE);

        FirebaseRepository.getInstance().getAssignmentById(assignmentId,
                new FirebaseRepository.DataCallback<Assignment>() {
                    @Override
                    public void onSuccess(Assignment assignment) {
                        if (assignment != null) {
                            adapter.setAssignmentDueDate(assignment.getDueDate());
                        }
                    }

                    @Override
                    public void onError(String message) {
                        // Continue displaying submissions even if assignment metadata fails
                    }
                });

        FirebaseRepository.getInstance().getSubmissions(assignmentId,
                new FirebaseRepository.DataCallback<List<Submission>>() {
                    @Override
                    public void onSuccess(List<Submission> submissions) {
                        binding.progressBar.setVisibility(View.GONE);

                        if (submissions == null || submissions.isEmpty()) {
                            binding.tvEmpty.setVisibility(View.VISIBLE);
                            binding.tvEmpty.setText("No submissions yet");
                            binding.recyclerView.setVisibility(View.GONE);
                        } else {
                            binding.tvEmpty.setVisibility(View.GONE);
                            binding.recyclerView.setVisibility(View.VISIBLE);
                            adapter.setSubmissions(submissions);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(SubmissionListActivity.this,
                                "Error loading submissions: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSubmissions();
    }
}
