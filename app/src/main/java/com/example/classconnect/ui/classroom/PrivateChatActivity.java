package com.example.classconnect.ui.classroom;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.classconnect.adapters.ChatAdapter;
import com.example.classconnect.data.model.DirectMessage;
import com.example.classconnect.data.model.User;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityPrivateChatBinding;
import com.example.classconnect.utils.Constants;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PrivateChatActivity extends AppCompatActivity {

    private ActivityPrivateChatBinding binding;
    private FirebaseRepository repository;

    private String threadId;
    private String classroomId;
    private String classroomName;
    private String receiverId;
    private String receiverName;
    private String currentUserId;
    private String currentUserName = "";

    private ChatAdapter chatAdapter;
    private final List<DirectMessage> messageList = new ArrayList<>();
    private ListenerRegistration messageListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPrivateChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = FirebaseRepository.getInstance();
        currentUserId = repository.getCurrentUserId();
        if (currentUserId == null) {
            currentUserId = "";
        }

        threadId = getIntent().getStringExtra(Constants.EXTRA_THREAD_ID);
        classroomId = getIntent().getStringExtra(Constants.EXTRA_CLASSROOM_ID);
        classroomName = getIntent().getStringExtra(Constants.EXTRA_CLASSROOM_NAME);
        receiverId = getIntent().getStringExtra(Constants.EXTRA_RECEIVER_ID);
        receiverName = getIntent().getStringExtra(Constants.EXTRA_RECEIVER_NAME);

        if (threadId == null || threadId.isEmpty() || receiverId == null || receiverId.isEmpty()) {
            Toast.makeText(this, "Invalid conversation parameters", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupToolbar();
        loadReceiverDisplayNameIfNeeded();
        setupRecyclerView();
        loadCurrentUserName();
        setupSendButton();
        startListeningForMessages();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(
                    receiverName != null && !receiverName.isEmpty() ? receiverName : "Private Chat");
            getSupportActionBar().setSubtitle(
                    classroomName != null && !classroomName.isEmpty()
                            ? classroomName + " • Private" : "Private Message");
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadReceiverDisplayNameIfNeeded() {
        String trimmed = receiverName != null ? receiverName.trim() : "";
        boolean needsLookup = trimmed.isEmpty()
                || "Student".equalsIgnoreCase(trimmed)
                || "Teacher".equalsIgnoreCase(trimmed)
                || trimmed.startsWith("Student (");
        if (!needsLookup) {
            return;
        }
        repository.getDisplayProfile(receiverId, new FirebaseRepository.DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed() || user == null) {
                    return;
                }
                String resolved = user.getFullName() != null ? user.getFullName() : user.getName();
                if (resolved != null && !resolved.trim().isEmpty()) {
                    receiverName = resolved.trim();
                    if (getSupportActionBar() != null) {
                        getSupportActionBar().setTitle(receiverName);
                    }
                }
            }
        });
    }

    private void setupRecyclerView() {
        chatAdapter = new ChatAdapter(messageList, currentUserId);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        binding.rvMessages.setLayoutManager(layoutManager);
        binding.rvMessages.setAdapter(chatAdapter);
    }

    private void loadCurrentUserName() {
        User syncUser = repository.getCurrentUserData();
        if (syncUser != null && syncUser.getFullName() != null) {
            currentUserName = syncUser.getFullName();
            return;
        }
        if (!currentUserId.isEmpty()) {
            repository.getUserData(currentUserId, user -> {
                if (user != null) {
                    currentUserName = user.getFullName() != null ? user.getFullName() : user.getName();
                }
            });
        }
    }

    private void setupSendButton() {
        binding.btnSend.setOnClickListener(v -> sendMessage());
    }

    private void sendMessage() {
        String text = binding.etMessage.getText() != null
                ? binding.etMessage.getText().toString().trim() : "";
        if (TextUtils.isEmpty(text)) {
            return;
        }

        if (currentUserId.isEmpty()) {
            Toast.makeText(this, "Please sign in to send messages", Toast.LENGTH_SHORT).show();
            return;
        }

        if (text.length() > 2000) {
            Toast.makeText(this, "Message cannot exceed 2000 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        String safeSenderName = currentUserName != null ? currentUserName.trim() : "";
        if (safeSenderName.length() > 100) {
            safeSenderName = safeSenderName.substring(0, 100);
        }

        binding.btnSend.setEnabled(false);

        DirectMessage msg = new DirectMessage(
                UUID.randomUUID().toString(),
                threadId,
                classroomId,
                currentUserId,
                safeSenderName,
                receiverId,
                text,
                System.currentTimeMillis()
        );

        repository.sendDirectMessage(msg, new FirebaseRepository.DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                binding.btnSend.setEnabled(true);
                binding.etMessage.setText("");
            }

            @Override
            public void onError(String message) {
                binding.btnSend.setEnabled(true);
                Toast.makeText(PrivateChatActivity.this,
                        "Failed to send message: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void startListeningForMessages() {
        binding.progressBar.setVisibility(View.VISIBLE);
        messageListener = repository.listenToDirectMessages(threadId,
                new FirebaseRepository.DataCallback<List<DirectMessage>>() {
                    @Override
                    public void onSuccess(List<DirectMessage> messages) {
                        binding.progressBar.setVisibility(View.GONE);
                        chatAdapter.updateMessages(messages);
                        if (messages == null || messages.isEmpty()) {
                            binding.tvEmptyMessages.setVisibility(View.VISIBLE);
                        } else {
                            binding.tvEmptyMessages.setVisibility(View.GONE);
                            binding.rvMessages.scrollToPosition(messages.size() - 1);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(PrivateChatActivity.this,
                                "Unable to load messages: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (messageListener != null) {
            messageListener.remove();
            messageListener = null;
        }
    }
}
