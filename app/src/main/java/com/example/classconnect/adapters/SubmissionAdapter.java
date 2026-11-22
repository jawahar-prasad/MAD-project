package com.example.classconnect.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.classconnect.data.model.Submission;
import com.example.classconnect.data.model.User;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.databinding.ItemSubmissionBinding;

import java.util.ArrayList;
import java.util.List;

public class SubmissionAdapter extends RecyclerView.Adapter<SubmissionAdapter.ViewHolder> {

    private final List<Submission> submissions;
    private final OnItemClickListener listener;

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
        User student = FirebaseRepository.getInstance().getUserByIdSync(studentId);
        if (student != null) {
            String name = student.getFullName() != null ? student.getFullName() : student.getName();
            holder.binding.tvStudentName.setText(name != null ? name : studentId);
        } else if (studentId != null && studentId.length() > 8) {
            holder.binding.tvStudentName.setText(studentId.substring(0, 8));
        } else {
            holder.binding.tvStudentName.setText(studentId != null ? studentId : "Student");
        }

        holder.binding.tvStatus.setText(submission.getSubmissionStatus());

        if ("graded".equalsIgnoreCase(submission.getSubmissionStatus()) && submission.getMarks() >= 0) {
            holder.binding.tvMarks.setText(String.valueOf(submission.getMarks()));
            holder.binding.tvMarks.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvMarks.setText("-");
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
