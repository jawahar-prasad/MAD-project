package com.example.classconnect.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.classconnect.data.model.DirectMessage;
import com.example.classconnect.databinding.ItemChatMessageBinding;
import com.example.classconnect.utils.DateUtils;

import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ViewHolder> {

    private final List<DirectMessage> messages;
    private final String currentUserId;

    public ChatAdapter(List<DirectMessage> messages, String currentUserId) {
        this.messages = messages;
        this.currentUserId = currentUserId != null ? currentUserId : "";
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemChatMessageBinding binding = ItemChatMessageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DirectMessage msg = messages.get(position);
        boolean isSentByMe = currentUserId.equals(msg.getSenderId());
        String formattedTime = DateUtils.formatDateTime(msg.getTimestamp());

        if (isSentByMe) {
            holder.binding.layoutSent.setVisibility(View.VISIBLE);
            holder.binding.layoutReceived.setVisibility(View.GONE);
            holder.binding.tvSentText.setText(msg.getText() != null ? msg.getText() : "");
            holder.binding.tvSentTime.setText(formattedTime);
        } else {
            holder.binding.layoutSent.setVisibility(View.GONE);
            holder.binding.layoutReceived.setVisibility(View.VISIBLE);
            holder.binding.tvSenderName.setText(
                    msg.getSenderName() != null && !msg.getSenderName().isEmpty()
                            ? msg.getSenderName() : "Member");
            holder.binding.tvReceivedText.setText(msg.getText() != null ? msg.getText() : "");
            holder.binding.tvReceivedTime.setText(formattedTime);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public void updateMessages(List<DirectMessage> newList) {
        messages.clear();
        if (newList != null) {
            messages.addAll(newList);
        }
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemChatMessageBinding binding;

        public ViewHolder(@NonNull ItemChatMessageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
