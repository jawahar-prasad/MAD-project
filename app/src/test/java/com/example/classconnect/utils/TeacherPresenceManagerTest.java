package com.example.classconnect.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.classconnect.utils.TeacherPresenceManager.PresenceAction;

import org.junit.Test;

public class TeacherPresenceManagerTest {

    @Test
    public void isEffectivelyOnline_respectsThresholdAndEdgeCases() {
        long now = 1_700_000_000_000L;

        assertTrue(TeacherPresenceManager.isEffectivelyOnline(true, now - 10_000L, now));
        assertTrue(TeacherPresenceManager.isEffectivelyOnline(
                true, now - TeacherPresenceManager.STALE_THRESHOLD_MS, now));
        assertFalse(TeacherPresenceManager.isEffectivelyOnline(
                true, now - TeacherPresenceManager.STALE_THRESHOLD_MS - 1L, now));
        assertFalse(TeacherPresenceManager.isEffectivelyOnline(false, now - 1_000L, now));
        assertFalse(TeacherPresenceManager.isEffectivelyOnline(true, 0L, now));
        assertTrue(TeacherPresenceManager.isEffectivelyOnline(true, now + 5_000L, now));
        assertFalse(TeacherPresenceManager.isEffectivelyOnline(true, now - 60_001L, now, 60_000L));
        assertTrue(TeacherPresenceManager.isEffectivelyOnline(true, now - 60_000L, now, 60_000L));
    }

    @Test
    public void shouldSendHeartbeat_throttlesByInterval() {
        long now = 1_700_000_000_000L;
        long interval = TeacherPresenceManager.HEARTBEAT_INTERVAL_MS;

        assertTrue(TeacherPresenceManager.shouldSendHeartbeat(now, 0L, interval));
        assertFalse(TeacherPresenceManager.shouldSendHeartbeat(now, now - 89_999L, interval));
        assertTrue(TeacherPresenceManager.shouldSendHeartbeat(now, now - 90_000L, interval));
        assertTrue(TeacherPresenceManager.shouldSendHeartbeat(now, now - 120_000L, interval));
        // Backward wall-clock jump should trigger a heartbeat rather than stalling.
        assertTrue(TeacherPresenceManager.shouldSendHeartbeat(now - 5_000L, now, interval));
    }

    @Test
    public void shouldPublishOnline_andResolveTransition_coverStateMachine() {
        // Authenticated teacher, foreground, connected, not signing out -> GO_ONLINE
        assertTrue(TeacherPresenceManager.shouldPublishOnline(true, true, true, true, false));
        assertEquals(
                PresenceAction.GO_ONLINE,
                TeacherPresenceManager.resolveTransition(true, true, true, true, false, false));
        assertEquals(
                PresenceAction.GO_ONLINE,
                TeacherPresenceManager.resolveTransition(true, true, true, true, false, true));

        // Authenticated student -> never publishes online
        assertFalse(TeacherPresenceManager.shouldPublishOnline(true, false, true, true, false));
        assertEquals(
                PresenceAction.NOOP,
                TeacherPresenceManager.resolveTransition(true, false, true, true, false, false));
        assertEquals(
                PresenceAction.NOOP,
                TeacherPresenceManager.resolveTransition(true, false, false, true, true, true));

        // Unauthenticated -> NOOP
        assertFalse(TeacherPresenceManager.shouldPublishOnline(false, true, true, true, false));
        assertEquals(
                PresenceAction.NOOP,
                TeacherPresenceManager.resolveTransition(false, true, true, true, false, false));
        assertEquals(
                PresenceAction.NOOP,
                TeacherPresenceManager.resolveTransition(false, true, false, true, true, true));

        // Authenticated teacher moving to background
        assertFalse(TeacherPresenceManager.shouldPublishOnline(true, true, false, true, false));
        assertEquals(
                PresenceAction.GO_OFFLINE,
                TeacherPresenceManager.resolveTransition(true, true, false, true, false, true));
        assertEquals(
                PresenceAction.NOOP,
                TeacherPresenceManager.resolveTransition(true, true, false, true, false, false));

        // Authenticated teacher signing out
        assertFalse(TeacherPresenceManager.shouldPublishOnline(true, true, true, true, true));
        assertEquals(
                PresenceAction.GO_OFFLINE,
                TeacherPresenceManager.resolveTransition(true, true, true, true, true, true));

        // Authenticated teacher disconnected while foregrounded -> NOOP (server onDisconnect handles it)
        assertFalse(TeacherPresenceManager.shouldPublishOnline(true, true, true, false, false));
        assertEquals(
                PresenceAction.NOOP,
                TeacherPresenceManager.resolveTransition(true, true, true, false, false, true));
    }
}
