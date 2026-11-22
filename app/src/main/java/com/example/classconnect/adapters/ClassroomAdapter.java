package com.example.classconnect.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.classconnect.data.model.Classroom;
import com.example.classconnect.databinding.ItemClassroomBinding;

import java.util.List;

public class ClassroomAdapter extends RecyclerView.Adapter<ClassroomAdapter.ViewHolder> {

    private final List<Classroom> classrooms;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Classroom classroom);
    }

    public ClassroomAdapter(List<Classroom> classrooms, OnItemClickListener listener) {
        this.classrooms = classrooms;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemClassroomBinding binding = ItemClassroomBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Classroom classroom = classrooms.get(position);
        holder.binding.tvClassName.setText(classroom.getClassroomName());
        holder.binding.tvSubject.setText(classroom.getSubject());
        holder.binding.tvSection.setText(classroom.getSection());
        holder.itemView.setOnClickListener(v -> listener.onItemClick(classroom));
    }

    @Override
    public int getItemCount() {
        return classrooms.size();
    }

    public void updateList(List<Classroom> newList) {
        classrooms.clear();
        classrooms.addAll(newList);
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemClassroomBinding binding;

        public ViewHolder(@NonNull ItemClassroomBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
