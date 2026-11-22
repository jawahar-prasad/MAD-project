package com.example.classconnect.ui.classroom;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.classconnect.data.model.Classroom;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityCreateClassroomBinding;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.UUID;

public class CreateClassroomActivity extends AppCompatActivity {

    private ActivityCreateClassroomBinding binding;
    private FirebaseRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateClassroomBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = FirebaseRepository.getInstance();

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Create Classroom");
        }

        binding.btnCreate.setOnClickListener(v -> createClassroom());
    }

    private void createClassroom() {
        String name = binding.etClassroomName.getText().toString().trim();
        String subject = binding.etSubject.getText().toString().trim();
        String section = binding.etSection.getText().toString().trim();
        String room = binding.etRoom.getText().toString().trim();
        String description = binding.etDescription.getText().toString().trim();

        if (name.isEmpty()) {
            binding.etClassroomName.setError("Classroom name is required");
            binding.etClassroomName.requestFocus();
            return;
        }

        if (subject.isEmpty()) {
            binding.etSubject.setError("Subject is required");
            binding.etSubject.requestFocus();
            return;
        }

        if (section.isEmpty()) {
            section = "A";
        }

        String currentUserId = repository.getCurrentUserId();
        if (currentUserId == null) currentUserId = "";
        String classroomId = UUID.randomUUID().toString();
        String code = repository.generateClassroomCode();
        long createdAt = System.currentTimeMillis();

        Classroom classroom = new Classroom(
                classroomId,
                name,
                subject,
                section,
                room,
                description,
                currentUserId,
                code,
                createdAt,
                new ArrayList<>()
        );

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnCreate.setEnabled(false);

        repository.createClassroom(classroom, new FirebaseRepository.DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnCreate.setEnabled(true);
                Toast.makeText(CreateClassroomActivity.this,
                        "Classroom created! Code: " + code, Toast.LENGTH_LONG).show();
                finish();
            }

            @Override
            public void onFailure(Exception e) {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnCreate.setEnabled(true);
                Toast.makeText(CreateClassroomActivity.this,
                        "Failed to create classroom: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
