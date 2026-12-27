package com.example.classconnect.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {

    private DateUtils() {
        // Prevent instantiation
    }

    /**
     * Formats a timestamp to "MMM dd, yyyy" format.
     *
     * @param timestamp the time in milliseconds since epoch
     * @return formatted date string, e.g. "Nov 22, 2026", or "No due date" if timestamp <= 0
     */
    public static String formatDate(long timestamp) {
        if (timestamp <= 0) {
            return "No due date";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    /**
     * Formats a timestamp to "MMM dd, yyyy 'at' hh:mm a" format.
     *
     * @param timestamp the time in milliseconds since epoch
     * @return formatted date-time string, e.g. "Nov 22, 2026 at 11:59 PM", or "No due date" if timestamp <= 0
     */
    public static String formatDateTime(long timestamp) {
        if (timestamp <= 0) {
            return "No due date";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    /**
     * Checks if the given due timestamp is in the past (overdue).
     *
     * @param timestamp the time in milliseconds since epoch
     * @return true if timestamp > 0 and is before the current time
     */
    public static boolean isOverdue(long timestamp) {
        return timestamp > 0 && timestamp < System.currentTimeMillis();
    }

    /**
     * Checks whether a submission timestamp is past the assignment due timestamp.
     *
     * @param submittedAt submission epoch timestamp in milliseconds
     * @param dueDate     assignment due epoch timestamp in milliseconds
     * @return true if dueDate > 0 and submittedAt > dueDate
     */
    public static boolean isLate(long submittedAt, long dueDate) {
        return dueDate > 0 && submittedAt > dueDate;
    }

    /**
     * Formats a last-seen timestamp relative to the current wall clock time.
     *
     * @param timestamp the last-seen time in milliseconds since epoch
     * @return relative last-seen label, or "Offline" if timestamp <= 0
     */
    public static String formatLastSeen(long timestamp) {
        return formatLastSeen(timestamp, System.currentTimeMillis());
    }

    /**
     * Formats a last-seen timestamp relative to an explicit reference time.
     *
     * @param timestamp the last-seen time in milliseconds since epoch
     * @param nowMs     reference current time in milliseconds since epoch
     * @return relative last-seen label across Offline, Just now, Xm ago, Xh ago,
     *         Yesterday, and older date buckets
     */
    public static String formatLastSeen(long timestamp, long nowMs) {
        if (timestamp <= 0) {
            return "Offline";
        }
        long diffMs = nowMs - timestamp;
        if (diffMs < 60_000L) {
            return "Just now";
        }
        if (diffMs < 3_600_000L) {
            return (diffMs / 60_000L) + "m ago";
        }

        Calendar nowCal = Calendar.getInstance();
        nowCal.setTimeInMillis(nowMs);
        Calendar tsCal = Calendar.getInstance();
        tsCal.setTimeInMillis(timestamp);

        if (nowCal.get(Calendar.YEAR) == tsCal.get(Calendar.YEAR)
                && nowCal.get(Calendar.DAY_OF_YEAR) == tsCal.get(Calendar.DAY_OF_YEAR)) {
            return (diffMs / 3_600_000L) + "h ago";
        }

        Calendar yesterdayCal = (Calendar) nowCal.clone();
        yesterdayCal.add(Calendar.DAY_OF_YEAR, -1);
        if (yesterdayCal.get(Calendar.YEAR) == tsCal.get(Calendar.YEAR)
                && yesterdayCal.get(Calendar.DAY_OF_YEAR) == tsCal.get(Calendar.DAY_OF_YEAR)) {
            SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            return "Yesterday, " + timeFormat.format(new Date(timestamp));
        }

        SimpleDateFormat dateTimeFormat = new SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault());
        return dateTimeFormat.format(new Date(timestamp));
    }
}
