package com.example.classconnect.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.databinding.ItemAssignmentBinding;
import com.example.classconnect.utils.DateUtils;

import java.util.List;

public class AssignmentAdapter extends RecyclerView.Adapter<AssignmentAdapter.ViewHolder> {

    private final List<Assignment> assignments;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Assignment assignment);
    }

    public AssignmentAdapter(List<Assignment> assignments, OnItemClickListener listener) {
        this.assignments = assignments;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAssignmentBinding binding = ItemAssignmentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Assignment assignment = assignments.get(position);
        holder.binding.tvTitle.setText(assignment.getTitle());
        holder.binding.tvDueDate.setText(DateUtils.formatDate(assignment.getDueDate()));
        holder.binding.tvMarks.setText(assignment.getTotalMarks() + " marks");
        holder.itemView.setOnClickListener(v -> listener.onItemClick(assignment));
    }

    @Override
    public int getItemCount() {
        return assignments.size();
    }

    public void updateList(List<Assignment> newList) {
        assignments.clear();
        assignments.addAll(newList);
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemAssignmentBinding binding;

        public ViewHolder(@NonNull ItemAssignmentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
