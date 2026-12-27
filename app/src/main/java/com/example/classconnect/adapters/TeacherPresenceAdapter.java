package com.example.classconnect.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.classconnect.R;
import com.example.classconnect.data.model.TeacherStatusItem;
import com.example.classconnect.databinding.ItemTeacherPresenceBinding;
import com.example.classconnect.utils.DateUtils;

import java.util.List;
import java.util.Objects;

public class TeacherPresenceAdapter extends ListAdapter<TeacherStatusItem, TeacherPresenceAdapter.ViewHolder> {

    private static final Object PAYLOAD_PRESENCE = new Object();
    private long serverNowMs = 0L;

    private static final DiffUtil.ItemCallback<TeacherStatusItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<TeacherStatusItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull TeacherStatusItem oldItem,
                                               @NonNull TeacherStatusItem newItem) {
                    return Objects.equals(oldItem.getTeacherId(), newItem.getTeacherId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull TeacherStatusItem oldItem,
                                                  @NonNull TeacherStatusItem newItem) {
                    return Objects.equals(oldItem, newItem);
                }

                @Nullable
                @Override
                public Object getChangePayload(@NonNull TeacherStatusItem oldItem,
                                               @NonNull TeacherStatusItem newItem) {
                    if (oldItem.hasSameIdentity(newItem)
                            && (oldItem.isOnline() != newItem.isOnline()
                                || oldItem.getLastSeen() != newItem.getLastSeen())) {
                        return PAYLOAD_PRESENCE;
                    }
                    return null;
                }
            };

    public TeacherPresenceAdapter() {
        super(DIFF_CALLBACK);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTeacherPresenceBinding binding = ItemTeacherPresenceBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TeacherStatusItem item = getItem(position);
        bindIdentity(holder, item);
        bindPresence(holder, item);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && payloads.contains(PAYLOAD_PRESENCE)) {
            bindPresence(holder, getItem(position));
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    public void refreshPresenceLabels() {
        refreshPresenceLabels(System.currentTimeMillis());
    }

    public void refreshPresenceLabels(long serverNowMs) {
        this.serverNowMs = serverNowMs;
        int count = getItemCount();
        if (count > 0) {
            notifyItemRangeChanged(0, count, PAYLOAD_PRESENCE);
        }
    }

    public void setServerNowMs(long serverNowMs) {
        this.serverNowMs = serverNowMs;
    }

    @Override
    public void onViewRecycled(@NonNull ViewHolder holder) {
        super.onViewRecycled(holder);
        try {
            Glide.with(holder.binding.ivTeacherAvatar).clear(holder.binding.ivTeacherAvatar);
        } catch (IllegalArgumentException ignored) {
            // Activity context may already be destroyed during teardown
        }
    }

    private void bindIdentity(@NonNull ViewHolder holder, @Nullable TeacherStatusItem item) {
        if (item == null) {
            return;
        }

        String name = item.getFullName();
        if (name != null && !name.trim().isEmpty()) {
            holder.binding.tvTeacherName.setText(name.trim());
        } else {
            holder.binding.tvTeacherName.setText(R.string.teacher_name_fallback);
        }

        String subjects = item.getSubjectSummary();
        if (subjects != null && !subjects.trim().isEmpty()) {
            holder.binding.tvTeacherSubjects.setText(subjects.trim());
            holder.binding.tvTeacherSubjects.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvTeacherSubjects.setText("");
            holder.binding.tvTeacherSubjects.setVisibility(View.GONE);
        }

        String profilePicUrl = item.getProfilePicUrl();
        if (profilePicUrl != null && !profilePicUrl.trim().isEmpty()) {
            try {
                Glide.with(holder.binding.ivTeacherAvatar)
                        .load(profilePicUrl.trim())
                        .circleCrop()
                        .placeholder(R.drawable.ic_person)
                        .error(R.drawable.ic_person)
                        .into(holder.binding.ivTeacherAvatar);
            } catch (IllegalArgumentException ignored) {
                holder.binding.ivTeacherAvatar.setImageResource(R.drawable.ic_person);
            }
        } else {
            try {
                Glide.with(holder.binding.ivTeacherAvatar).clear(holder.binding.ivTeacherAvatar);
            } catch (IllegalArgumentException ignored) {
                // Activity context may already be destroyed during teardown
            }
            holder.binding.ivTeacherAvatar.setImageResource(R.drawable.ic_person);
        }
    }

    private void bindPresence(@NonNull ViewHolder holder, @Nullable TeacherStatusItem item) {
        if (item == null) {
            return;
        }
        Context context = holder.itemView.getContext();
        if (item.isOnline()) {
            holder.binding.viewPresenceDot.setBackgroundResource(R.drawable.bg_presence_dot_online);
            holder.binding.tvStatusBadge.setText(R.string.teacher_status_active);
            holder.binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_graded);
            holder.binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.status_graded_text));
            holder.binding.tvLastSeen.setText(R.string.teacher_available_now);
            holder.binding.tvLastSeen.setTextColor(
                    ContextCompat.getColor(context, R.color.status_graded_text));
        } else {
            holder.binding.viewPresenceDot.setBackgroundResource(R.drawable.bg_presence_dot_offline);
            holder.binding.tvStatusBadge.setText(R.string.teacher_status_offline);
            holder.binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_offline);
            holder.binding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.text_secondary));
            if (item.getLastSeen() > 0L) {
                long effectiveNow = serverNowMs > 0L ? serverNowMs : System.currentTimeMillis();
                holder.binding.tvLastSeen.setText(context.getString(
                        R.string.teacher_last_seen_format,
                        DateUtils.formatLastSeen(item.getLastSeen(), effectiveNow)));
            } else {
                holder.binding.tvLastSeen.setText(R.string.teacher_status_offline_label);
            }
            holder.binding.tvLastSeen.setTextColor(
                    ContextCompat.getColor(context, R.color.text_secondary));
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemTeacherPresenceBinding binding;

        public ViewHolder(@NonNull ItemTeacherPresenceBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
