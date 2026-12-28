package com.example.classconnect.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.classconnect.R;
import com.example.classconnect.data.model.Submission;
import com.example.classconnect.data.model.User;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ItemSubmissionBinding;
import com.example.classconnect.utils.Constants;
import com.example.classconnect.utils.DateUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SubmissionAdapter extends RecyclerView.Adapter<SubmissionAdapter.ViewHolder> {

    private final List<Submission> submissions;
    private final Map<String, String> studentNames = new HashMap<>();
    private final OnItemClickListener listener;
    private long assignmentDueDate = 0;

    public interface OnItemClickListener {
        void onItemClick(Submission submission);
    }

    public SubmissionAdapter(OnItemClickListener listener) {
        this(new ArrayList<>(), listener);
    }

    public SubmissionAdapter(List<Submission> submissions, OnItemClickListener listener) {
        this.submissions = submissions != null ? submissions : new ArrayList<>();
        this.listener = listener;
    }

    public void setAssignmentDueDate(long assignmentDueDate) {
        this.assignmentDueDate = assignmentDueDate;
        notifyDataSetChanged();
    }

    public void setStudentNames(Map<String, String> names) {
        studentNames.clear();
        if (names != null) {
            studentNames.putAll(names);
        }
        notifyDataSetChanged();
    }

    public String getStudentDisplayName(String studentId) {
        if (studentId != null && studentNames.containsKey(studentId)) {
            String cached = studentNames.get(studentId);
            if (cached != null && !cached.trim().isEmpty()) {
                return cached.trim();
            }
        }
        User student = FirebaseRepository.getInstance().getUserByIdSync(studentId);
        if (student != null) {
            String name = student.getFullName() != null ? student.getFullName() : student.getName();
            if (name != null && !name.trim().isEmpty()) {
                return name.trim();
            }
        }
        return "Student";
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSubmissionBinding binding = ItemSubmissionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Submission submission = submissions.get(position);

        String studentId = submission.getStudentId();
        holder.binding.tvStudentName.setText(getStudentDisplayName(studentId));

        String rawStatus = submission.getSubmissionStatus();
        boolean isGraded = Constants.STATUS_GRADED.equalsIgnoreCase(rawStatus);
        boolean isLate = Constants.STATUS_TURNED_IN_LATE.equalsIgnoreCase(rawStatus)
                || DateUtils.isLate(submission.getSubmittedAt(), assignmentDueDate);

        String timeLabel = submission.getSubmittedAt() > 0
                ? " • " + DateUtils.formatDateTime(submission.getSubmittedAt())
                : "";

        if (isGraded) {
            holder.binding.tvStatus.setText((isLate ? "GRADED (LATE)" : "GRADED") + timeLabel);
            holder.binding.tvStatus.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.status_graded_text));
        } else if (isLate) {
            holder.binding.tvStatus.setText("TURNED IN LATE" + timeLabel);
            holder.binding.tvStatus.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.error));
        } else {
            holder.binding.tvStatus.setText("SUBMITTED" + timeLabel);
            holder.binding.tvStatus.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.status_submitted_text));
        }

        if (isGraded && submission.getMarks() >= 0) {
            holder.binding.tvMarks.setText(String.valueOf(submission.getMarks()));
            holder.binding.tvMarks.setBackgroundResource(R.drawable.bg_badge_graded);
            holder.binding.tvMarks.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.status_graded_text));
            holder.binding.tvMarks.setVisibility(View.VISIBLE);
        } else if (isLate) {
            holder.binding.tvMarks.setText("LATE");
            holder.binding.tvMarks.setBackgroundResource(R.drawable.bg_badge_error);
            holder.binding.tvMarks.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.error));
            holder.binding.tvMarks.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvMarks.setText("-");
            holder.binding.tvMarks.setBackgroundResource(R.drawable.bg_badge_pending);
            holder.binding.tvMarks.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.status_pending_text));
            holder.binding.tvMarks.setVisibility(View.VISIBLE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(submission);
            }
        });
    }

    @Override
    public int getItemCount() {
        return submissions.size();
    }

    public void setSubmissions(List<Submission> newList) {
        updateList(newList);
    }

    public void updateList(List<Submission> newList) {
        submissions.clear();
        if (newList != null) {
            submissions.addAll(newList);
        }
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemSubmissionBinding binding;

        public ViewHolder(@NonNull ItemSubmissionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
