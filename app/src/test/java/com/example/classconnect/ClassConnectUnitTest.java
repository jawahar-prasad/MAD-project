package com.example.classconnect;

import com.example.classconnect.data.model.DirectMessage;
import com.example.classconnect.data.model.Reminder;
import com.example.classconnect.utils.Constants;
import com.example.classconnect.utils.DateUtils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for ClassConnect models and utilities.
 */
public class ClassConnectUnitTest {

    @Test
    public void dateUtils_handlesZeroAndNegativeTimestampsSafely() {
        assertEquals("No due date", DateUtils.formatDate(0L));
        assertEquals("No due date", DateUtils.formatDate(-100L));
        assertEquals("No due date", DateUtils.formatDateTime(0L));
        assertEquals("No due date", DateUtils.formatDateTime(-50L));
        assertFalse(DateUtils.isOverdue(0L));
        assertFalse(DateUtils.isOverdue(-1L));
    }

    @Test
    public void dateUtils_detectsOverdueAndLateSubmissionsCorrectly() {
        long now = System.currentTimeMillis();
        long pastDue = now - 60_000L;
        long futureDue = now + 3_600_000L;

        assertTrue(DateUtils.isOverdue(pastDue));
        assertFalse(DateUtils.isOverdue(futureDue));

        assertTrue(DateUtils.isLate(pastDue + 10_000L, pastDue));
        assertFalse(DateUtils.isLate(pastDue - 10_000L, pastDue));
        assertFalse(DateUtils.isLate(now, 0L));
    }

    @Test
    public void directMessage_buildsDeterministicThreadId() {
        String threadId = DirectMessage.buildThreadId("class_cs401", "student_1", "teacher_1");
        assertEquals("class_cs401_student_1_teacher_1", threadId);
    }

    @Test
    public void reminder_retainsAllFieldsAndStatusConstants() {
        long due = System.currentTimeMillis() + 86_400_000L;
        long remindAt = System.currentTimeMillis() + 3_600_000L;
        long created = System.currentTimeMillis();

        Reminder r = new Reminder(
                "rem_1", "stu_1", "stu@edu.test", "Arjun",
                "assign_1", "Lab 1", "class_1", "CS401",
                due, remindAt, Constants.REMINDER_STATUS_PENDING, created, 0L
        );

        assertEquals("rem_1", r.getReminderId());
        assertEquals("stu_1", r.getStudentId());
        assertEquals("stu@edu.test", r.getStudentEmail());
        assertEquals("Arjun", r.getStudentName());
        assertEquals("assign_1", r.getAssignmentId());
        assertEquals("Lab 1", r.getAssignmentTitle());
        assertEquals("class_1", r.getClassroomId());
        assertEquals("CS401", r.getClassroomName());
        assertEquals(due, r.getDueDate());
        assertEquals(remindAt, r.getReminderTime());
        assertEquals("pending", r.getStatus());
        assertEquals(created, r.getCreatedAt());
        assertEquals(0L, r.getSentAt());
    }
}
