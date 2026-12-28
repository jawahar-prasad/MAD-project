package com.example.classconnect.ui.materials;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.classconnect.data.model.LearningMaterial;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ActivityUploadMaterialBinding;
import com.example.classconnect.utils.Constants;

import java.util.Locale;
import java.util.UUID;

public class UploadMaterialActivity extends AppCompatActivity {

    private ActivityUploadMaterialBinding binding;
    private String classroomId;
    private Uri selectedFileUri;

    private final ActivityResultLauncher<Intent> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedFileUri = result.getData().getData();
                    if (selectedFileUri != null) {
                        String fileName = selectedFileUri.getLastPathSegment();
                        binding.tvFileName.setText(fileName != null ? fileName : "File selected");
                        binding.tvFileName.setVisibility(View.VISIBLE);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUploadMaterialBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        classroomId = getIntent().getStringExtra(Constants.EXTRA_CLASSROOM_ID);

        setupToolbar();
        setupListeners();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Upload Material");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupListeners() {
        binding.btnSelectFile.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            filePickerLauncher.launch(Intent.createChooser(intent, "Select File"));
        });

        binding.btnUpload.setOnClickListener(v -> uploadMaterial());
    }

    private void uploadMaterial() {
        String title = binding.etTitle.getText().toString().trim();
        String description = binding.etDescription.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            binding.etTitle.setError("Title is required");
            binding.etTitle.requestFocus();
            return;
        }

        if (selectedFileUri == null) {
            if (com.example.classconnect.utils.AppConfig.DEMO_MODE) {
                selectedFileUri = Uri.parse("file:///mock/lecture_notes_demo.pdf");
                binding.tvFileName.setText("lecture_notes_demo.pdf");
                binding.tvFileName.setVisibility(View.VISIBLE);
            } else {
                Toast.makeText(this, "Please select a file", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        showLoading(true);

        String storagePath = "materials/" + UUID.randomUUID().toString();

        String fileType = resolveFileType(selectedFileUri);

        FirebaseRepository.getInstance().uploadFile(selectedFileUri, storagePath,
                new FirebaseRepository.DataCallback<String>() {
                    @Override
                    public void onSuccess(String downloadUrl) {
                        String currentUid = FirebaseRepository.getInstance().getCurrentUserId();
                        if (currentUid == null) currentUid = "";

                        LearningMaterial material = new LearningMaterial();
                        material.setId(UUID.randomUUID().toString());
                        material.setClassroomId(classroomId);
                        material.setTitle(title);
                        material.setDescription(description);
                        material.setFileUrl(downloadUrl);
                        material.setFileType(fileType);
                        material.setUploadedBy(currentUid);
                        material.setUploadedAt(System.currentTimeMillis());

                        FirebaseRepository.getInstance().uploadMaterial(material,
                                new FirebaseRepository.DataCallback<Void>() {
                                    @Override
                                    public void onSuccess(Void result) {
                                        showLoading(false);
                                        Toast.makeText(UploadMaterialActivity.this,
                                                "Material uploaded successfully", Toast.LENGTH_SHORT).show();
                                        finish();
                                    }

                                    @Override
                                    public void onError(String message) {
                                        showLoading(false);
                                        Toast.makeText(UploadMaterialActivity.this,
                                                "Error saving material: " + message, Toast.LENGTH_SHORT).show();
                                    }
                                });
                    }

                    @Override
                    public void onError(String message) {
                        showLoading(false);
                        Toast.makeText(UploadMaterialActivity.this,
                                "Error uploading file: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private String resolveFileType(Uri uri) {
        if (uri == null) {
            return "FILE";
        }
        String mimeType = null;
        try {
            mimeType = getContentResolver().getType(uri);
        } catch (Exception ignored) {
            // Fall back to path extension below
        }
        if (mimeType != null && !mimeType.trim().isEmpty()) {
            int slash = mimeType.indexOf('/');
            String sub = (slash >= 0 && slash < mimeType.length() - 1)
                    ? mimeType.substring(slash + 1) : mimeType;
            if (sub.contains("pdf")) return "PDF";
            if (sub.contains("word") || sub.contains("msword")) return "DOC";
            if (sub.contains("presentation") || sub.contains("powerpoint")) return "PPT";
            if (sub.contains("sheet") || sub.contains("excel")) return "XLS";
            String clean = sub.toUpperCase(Locale.ROOT);
            return clean.length() > 16 ? clean.substring(0, 16) : clean;
        }
        String segment = uri.getLastPathSegment();
        if (segment != null) {
            int dot = segment.lastIndexOf('.');
            if (dot >= 0 && dot < segment.length() - 1) {
                String ext = segment.substring(dot + 1).toUpperCase(Locale.ROOT);
                return ext.length() > 16 ? ext.substring(0, 16) : ext;
            }
        }
        return "FILE";
    }

    private void showLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnUpload.setEnabled(!isLoading);
        binding.btnSelectFile.setEnabled(!isLoading);
    }
}
