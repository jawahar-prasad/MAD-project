package com.example.classconnect.utils;

import java.text.SimpleDateFormat;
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
     * @return formatted date string, e.g. "Nov 22, 2026"
     */
    public static String formatDate(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    /**
     * Formats a timestamp to "MMM dd, yyyy HH:mm" format.
     *
     * @param timestamp the time in milliseconds since epoch
     * @return formatted date-time string, e.g. "Nov 22, 2026 14:30"
     */
    public static String formatDateTime(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    /**
     * Checks if the given timestamp is in the past (overdue).
     *
     * @param timestamp the time in milliseconds since epoch
     * @return true if the timestamp is before the current time
     */
    public static boolean isOverdue(long timestamp) {
        return timestamp < System.currentTimeMillis();
    }
}
