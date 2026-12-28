package com.example.classconnect.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.classconnect.data.model.LearningMaterial;
import com.example.classconnect.databinding.ItemMaterialBinding;

import java.util.List;
import java.util.Locale;

public class MaterialAdapter extends RecyclerView.Adapter<MaterialAdapter.ViewHolder> {

    private final List<LearningMaterial> materials;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(LearningMaterial material);
    }

    public MaterialAdapter(List<LearningMaterial> materials, OnItemClickListener listener) {
        this.materials = materials;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMaterialBinding binding = ItemMaterialBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LearningMaterial material = materials.get(position);
        holder.binding.tvTitle.setText(material.getTitle() != null ? material.getTitle() : "");
        String description = material.getDescription() != null ? material.getDescription().trim() : "";
        if (description.isEmpty()) {
            holder.binding.tvDescription.setVisibility(View.GONE);
        } else {
            holder.binding.tvDescription.setVisibility(View.VISIBLE);
            holder.binding.tvDescription.setText(description);
        }
        String fileType = material.getFileType() != null ? material.getFileType().trim() : "";
        holder.binding.tvFileType.setText(
                fileType.isEmpty() ? "FILE" : fileType.toUpperCase(Locale.ROOT));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(material));
    }

    @Override
    public int getItemCount() {
        return materials.size();
    }

    public void updateList(List<LearningMaterial> newList) {
        materials.clear();
        materials.addAll(newList);
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemMaterialBinding binding;

        public ViewHolder(@NonNull ItemMaterialBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
