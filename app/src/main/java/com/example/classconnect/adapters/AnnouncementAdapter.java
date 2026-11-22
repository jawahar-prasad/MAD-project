package com.example.classconnect.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.classconnect.data.model.Announcement;
import com.example.classconnect.databinding.ItemAnnouncementBinding;
import com.example.classconnect.utils.DateUtils;

import java.util.List;

public class AnnouncementAdapter extends RecyclerView.Adapter<AnnouncementAdapter.ViewHolder> {

    private final List<Announcement> announcements;

    public AnnouncementAdapter(List<Announcement> announcements) {
        this.announcements = announcements;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAnnouncementBinding binding = ItemAnnouncementBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Announcement announcement = announcements.get(position);
        holder.binding.tvTitle.setText(announcement.getTitle());
        holder.binding.tvMessage.setText(announcement.getMessage());
        holder.binding.tvTimestamp.setText(DateUtils.formatDateTime(announcement.getCreatedAt()));
    }

    @Override
    public int getItemCount() {
        return announcements.size();
    }

    public void updateList(List<Announcement> newList) {
        announcements.clear();
        announcements.addAll(newList);
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemAnnouncementBinding binding;

        public ViewHolder(@NonNull ItemAnnouncementBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
