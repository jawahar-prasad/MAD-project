package com.example.classconnect.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.example.classconnect.data.model.TeacherPresence;
import com.example.classconnect.data.model.TeacherProfile;
import com.example.classconnect.data.model.User;
import com.example.classconnect.utils.AppConfig;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.gson.Gson;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class MockTeacherPresenceTest {

    private MockDataManager mockDataManager;

    @Before
    public void setUp() {
        mockDataManager = MockDataManager.getInstance();
        mockDataManager.resetToDefault();
    }

    @Test
    public void initialSeed_containsOfflineTeacherPresenceWithPositiveLastSeen() {
        TeacherPresence seeded = mockDataManager.getTeacherPresenceSync(AppConfig.DEMO_TEACHER_ID);
        assertNotNull(seeded);
        assertEquals(AppConfig.DEMO_TEACHER_ID, seeded.getTeacherId());
        assertFalse(seeded.isOnline());
        assertTrue("Expected seeded lastSeen > 0, got: " + seeded.getLastSeen(), seeded.getLastSeen() > 0L);
    }

    @Test
    public void setTeacherDemoPresence_andObserve_pushesUpdatesAndDetachesCleanly() {
        List<TeacherPresence> received = new ArrayList<>();
        ListenerRegistration registration = mockDataManager.observeTeacherPresence(
                AppConfig.DEMO_TEACHER_ID,
                received::add);
        try {
            assertEquals(1, received.size());
            assertFalse(received.get(0).isOnline());

            mockDataManager.setTeacherDemoPresence(AppConfig.DEMO_TEACHER_ID, true, 123_456L);
            assertEquals(2, received.size());
            assertTrue(received.get(1).isOnline());
            assertEquals(123_456L, received.get(1).getLastSeen());

            registration.remove();
            mockDataManager.setTeacherDemoPresence(AppConfig.DEMO_TEACHER_ID, false, 654_321L);
            assertEquals("Removed listener must not receive further updates", 2, received.size());
        } finally {
            registration.remove();
        }
    }

    @Test
    public void getTeacherProfilesByIds_returnsOnlyExistingTeachers() {
        AtomicReference<Map<String, TeacherProfile>> resultRef = new AtomicReference<>();
        mockDataManager.getTeacherProfilesByIds(
                Arrays.asList(AppConfig.DEMO_TEACHER_ID, AppConfig.DEMO_STUDENT_ID, "unknown_id", ""),
                resultRef::set);

        Map<String, TeacherProfile> profiles = resultRef.get();
        assertNotNull(profiles);
        assertEquals(1, profiles.size());
        assertTrue(profiles.containsKey(AppConfig.DEMO_TEACHER_ID));
        assertFalse(profiles.containsKey(AppConfig.DEMO_STUDENT_ID));
        assertEquals(AppConfig.DEMO_TEACHER_NAME, profiles.get(AppConfig.DEMO_TEACHER_ID).getFullName());
    }

    @Test
    public void authTransitions_updateTeacherPresenceOnly() {
        AtomicReference<User> teacherLoginRef = new AtomicReference<>();
        mockDataManager.loginUser(
                AppConfig.DEMO_TEACHER_EMAIL,
                AppConfig.DEMO_TEACHER_PASSWORD,
                new FirebaseRepository.AuthCallback() {
                    @Override
                    public void onSuccess(User user) {
                        teacherLoginRef.set(user);
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        throw new AssertionError("Teacher login failed: " + errorMessage);
                    }
                });
        assertNotNull(teacherLoginRef.get());
        assertTrue(mockDataManager.getTeacherPresenceSync(AppConfig.DEMO_TEACHER_ID).isOnline());

        mockDataManager.signOut();
        assertFalse(mockDataManager.getTeacherPresenceSync(AppConfig.DEMO_TEACHER_ID).isOnline());

        AtomicReference<User> studentLoginRef = new AtomicReference<>();
        mockDataManager.loginUser(
                AppConfig.DEMO_STUDENT_EMAIL,
                AppConfig.DEMO_STUDENT_PASSWORD,
                new FirebaseRepository.AuthCallback() {
                    @Override
                    public void onSuccess(User user) {
                        studentLoginRef.set(user);
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        throw new AssertionError("Student login failed: " + errorMessage);
                    }
                });
        assertNotNull(studentLoginRef.get());
        assertFalse(mockDataManager.getTeacherPresenceSync(AppConfig.DEMO_STUDENT_ID).isOnline());

        mockDataManager.signOut();
        assertFalse(mockDataManager.getTeacherPresenceSync(AppConfig.DEMO_STUDENT_ID).isOnline());
    }

    @Test
    public void demoStoreData_presencesRoundTripThroughGson() {
        MockDataManager.DemoStoreData original = new MockDataManager.DemoStoreData();
        original.presences = new HashMap<>();
        original.presences.put(
                AppConfig.DEMO_TEACHER_ID,
                new TeacherPresence(AppConfig.DEMO_TEACHER_ID, true, 1_700_000_123_456L));

        Gson gson = new Gson();
        String json = gson.toJson(original);
        MockDataManager.DemoStoreData restored = gson.fromJson(json, MockDataManager.DemoStoreData.class);

        assertNotNull(restored);
        assertNotNull(restored.presences);
        TeacherPresence restoredPresence = restored.presences.get(AppConfig.DEMO_TEACHER_ID);
        assertNotNull(restoredPresence);
        assertEquals(AppConfig.DEMO_TEACHER_ID, restoredPresence.getTeacherId());
        assertTrue(restoredPresence.isOnline());
        assertEquals(1_700_000_123_456L, restoredPresence.getLastSeen());
    }

    @Test
    public void firebaseRepositoryDemoMode_delegatesProfilesPresenceAndSignOutCallback() {
        FirebaseRepository repo = new FirebaseRepository(true, mockDataManager);

        AtomicReference<Map<String, TeacherProfile>> profilesRef = new AtomicReference<>();
        repo.getTeacherProfiles(
                Arrays.asList(AppConfig.DEMO_TEACHER_ID, AppConfig.DEMO_STUDENT_ID),
                profilesRef::set);
        assertNotNull(profilesRef.get());
        assertEquals(1, profilesRef.get().size());
        assertEquals(
                AppConfig.DEMO_TEACHER_NAME,
                profilesRef.get().get(AppConfig.DEMO_TEACHER_ID).getFullName());

        List<TeacherPresence> updates = new ArrayList<>();
        ListenerRegistration reg = repo.observeTeacherPresence(AppConfig.DEMO_TEACHER_ID, updates::add);
        try {
            assertEquals(1, updates.size());
            mockDataManager.setTeacherDemoPresence(AppConfig.DEMO_TEACHER_ID, true, 999_000L);
            assertEquals(2, updates.size());
            assertTrue(updates.get(1).isOnline());
            assertEquals(999_000L, updates.get(1).getLastSeen());

            reg.remove();
            mockDataManager.setTeacherDemoPresence(AppConfig.DEMO_TEACHER_ID, false, 1_000_000L);
            assertEquals(2, updates.size());
        } finally {
            reg.remove();
        }

        // Log teacher in and verify signOut(Runnable) marks teacher offline and invokes callback once
        mockDataManager.loginUser(
                AppConfig.DEMO_TEACHER_EMAIL,
                AppConfig.DEMO_TEACHER_PASSWORD,
                new FirebaseRepository.AuthCallback() {
                    @Override
                    public void onSuccess(User user) {
                        // expected
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        throw new AssertionError("Teacher login failed: " + errorMessage);
                    }
                });
        assertTrue(mockDataManager.getTeacherPresenceSync(AppConfig.DEMO_TEACHER_ID).isOnline());

        AtomicInteger callbackCount = new AtomicInteger(0);
        repo.signOut(callbackCount::incrementAndGet);

        assertEquals(1, callbackCount.get());
        assertFalse(mockDataManager.isUserLoggedIn());
        assertFalse(mockDataManager.getTeacherPresenceSync(AppConfig.DEMO_TEACHER_ID).isOnline());
    }
}
