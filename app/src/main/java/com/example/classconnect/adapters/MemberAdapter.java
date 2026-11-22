package com.example.classconnect.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.classconnect.data.model.User;
import com.example.classconnect.databinding.ItemMemberBinding;

import java.util.List;

public class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.ViewHolder> {

    private final List<User> members;

    public MemberAdapter(List<User> members) {
        this.members = members;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMemberBinding binding = ItemMemberBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User member = members.get(position);
        holder.binding.tvName.setText(member.getFullName());
        holder.binding.tvEmail.setText(member.getEmail());

        String role = member.getRole();
        if (role != null && !role.isEmpty()) {
            String capitalizedRole = role.substring(0, 1).toUpperCase() + role.substring(1).toLowerCase();
            holder.binding.tvRole.setText(capitalizedRole);
        } else {
            holder.binding.tvRole.setText("");
        }
    }

    @Override
    public int getItemCount() {
        return members.size();
    }

    public void updateList(List<User> newList) {
        members.clear();
        members.addAll(newList);
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemMemberBinding binding;

        public ViewHolder(@NonNull ItemMemberBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
