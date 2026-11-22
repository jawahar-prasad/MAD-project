package com.example.classconnect.ui.classroom;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityJoinClassroomBinding;
import com.google.firebase.auth.FirebaseAuth;

public class JoinClassroomActivity extends AppCompatActivity {

    private ActivityJoinClassroomBinding binding;
    private FirebaseRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityJoinClassroomBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = FirebaseRepository.getInstance();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Join Classroom");
        }

        binding.btnJoin.setOnClickListener(v -> joinClassroom());
    }

    private void joinClassroom() {
        String code = binding.etClassroomCode.getText().toString().trim().toUpperCase(java.util.Locale.ROOT);

        if (code.isEmpty()) {
            binding.etClassroomCode.setError("Classroom code is required");
            binding.etClassroomCode.requestFocus();
            return;
        }

        if (code.length() != 6) {
            binding.etClassroomCode.setError("Classroom code must be 6 characters");
            binding.etClassroomCode.requestFocus();
            return;
        }

        String currentUserId = repository.getCurrentUserId();
        if (currentUserId == null) currentUserId = "";

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnJoin.setEnabled(false);

        repository.joinClassroom(code, currentUserId, new FirebaseRepository.DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnJoin.setEnabled(true);
                Toast.makeText(JoinClassroomActivity.this,
                        "Joined classroom!", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onFailure(Exception e) {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnJoin.setEnabled(true);
                Toast.makeText(JoinClassroomActivity.this,
                        "Invalid code or already joined", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
