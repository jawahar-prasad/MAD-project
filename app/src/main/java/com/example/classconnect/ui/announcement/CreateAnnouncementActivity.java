package com.example.classconnect.ui.announcement;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.classconnect.data.model.Announcement;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityCreateAnnouncementBinding;
import com.example.classconnect.utils.Constants;
import com.google.firebase.auth.FirebaseAuth;

import java.util.UUID;

public class CreateAnnouncementActivity extends AppCompatActivity {

    private ActivityCreateAnnouncementBinding binding;
    private String classroomId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateAnnouncementBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        classroomId = getIntent().getStringExtra(Constants.EXTRA_CLASSROOM_ID);

        setupToolbar();
        setupListeners();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Create Announcement");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupListeners() {
        binding.btnPost.setOnClickListener(v -> postAnnouncement());
    }

    private void postAnnouncement() {
        String title = binding.etTitle.getText().toString().trim();
        String message = binding.etMessage.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            binding.etTitle.setError("Title is required");
            binding.etTitle.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(message)) {
            binding.etMessage.setError("Message is required");
            binding.etMessage.requestFocus();
            return;
        }

        showLoading(true);

        String currentUid = FirebaseRepository.getInstance().getCurrentUserId();
        if (currentUid == null) currentUid = "";

        Announcement announcement = new Announcement();
        announcement.setId(UUID.randomUUID().toString());
        announcement.setClassroomId(classroomId);
        announcement.setTeacherId(currentUid);
        announcement.setTitle(title);
        announcement.setMessage(message);
        announcement.setCreatedAt(System.currentTimeMillis());

        FirebaseRepository.getInstance().createAnnouncement(announcement,
                new FirebaseRepository.DataCallback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        showLoading(false);
                        Toast.makeText(CreateAnnouncementActivity.this,
                                "Announcement posted successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        showLoading(false);
                        Toast.makeText(CreateAnnouncementActivity.this,
                                "Error: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnPost.setEnabled(!isLoading);
    }
}
