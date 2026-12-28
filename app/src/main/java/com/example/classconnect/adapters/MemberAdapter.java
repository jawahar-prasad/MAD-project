package com.example.classconnect.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.classconnect.R;
import com.example.classconnect.data.model.User;
import com.example.classconnect.databinding.ItemMemberBinding;
import com.example.classconnect.utils.Constants;

import java.util.List;
import java.util.Locale;

public class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.ViewHolder> {

    public interface OnMessageClickListener {
        void onMessageClick(User member);
    }

    private final List<User> members;
    private String currentUserId = "";
    private String currentUserRole = "";
    private OnMessageClickListener messageClickListener;

    public MemberAdapter(List<User> members) {
        this.members = members;
    }

    public MemberAdapter(List<User> members, String currentUserId, String currentUserRole,
                         OnMessageClickListener messageClickListener) {
        this.members = members;
        this.currentUserId = currentUserId != null ? currentUserId : "";
        this.currentUserRole = currentUserRole != null ? currentUserRole : "";
        this.messageClickListener = messageClickListener;
    }

    public void setViewerContext(String currentUserId, String currentUserRole) {
        this.currentUserId = currentUserId != null ? currentUserId : "";
        this.currentUserRole = currentUserRole != null ? currentUserRole : "";
        notifyDataSetChanged();
    }

    public void setOnMessageClickListener(OnMessageClickListener listener) {
        this.messageClickListener = listener;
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
        String role = member.getRole();
        String fullName = member.getFullName() != null ? member.getFullName().trim() : "";
        if (fullName.isEmpty()) {
            fullName = Constants.ROLE_TEACHER.equalsIgnoreCase(role) ? "Teacher" : "Student";
        }
        holder.binding.tvName.setText(fullName);

        String email = member.getEmail() != null ? member.getEmail().trim() : "";
        if (email.isEmpty()) {
            holder.binding.tvEmail.setVisibility(View.GONE);
        } else {
            holder.binding.tvEmail.setVisibility(View.VISIBLE);
            holder.binding.tvEmail.setText(email);
        }

        if (role != null && !role.isEmpty()) {
            String capitalizedRole = role.substring(0, 1).toUpperCase(Locale.ROOT)
                    + role.substring(1).toLowerCase(Locale.ROOT);
            holder.binding.tvRole.setText(capitalizedRole);
            if (Constants.ROLE_TEACHER.equalsIgnoreCase(role)) {
                holder.binding.tvRole.setBackgroundResource(R.drawable.bg_badge_pending);
                holder.binding.tvRole.setTextColor(
                        holder.itemView.getContext().getColor(R.color.status_pending_text));
            } else {
                holder.binding.tvRole.setBackgroundResource(R.drawable.bg_badge_submitted);
                holder.binding.tvRole.setTextColor(
                        holder.itemView.getContext().getColor(R.color.status_submitted_text));
            }
        } else {
            holder.binding.tvRole.setText("");
        }

        boolean isSelf = currentUserId != null && !currentUserId.isEmpty()
                && currentUserId.equals(member.getUserId());
        boolean canMessage = false;
        if (!isSelf && messageClickListener != null) {
            if (Constants.ROLE_STUDENT.equalsIgnoreCase(currentUserRole)
                    && Constants.ROLE_TEACHER.equalsIgnoreCase(role)) {
                canMessage = true;
            } else if (Constants.ROLE_TEACHER.equalsIgnoreCase(currentUserRole)
                    && Constants.ROLE_STUDENT.equalsIgnoreCase(role)) {
                canMessage = true;
            }
        }

        if (canMessage) {
            holder.binding.btnMessage.setVisibility(View.VISIBLE);
            holder.binding.btnMessage.setOnClickListener(v -> messageClickListener.onMessageClick(member));
        } else {
            holder.binding.btnMessage.setVisibility(View.GONE);
            holder.binding.btnMessage.setOnClickListener(null);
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
