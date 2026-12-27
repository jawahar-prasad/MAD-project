package com.example.classconnect.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Locale;

public class TeacherPresenceModelTest {

    @Test
    public void teacherPresence_defaultsAndAccessors() {
        TeacherPresence empty = new TeacherPresence();
        assertNull(empty.getTeacherId());
        assertFalse(empty.isOnline());
        assertEquals(0L, empty.getLastSeen());

        empty.setTeacherId("teacher_1");
        empty.setOnline(true);
        empty.setLastSeen(1_700_000_000_000L);

        assertEquals("teacher_1", empty.getTeacherId());
        assertTrue(empty.isOnline());
        assertEquals(1_700_000_000_000L, empty.getLastSeen());

        TeacherPresence full = new TeacherPresence("teacher_1", true, 1_700_000_000_000L);
        assertEquals(empty, full);
        assertEquals(full, empty);
        assertEquals(empty.hashCode(), full.hashCode());
        assertTrue(full.toString().contains("teacher_1"));
    }

    @Test
    public void teacherPresence_equalsAndHashCode_detectsAllFieldChanges() {
        TeacherPresence base = new TeacherPresence("teacher_1", true, 1000L);
        TeacherPresence same = new TeacherPresence("teacher_1", true, 1000L);
        TeacherPresence diffOnline = new TeacherPresence("teacher_1", false, 1000L);
        TeacherPresence diffLastSeen = new TeacherPresence("teacher_1", true, 2000L);
        TeacherPresence diffTeacherId = new TeacherPresence("teacher_2", true, 1000L);

        assertEquals(base, base);
        assertEquals(base, same);
        assertEquals(same, base);
        assertEquals(base.hashCode(), same.hashCode());
        assertNotEquals(base, null);
        assertNotEquals(base, "teacher_1");
        assertNotEquals(base, diffOnline);
        assertNotEquals(base, diffLastSeen);
        assertNotEquals(base, diffTeacherId);
    }

    @Test
    public void teacherProfile_defaultsAccessorsAndEquality() {
        TeacherProfile empty = new TeacherProfile();
        assertNull(empty.getTeacherId());
        assertNull(empty.getFullName());
        assertNull(empty.getProfilePicUrl());
        assertEquals(0L, empty.getUpdatedAt());

        empty.setTeacherId("teacher_1");
        empty.setFullName("Prof. Priya Sharma");
        empty.setProfilePicUrl("https://example.com/avatar.png");
        empty.setUpdatedAt(5000L);

        assertEquals("teacher_1", empty.getTeacherId());
        assertEquals("Prof. Priya Sharma", empty.getFullName());
        assertEquals("https://example.com/avatar.png", empty.getProfilePicUrl());
        assertEquals(5000L, empty.getUpdatedAt());

        TeacherProfile full = new TeacherProfile(
                "teacher_1",
                "Prof. Priya Sharma",
                "https://example.com/avatar.png",
                5000L);

        assertEquals(empty, full);
        assertEquals(full, empty);
        assertEquals(empty.hashCode(), full.hashCode());
        assertNotEquals(full, null);
        assertNotEquals(full, "teacher_1");
        assertNotEquals(full, new TeacherProfile(
                "teacher_2", "Prof. Priya Sharma", "https://example.com/avatar.png", 5000L));
        assertNotEquals(full, new TeacherProfile(
                "teacher_1", "Prof. Other", "https://example.com/avatar.png", 5000L));
        assertNotEquals(full, new TeacherProfile(
                "teacher_1", "Prof. Priya Sharma", "https://example.com/other.png", 5000L));
        assertNotEquals(full, new TeacherProfile(
                "teacher_1", "Prof. Priya Sharma", "https://example.com/avatar.png", 6000L));
    }

    @Test
    public void teacherProfile_hasNoEmailField_protectsPiiContract() {
        for (Field field : TeacherProfile.class.getDeclaredFields()) {
            assertFalse(
                    "TeacherProfile must not declare PII email field, found: " + field.getName(),
                    field.getName().toLowerCase(Locale.US).contains("email"));
        }
    }

    @Test
    public void teacherStatusItem_defaultsAccessorsEqualityAndIdentity() {
        TeacherStatusItem empty = new TeacherStatusItem();
        assertNull(empty.getTeacherId());
        assertNull(empty.getFullName());
        assertNull(empty.getProfilePicUrl());
        assertNull(empty.getSubjectSummary());
        assertFalse(empty.isOnline());
        assertEquals(0L, empty.getLastSeen());

        empty.setTeacherId("teacher_1");
        empty.setFullName("Prof. Priya Sharma");
        empty.setProfilePicUrl("https://example.com/p.png");
        empty.setSubjectSummary("CS401, CS402");
        empty.setOnline(true);
        empty.setLastSeen(9000L);

        TeacherStatusItem full = new TeacherStatusItem(
                "teacher_1",
                "Prof. Priya Sharma",
                "https://example.com/p.png",
                "CS401, CS402",
                true,
                9000L);

        assertEquals(empty, full);
        assertEquals(full, empty);
        assertEquals(empty.hashCode(), full.hashCode());
        assertNotEquals(full, null);
        assertNotEquals(full, new Object());

        TeacherStatusItem presenceOnlyChange = new TeacherStatusItem(
                "teacher_1",
                "Prof. Priya Sharma",
                "https://example.com/p.png",
                "CS401, CS402",
                false,
                12000L);
        assertNotEquals(full, presenceOnlyChange);
        assertTrue(full.hasSameIdentity(presenceOnlyChange));
        assertTrue(presenceOnlyChange.hasSameIdentity(full));

        assertFalse(full.hasSameIdentity(null));
        assertFalse(full.hasSameIdentity(new TeacherStatusItem(
                "teacher_2", "Prof. Priya Sharma", "https://example.com/p.png", "CS401, CS402", true, 9000L)));
        assertFalse(full.hasSameIdentity(new TeacherStatusItem(
                "teacher_1", "Prof. Other", "https://example.com/p.png", "CS401, CS402", true, 9000L)));
        assertFalse(full.hasSameIdentity(new TeacherStatusItem(
                "teacher_1", "Prof. Priya Sharma", "https://example.com/other.png", "CS401, CS402", true, 9000L)));
        assertFalse(full.hasSameIdentity(new TeacherStatusItem(
                "teacher_1", "Prof. Priya Sharma", "https://example.com/p.png", "CS401", true, 9000L)));
    }
}
