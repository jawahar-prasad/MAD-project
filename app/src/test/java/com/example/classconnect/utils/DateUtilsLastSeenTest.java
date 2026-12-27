package com.example.classconnect.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class DateUtilsLastSeenTest {

    private Locale originalLocale;
    private TimeZone originalTimeZone;

    @Before
    public void setUp() {
        originalLocale = Locale.getDefault();
        originalTimeZone = TimeZone.getDefault();
        Locale.setDefault(Locale.US);
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @After
    public void tearDown() {
        Locale.setDefault(originalLocale);
        TimeZone.setDefault(originalTimeZone);
    }

    private long utcMillis(int year, int monthZeroBased, int day, int hour, int minute, int second) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
        cal.clear();
        cal.set(year, monthZeroBased, day, hour, minute, second);
        return cal.getTimeInMillis();
    }

    @Test
    public void formatLastSeen_nonPositiveTimestampsReturnOffline() {
        long now = utcMillis(2026, Calendar.JUNE, 15, 18, 30, 0);
        assertEquals("Offline", DateUtils.formatLastSeen(0L, now));
        assertEquals("Offline", DateUtils.formatLastSeen(-100L, now));
    }

    @Test
    public void formatLastSeen_withinOneMinuteOrMinorFutureSkewReturnsJustNow() {
        long now = utcMillis(2026, Calendar.JUNE, 15, 18, 30, 0);
        assertEquals("Just now", DateUtils.formatLastSeen(now - 10_000L, now));
        assertEquals("Just now", DateUtils.formatLastSeen(now - 59_999L, now));
        assertEquals("Just now", DateUtils.formatLastSeen(now + 5_000L, now));
    }

    @Test
    public void formatLastSeen_minutesAgo() {
        long now = utcMillis(2026, Calendar.JUNE, 15, 18, 30, 0);
        assertEquals("1m ago", DateUtils.formatLastSeen(now - 60_000L, now));
        assertEquals("42m ago", DateUtils.formatLastSeen(now - (42L * 60_000L), now));
    }

    @Test
    public void formatLastSeen_sameDayHoursAgo() {
        long now = utcMillis(2026, Calendar.JUNE, 15, 18, 30, 0);
        long earlierSameDay = utcMillis(2026, Calendar.JUNE, 15, 15, 0, 0);
        assertEquals("3h ago", DateUtils.formatLastSeen(earlierSameDay, now));
    }

    @Test
    public void formatLastSeen_yesterdayIncludingYearBoundary() {
        long nowMidYear = utcMillis(2026, Calendar.JUNE, 15, 18, 30, 0);
        long yesterdayMidYear = utcMillis(2026, Calendar.JUNE, 14, 21, 15, 0);
        String formattedMidYear = DateUtils.formatLastSeen(yesterdayMidYear, nowMidYear);
        assertTrue(
                "Expected Yesterday format, got: " + formattedMidYear,
                formattedMidYear.matches("Yesterday, \\d{2}:\\d{2} [AP]M"));

        long newYearsDay = utcMillis(2026, Calendar.JANUARY, 1, 2, 0, 0);
        long newYearsEve = utcMillis(2025, Calendar.DECEMBER, 31, 22, 45, 0);
        String formattedYearBoundary = DateUtils.formatLastSeen(newYearsEve, newYearsDay);
        assertTrue(
                "Expected Yesterday format across Jan 1 -> Dec 31 boundary, got: " + formattedYearBoundary,
                formattedYearBoundary.matches("Yesterday, \\d{2}:\\d{2} [AP]M"));
        assertEquals("Yesterday, 10:45 PM", formattedYearBoundary);
    }

    @Test
    public void formatLastSeen_olderDateFormat() {
        long now = utcMillis(2026, Calendar.JUNE, 15, 18, 30, 0);
        long fiveDaysAgo = utcMillis(2026, Calendar.JUNE, 10, 9, 5, 0);
        String formatted = DateUtils.formatLastSeen(fiveDaysAgo, now);
        assertTrue(
                "Expected MMM dd, hh:mm a format, got: " + formatted,
                formatted.matches("[A-Z][a-z]{2} \\d{2}, \\d{2}:\\d{2} [AP]M"));
        assertEquals("Jun 10, 09:05 AM", formatted);
    }

    @Test
    public void formatDateTime_regressionChecks() {
        assertEquals("No due date", DateUtils.formatDateTime(0L));
        long positive = utcMillis(2026, Calendar.NOVEMBER, 22, 23, 59, 0);
        String formatted = DateUtils.formatDateTime(positive);
        assertTrue("Expected formatted date-time to contain ' at ', got: " + formatted, formatted.contains(" at "));
    }
}
