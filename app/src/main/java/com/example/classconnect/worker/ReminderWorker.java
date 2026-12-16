package com.example.classconnect.worker;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.classconnect.R;
import com.example.classconnect.data.model.Reminder;
import com.example.classconnect.data.repository.FirebaseRepository;
import com.example.classconnect.ui.assignment.AssignmentDetailActivity;
import com.example.classconnect.ui.auth.LoginActivity;
import com.example.classconnect.utils.Constants;
import com.example.classconnect.utils.DateUtils;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * WorkManager worker that posts a local fallback notification when a student's
 * scheduled assignment reminder time is reached.
 */
public class ReminderWorker extends Worker {

    public static final String KEY_REMINDER_ID = "reminder_id";
    public static final String KEY_ASSIGNMENT_ID = "assignment_id";
    public static final String KEY_CLASSROOM_ID = "classroom_id";
    public static final String KEY_ASSIGNMENT_TITLE = "assignment_title";
    public static final String KEY_CLASSROOM_NAME = "classroom_name";
    public static final String KEY_DUE_DATE = "due_date";

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    /**
     * Enqueues a unique OneTimeWorkRequest delayed until the reminder's scheduled timestamp.
     */
    public static void enqueue(@NonNull Context context, @NonNull Reminder reminder) {
        long delayMillis = Math.max(1000L, reminder.getReminderTime() - System.currentTimeMillis());
        String safeId = (reminder.getReminderId() != null && !reminder.getReminderId().trim().isEmpty())
                ? reminder.getReminderId().trim()
                : UUID.randomUUID().toString();

        Data inputData = new Data.Builder()
                .putString(KEY_REMINDER_ID, safeId)
                .putString(KEY_ASSIGNMENT_ID, safeString(reminder.getAssignmentId()))
                .putString(KEY_CLASSROOM_ID, safeString(reminder.getClassroomId()))
                .putString(KEY_ASSIGNMENT_TITLE, safeString(reminder.getAssignmentTitle()))
                .putString(KEY_CLASSROOM_NAME, safeString(reminder.getClassroomName()))
                .putLong(KEY_DUE_DATE, reminder.getDueDate())
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(inputData)
                .build();

        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork("assignment_reminder_" + safeId, ExistingWorkPolicy.REPLACE, request);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        Data input = getInputData();

        String reminderId = input.getString(KEY_REMINDER_ID);
        String assignmentId = input.getString(KEY_ASSIGNMENT_ID);
        String classroomId = input.getString(KEY_CLASSROOM_ID);
        String assignmentTitle = input.getString(KEY_ASSIGNMENT_TITLE);
        String classroomName = input.getString(KEY_CLASSROOM_NAME);
        long dueDate = input.getLong(KEY_DUE_DATE, 0L);

        String channelId = ctx.getString(R.string.reminder_channel_id);
        createNotificationChannel(ctx, channelId);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return Result.success();
        }

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(ctx);
        if (!notificationManager.areNotificationsEnabled()) {
            return Result.success();
        }

        Intent targetIntent;
        if (FirebaseRepository.getInstance().isUserLoggedIn()
                && assignmentId != null && !assignmentId.trim().isEmpty()) {
            targetIntent = new Intent(ctx, AssignmentDetailActivity.class);
            targetIntent.putExtra(Constants.EXTRA_ASSIGNMENT_ID, assignmentId);
            if (classroomId != null && !classroomId.trim().isEmpty()) {
                targetIntent.putExtra(Constants.EXTRA_CLASSROOM_ID, classroomId);
            }
            targetIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        } else {
            targetIntent = new Intent(ctx, LoginActivity.class);
            targetIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        }

        int notificationId = (reminderId != null && !reminderId.isEmpty())
                ? reminderId.hashCode()
                : (assignmentId != null ? assignmentId.hashCode() : (int) System.currentTimeMillis());

        PendingIntent pendingIntent = PendingIntent.getActivity(
                ctx,
                notificationId,
                targetIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String safeTitle = (assignmentTitle != null && !assignmentTitle.trim().isEmpty())
                ? assignmentTitle.trim()
                : "Upcoming Assignment";
        String formattedDue = DateUtils.formatDateTime(dueDate);
        String body = (classroomName != null && !classroomName.trim().isEmpty())
                ? classroomName.trim() + " • Due: " + formattedDue
                : "Due: " + formattedDue;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(ctx, channelId)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle("Assignment Reminder: " + safeTitle)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        try {
            notificationManager.notify(notificationId, builder.build());
        } catch (SecurityException ignored) {
            // Permission may have been revoked between check and notify
        }

        return Result.success();
    }

    private void createNotificationChannel(@NonNull Context ctx, @NonNull String channelId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    ctx.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(ctx.getString(R.string.reminder_channel_desc));
            NotificationManager notificationManager = ctx.getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private static String safeString(String value) {
        return value != null ? value : "";
    }
}
