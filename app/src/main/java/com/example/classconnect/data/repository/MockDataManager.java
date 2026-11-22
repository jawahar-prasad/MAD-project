package com.example.classconnect.data.repository;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.classconnect.data.model.Announcement;
import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.model.Classroom;
import com.example.classconnect.data.model.ClassroomMember;
import com.example.classconnect.data.model.LearningMaterial;
import com.example.classconnect.data.model.Submission;
import com.example.classconnect.data.model.User;
import com.example.classconnect.utils.AppConfig;
import com.example.classconnect.utils.Constants;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe data manager providing offline mock capabilities and local JSON persistence
 * for ClassConnect. Retains state across app restarts, process termination, and activity navigation.
 */
public class MockDataManager {

    private static final String TAG = "MockDataManager";
    private static final String PERSISTENCE_FILE_NAME = "classconnect_demo_store.json";

    private static MockDataManager instance;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object diskLock = new Object();
    private Context appContext;

    private final Map<String, User> users = new ConcurrentHashMap<>();
    private final Map<String, String> passwords = new ConcurrentHashMap<>();
    private final Map<String, Classroom> classrooms = new ConcurrentHashMap<>();
    private final Map<String, ClassroomMember> members = new ConcurrentHashMap<>();
    private final Map<String, Assignment> assignments = new ConcurrentHashMap<>();
    private final Map<String, Submission> submissions = new ConcurrentHashMap<>();
    private final Map<String, Announcement> announcements = new ConcurrentHashMap<>();
    private final Map<String, LearningMaterial> materials = new ConcurrentHashMap<>();

    private String currentUserId = null;

    /**
     * DTO for serializing the entire mock database state to JSON.
     */
    public static class DemoStoreData {
        public Map<String, User> users;
        public Map<String, String> passwords;
        public Map<String, Classroom> classrooms;
        public Map<String, ClassroomMember> members;
        public Map<String, Assignment> assignments;
        public Map<String, Submission> submissions;
        public Map<String, Announcement> announcements;
        public Map<String, LearningMaterial> materials;
    }

    private MockDataManager() {
        seedInitialData();
    }

    public static synchronized MockDataManager getInstance() {
        if (instance == null) {
            instance = new MockDataManager();
        }
        return instance;
    }

    public void init(Context context) {
        this.appContext = context != null ? context.getApplicationContext() : null;
        loadStateFromDisk();
    }

    private void post(Runnable r) {
        mainHandler.post(r);
    }

    // ======================== Seed & Persistence ========================

    private synchronized void seedInitialData() {
        long now = System.currentTimeMillis();
        long day = 86400000L;

        // 1. Pre-seeded Users
        User teacherPriya = new User(
                AppConfig.DEMO_TEACHER_ID,
                AppConfig.DEMO_TEACHER_NAME,
                AppConfig.DEMO_TEACHER_EMAIL,
                Constants.ROLE_TEACHER,
                "",
                now - (day * 30)
        );
        users.put(teacherPriya.getUserId(), teacherPriya);
        passwords.put(AppConfig.DEMO_TEACHER_EMAIL.toLowerCase(), AppConfig.DEMO_TEACHER_PASSWORD);

        User studentArjun = new User(
                AppConfig.DEMO_STUDENT_ID,
                AppConfig.DEMO_STUDENT_NAME,
                AppConfig.DEMO_STUDENT_EMAIL,
                Constants.ROLE_STUDENT,
                "",
                now - (day * 25)
        );
        users.put(studentArjun.getUserId(), studentArjun);
        passwords.put(AppConfig.DEMO_STUDENT_EMAIL.toLowerCase(), AppConfig.DEMO_STUDENT_PASSWORD);

        User studentNeha = new User(
                AppConfig.DEMO_STUDENT_2_ID,
                AppConfig.DEMO_STUDENT_2_NAME,
                AppConfig.DEMO_STUDENT_2_EMAIL,
                Constants.ROLE_STUDENT,
                "",
                now - (day * 20)
        );
        users.put(studentNeha.getUserId(), studentNeha);
        passwords.put(AppConfig.DEMO_STUDENT_2_EMAIL.toLowerCase(), AppConfig.DEMO_STUDENT_2_PASSWORD);

        // 2. Classrooms
        List<String> cs401Students = new ArrayList<>();
        cs401Students.add(studentArjun.getUserId());
        cs401Students.add(studentNeha.getUserId());

        Classroom cs401 = new Classroom(
                "class_cs401",
                "CS401: Mobile Application Development",
                "Computer Science",
                "A",
                "LH-1",
                "Core Android development with Java, XML layouts, architecture, and Firebase backend integration.",
                teacherPriya.getUserId(),
                "CS401A",
                now - (day * 15),
                cs401Students
        );
        classrooms.put(cs401.getClassroomId(), cs401);

        List<String> cs402Students = new ArrayList<>();
        cs402Students.add(studentArjun.getUserId());

        Classroom cs402 = new Classroom(
                "class_cs402",
                "CS402: Cloud Computing & Systems",
                "Computer Science",
                "B",
                "LH-2",
                "Scalable cloud architectures, distributed storage, and serverless computing.",
                teacherPriya.getUserId(),
                "CLOUD9",
                now - (day * 10),
                cs402Students
        );
        classrooms.put(cs402.getClassroomId(), cs402);

        // 3. Memberships
        ClassroomMember m1 = new ClassroomMember("mem_001", "class_cs401", studentArjun.getUserId(), "active", now - (day * 14));
        ClassroomMember m2 = new ClassroomMember("mem_002", "class_cs401", studentNeha.getUserId(), "active", now - (day * 14));
        ClassroomMember m3 = new ClassroomMember("mem_003", "class_cs402", studentArjun.getUserId(), "active", now - (day * 9));
        members.put(m1.getMembershipId(), m1);
        members.put(m2.getMembershipId(), m2);
        members.put(m3.getMembershipId(), m3);

        // 4. Announcements
        Announcement a1 = new Announcement(
                "ann_001",
                "class_cs401",
                teacherPriya.getUserId(),
                "Welcome to CS401!",
                "Welcome everyone to Mobile App Development. Please review the syllabus and install Android Studio with JDK 17.",
                now - (day * 10)
        );
        Announcement a2 = new Announcement(
                "ann_002",
                "class_cs401",
                teacherPriya.getUserId(),
                "Android Studio & SDK Setup Reminder",
                "Make sure your SDK build-tools 35.0.0 and Android emulator are configured before next week's practical session.",
                now - (day * 5)
        );
        Announcement a3 = new Announcement(
                "ann_003",
                "class_cs402",
                teacherPriya.getUserId(),
                "Cloud Architecture Overview",
                "Reading materials for distributed caching and microservices have been uploaded under Classwork.",
                now - (day * 3)
        );
        announcements.put(a1.getAnnouncementId(), a1);
        announcements.put(a2.getAnnouncementId(), a2);
        announcements.put(a3.getAnnouncementId(), a3);

        // 5. Assignments
        Assignment assign1 = new Assignment(
                "assign_001",
                "class_cs401",
                teacherPriya.getUserId(),
                "Lab 1: Android UI Design & ViewBinding",
                "Design a responsive login and dashboard UI using Material Design 3 and ViewBinding. Submit your APK or code archive.",
                new ArrayList<>(),
                100,
                now + (day * 3),
                now - (day * 7)
        );
        Assignment assign2 = new Assignment(
                "assign_002",
                "class_cs401",
                teacherPriya.getUserId(),
                "Course Project Proposal",
                "Submit a 2-page project proposal specifying the problem statement, user personas, MVP scope, and architectural diagram.",
                new ArrayList<>(),
                50,
                now + (day * 10),
                now - (day * 3)
        );
        Assignment assign3 = new Assignment(
                "assign_003",
                "class_cs402",
                teacherPriya.getUserId(),
                "Cloud Assignment 1: Docker Containers",
                "Containerize a multi-service web backend and submit the Dockerfile with testing logs.",
                new ArrayList<>(),
                100,
                now + (day * 5),
                now - (day * 2)
        );
        assignments.put(assign1.getId(), assign1);
        assignments.put(assign2.getId(), assign2);
        assignments.put(assign3.getId(), assign3);

        // 6. Submissions
        Submission subArjun = new Submission(
                "sub_001",
                "assign_001",
                studentArjun.getUserId(),
                new ArrayList<>(Collections.singletonList("https://mock.storage/classconnect/lab1_arjun_patel.pdf")),
                now - (day * 1),
                Constants.STATUS_SUBMITTED,
                -1,
                "",
                0
        );
        submissions.put(subArjun.getSubmissionId(), subArjun);

        Submission subNeha = new Submission(
                "sub_002",
                "assign_001",
                studentNeha.getUserId(),
                new ArrayList<>(Collections.singletonList("https://mock.storage/classconnect/lab1_neha_gupta.pdf")),
                now - (day * 2),
                Constants.STATUS_GRADED,
                95,
                "Excellent implementation of ViewBinding and responsive constraints. Code structure is very clean!",
                now - (day * 1)
        );
        submissions.put(subNeha.getSubmissionId(), subNeha);

        // 7. Learning Materials
        LearningMaterial mat1 = new LearningMaterial(
                "mat_001",
                "class_cs401",
                teacherPriya.getUserId(),
                "Android Studio & SDK Setup Guide",
                "Step-by-step setup instructions for JDK 17, Android SDK 35, and Emulator.",
                "https://mock.storage/classconnect/setup_guide.pdf",
                "pdf",
                now - (day * 8)
        );
        LearningMaterial mat2 = new LearningMaterial(
                "mat_002",
                "class_cs401",
                teacherPriya.getUserId(),
                "Lecture Notes 1: Activity Lifecycle & Views",
                "Overview of Activity lifecycle states, intent navigation, and ViewBinding.",
                "https://mock.storage/classconnect/lecture1_lifecycle.pdf",
                "pdf",
                now - (day * 4)
        );
        materials.put(mat1.getMaterialId(), mat1);
        materials.put(mat2.getMaterialId(), mat2);
    }

    private void saveStateToDisk() {
        if (appContext == null) return;
        new Thread(() -> {
            synchronized (diskLock) {
                try {
                    DemoStoreData data = new DemoStoreData();
                    data.users = new HashMap<>(users);
                    data.passwords = new HashMap<>(passwords);
                    data.classrooms = new HashMap<>(classrooms);
                    data.members = new HashMap<>(members);
                    data.assignments = new HashMap<>(assignments);
                    data.submissions = new HashMap<>(submissions);
                    data.announcements = new HashMap<>(announcements);
                    data.materials = new HashMap<>(materials);

                    Gson gson = new GsonBuilder().setPrettyPrinting().create();
                    String json = gson.toJson(data);

                    File file = new File(appContext.getFilesDir(), PERSISTENCE_FILE_NAME);
                    try (FileWriter writer = new FileWriter(file)) {
                        writer.write(json);
                    }
                    Log.d(TAG, "Demo state persisted to disk successfully.");
                } catch (Exception e) {
                    Log.e(TAG, "Failed to save demo store to disk: " + e.getMessage());
                }
            }
        }).start();
    }

    private synchronized void loadStateFromDisk() {
        if (appContext == null) return;
        File file = new File(appContext.getFilesDir(), PERSISTENCE_FILE_NAME);
        if (!file.exists()) {
            seedInitialData();
            saveStateToDisk();
            return;
        }

        try (FileReader reader = new FileReader(file)) {
            Gson gson = new Gson();
            DemoStoreData data = gson.fromJson(reader, DemoStoreData.class);
            if (data != null && data.users != null && !data.users.isEmpty()) {
                users.clear();
                passwords.clear();
                classrooms.clear();
                members.clear();
                assignments.clear();
                submissions.clear();
                announcements.clear();
                materials.clear();

                if (data.users != null) users.putAll(data.users);
                if (data.passwords != null) passwords.putAll(data.passwords);
                if (data.classrooms != null) classrooms.putAll(data.classrooms);
                if (data.members != null) members.putAll(data.members);
                if (data.assignments != null) assignments.putAll(data.assignments);
                if (data.submissions != null) submissions.putAll(data.submissions);
                if (data.announcements != null) announcements.putAll(data.announcements);
                if (data.materials != null) materials.putAll(data.materials);
                Log.d(TAG, "Demo state loaded from disk with " + classrooms.size() + " classrooms.");
            } else {
                seedInitialData();
                saveStateToDisk();
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to load demo store, reseeding: " + e.getMessage());
            seedInitialData();
            saveStateToDisk();
        }
    }

    public synchronized void resetToDefault() {
        users.clear();
        passwords.clear();
        classrooms.clear();
        members.clear();
        assignments.clear();
        submissions.clear();
        announcements.clear();
        materials.clear();
        this.currentUserId = null;

        seedInitialData();
        saveStateToDisk();
    }

    // ======================== Session & Auth ========================

    public String getCurrentUserId() {
        return currentUserId;
    }

    public void setCurrentUserId(String userId) {
        this.currentUserId = userId;
    }

    public boolean isUserLoggedIn() {
        return currentUserId != null && users.containsKey(currentUserId);
    }

    public User getCurrentUser() {
        return currentUserId != null ? users.get(currentUserId) : null;
    }

    public User getUserById(String userId) {
        return userId != null ? users.get(userId) : null;
    }

    public void signOut() {
        this.currentUserId = null;
    }

    public void loginUser(String email, String password, FirebaseRepository.AuthCallback callback) {
        post(() -> {
            String lowerEmail = email.trim().toLowerCase();
            String storedPassword = passwords.get(lowerEmail);

            if (storedPassword == null) {
                if (callback != null) callback.onFailure("No account found with this email");
                return;
            }

            if (!storedPassword.equals(password)) {
                if (callback != null) callback.onFailure("Invalid password");
                return;
            }

            User matchedUser = null;
            for (User u : users.values()) {
                if (u.getEmail().equalsIgnoreCase(lowerEmail)) {
                    matchedUser = u;
                    break;
                }
            }

            if (matchedUser != null) {
                this.currentUserId = matchedUser.getUserId();
                if (callback != null) callback.onSuccess(matchedUser);
            } else {
                if (callback != null) callback.onFailure("User profile data not found");
            }
        });
    }

    public void registerUser(String email, String password, String fullName, String role,
                             FirebaseRepository.OnRegistrationCompleteListener listener) {
        post(() -> {
            String lowerEmail = email.trim().toLowerCase();
            if (passwords.containsKey(lowerEmail)) {
                if (listener != null) listener.onFailure("An account with this email already exists");
                return;
            }

            String newUid = "user_" + UUID.randomUUID().toString().substring(0, 8);
            User newUser = new User(newUid, fullName, email, role, "", System.currentTimeMillis());

            users.put(newUid, newUser);
            passwords.put(lowerEmail, password);
            this.currentUserId = newUid;

            saveStateToDisk();

            if (listener != null) listener.onSuccess();
        });
    }

    public void getUserData(String userId, FirebaseRepository.DataCallback<User> callback) {
        post(() -> {
            User u = users.get(userId);
            if (callback != null) {
                callback.onSuccess(u);
            }
        });
    }

    public void updateUserProfile(String userId, Map<String, Object> updates,
                                  FirebaseRepository.DataCallback<Void> callback) {
        post(() -> {
            User u = users.get(userId);
            if (u != null && updates != null) {
                if (updates.containsKey("fullName")) u.setFullName((String) updates.get("fullName"));
                if (updates.containsKey("name")) u.setName((String) updates.get("name"));
                if (updates.containsKey("profileImageUrl")) u.setProfileImageUrl((String) updates.get("profileImageUrl"));
                saveStateToDisk();
            }
            if (callback != null) callback.onSuccess(null);
        });
    }

    // ======================== Classrooms ========================

    public void createClassroom(Classroom classroom, FirebaseRepository.DataCallback<Void> callback) {
        post(() -> {
            if (classroom.getClassroomId() == null || classroom.getClassroomId().isEmpty()) {
                classroom.setClassroomId("class_" + UUID.randomUUID().toString().substring(0, 8));
            }
            classrooms.put(classroom.getClassroomId(), classroom);
            saveStateToDisk();
            if (callback != null) callback.onSuccess(null);
        });
    }

    public void getClassroom(String classroomId, FirebaseRepository.DataCallback<Classroom> callback) {
        post(() -> {
            Classroom c = classrooms.get(classroomId);
            if (c != null) {
                if (callback != null) callback.onSuccess(c);
            } else {
                if (callback != null) callback.onError("Classroom not found");
            }
        });
    }

    public void getClassroomByCode(String code, FirebaseRepository.DataCallback<Classroom> callback) {
        post(() -> {
            Classroom found = null;
            for (Classroom c : classrooms.values()) {
                if (c.getClassroomCode() != null && c.getClassroomCode().equalsIgnoreCase(code.trim())) {
                    found = c;
                    break;
                }
            }
            if (callback != null) callback.onSuccess(found);
        });
    }

    public void getTeacherClassrooms(String teacherId, FirebaseRepository.DataCallback<List<Classroom>> callback) {
        post(() -> {
            List<Classroom> result = new ArrayList<>();
            for (Classroom c : classrooms.values()) {
                if (teacherId != null && teacherId.equals(c.getTeacherId())) {
                    result.add(c);
                }
            }
            result.sort((c1, c2) -> Long.compare(c2.getCreatedAt(), c1.getCreatedAt()));
            if (callback != null) callback.onSuccess(result);
        });
    }

    public void getStudentClassrooms(String studentId, FirebaseRepository.DataCallback<List<Classroom>> callback) {
        post(() -> {
            List<Classroom> result = new ArrayList<>();
            for (ClassroomMember m : members.values()) {
                if (studentId != null && studentId.equals(m.getStudentId()) && "active".equalsIgnoreCase(m.getStatus())) {
                    Classroom c = classrooms.get(m.getClassroomId());
                    if (c != null) {
                        result.add(c);
                    }
                }
            }
            result.sort((c1, c2) -> Long.compare(c2.getCreatedAt(), c1.getCreatedAt()));
            if (callback != null) callback.onSuccess(result);
        });
    }

    public void joinClassroom(String classroomCode, String studentId, FirebaseRepository.DataCallback<Void> callback) {
        post(() -> {
            Classroom found = null;
            for (Classroom c : classrooms.values()) {
                if (c.getClassroomCode() != null && c.getClassroomCode().equalsIgnoreCase(classroomCode.trim())) {
                    found = c;
                    break;
                }
            }

            if (found == null) {
                if (callback != null) callback.onError("Invalid classroom code");
                return;
            }

            // Check if already member
            for (ClassroomMember m : members.values()) {
                if (m.getClassroomId().equals(found.getClassroomId()) && m.getStudentId().equals(studentId)) {
                    if (callback != null) callback.onSuccess(null); // Already joined
                    return;
                }
            }

            String memId = "mem_" + UUID.randomUUID().toString().substring(0, 8);
            ClassroomMember member = new ClassroomMember(memId, found.getClassroomId(), studentId, "active", System.currentTimeMillis());
            members.put(memId, member);

            if (found.getStudentIds() == null) {
                found.setStudentIds(new ArrayList<>());
            }
            if (!found.getStudentIds().contains(studentId)) {
                found.getStudentIds().add(studentId);
            }

            saveStateToDisk();

            if (callback != null) callback.onSuccess(null);
        });
    }

    public void getClassroomMembers(String classroomId, FirebaseRepository.DataCallback<List<User>> callback) {
        post(() -> {
            List<User> userList = new ArrayList<>();
            for (ClassroomMember m : members.values()) {
                if (m.getClassroomId().equals(classroomId) && "active".equalsIgnoreCase(m.getStatus())) {
                    User u = users.get(m.getStudentId());
                    if (u != null) {
                        userList.add(u);
                    }
                }
            }
            if (callback != null) callback.onSuccess(userList);
        });
    }

    // ======================== Assignments ========================

    public void createAssignment(Assignment assignment, FirebaseRepository.DataCallback<Void> callback) {
        post(() -> {
            if (assignment.getId() == null || assignment.getId().isEmpty()) {
                assignment.setId("assign_" + UUID.randomUUID().toString().substring(0, 8));
            }
            if (assignment.getCreatedAt() == 0) {
                assignment.setCreatedAt(System.currentTimeMillis());
            }
            assignments.put(assignment.getId(), assignment);
            saveStateToDisk();
            if (callback != null) callback.onSuccess(null);
        });
    }

    public void getAssignments(String classroomId, FirebaseRepository.DataCallback<List<Assignment>> callback) {
        post(() -> {
            List<Assignment> result = new ArrayList<>();
            for (Assignment a : assignments.values()) {
                if (classroomId != null && classroomId.equals(a.getClassroomId())) {
                    result.add(a);
                }
            }
            result.sort((a1, a2) -> Long.compare(a2.getCreatedAt(), a1.getCreatedAt()));
            if (callback != null) callback.onSuccess(result);
        });
    }

    public void getUpcomingAssignments(String studentId, FirebaseRepository.DataCallback<List<Assignment>> callback) {
        post(() -> {
            long now = System.currentTimeMillis();
            List<String> studentClassrooms = new ArrayList<>();
            for (ClassroomMember m : members.values()) {
                if (studentId != null && studentId.equals(m.getStudentId()) && "active".equalsIgnoreCase(m.getStatus())) {
                    studentClassrooms.add(m.getClassroomId());
                }
            }

            List<Assignment> upcoming = new ArrayList<>();
            for (Assignment a : assignments.values()) {
                if (studentClassrooms.contains(a.getClassroomId()) && a.getDueDate() > now) {
                    upcoming.add(a);
                }
            }
            upcoming.sort((a1, a2) -> Long.compare(a1.getDueDate(), a2.getDueDate()));
            if (callback != null) callback.onSuccess(upcoming);
        });
    }

    public void getAssignmentById(String assignmentId, FirebaseRepository.DataCallback<Assignment> callback) {
        post(() -> {
            Assignment a = assignments.get(assignmentId);
            if (a != null) {
                if (callback != null) callback.onSuccess(a);
            } else {
                if (callback != null) callback.onError("Assignment not found");
            }
        });
    }

    // ======================== Submissions ========================

    public void submitAssignment(Submission submission, FirebaseRepository.DataCallback<Void> callback) {
        post(() -> {
            if (submission.getSubmissionId() == null || submission.getSubmissionId().isEmpty()) {
                Submission existing = null;
                for (Submission s : submissions.values()) {
                    if (s.getAssignmentId().equals(submission.getAssignmentId()) &&
                            s.getStudentId().equals(submission.getStudentId())) {
                        existing = s;
                        break;
                    }
                }
                if (existing != null) {
                    submission.setSubmissionId(existing.getSubmissionId());
                } else {
                    submission.setSubmissionId("sub_" + UUID.randomUUID().toString().substring(0, 8));
                }
            }
            if (submission.getSubmittedAt() == 0) {
                submission.setSubmittedAt(System.currentTimeMillis());
            }
            if (submission.getSubmissionStatus() == null) {
                submission.setSubmissionStatus(Constants.STATUS_SUBMITTED);
            }
            submissions.put(submission.getSubmissionId(), submission);
            saveStateToDisk();
            if (callback != null) callback.onSuccess(null);
        });
    }

    public void getSubmission(String assignmentId, String studentId, FirebaseRepository.DataCallback<Submission> callback) {
        post(() -> {
            Submission found = null;
            for (Submission s : submissions.values()) {
                if (s.getAssignmentId().equals(assignmentId) && s.getStudentId().equals(studentId)) {
                    found = s;
                    break;
                }
            }
            if (callback != null) callback.onSuccess(found);
        });
    }

    public void getSubmissionById(String submissionId, FirebaseRepository.DataCallback<Submission> callback) {
        post(() -> {
            Submission s = submissions.get(submissionId);
            if (s != null) {
                if (callback != null) callback.onSuccess(s);
            } else {
                if (callback != null) callback.onError("Submission not found");
            }
        });
    }

    public void getSubmissions(String assignmentId, FirebaseRepository.DataCallback<List<Submission>> callback) {
        post(() -> {
            List<Submission> result = new ArrayList<>();
            for (Submission s : submissions.values()) {
                if (assignmentId != null && assignmentId.equals(s.getAssignmentId())) {
                    result.add(s);
                }
            }
            result.sort((s1, s2) -> Long.compare(s2.getSubmittedAt(), s1.getSubmittedAt()));
            if (callback != null) callback.onSuccess(result);
        });
    }

    public void gradeSubmission(String submissionId, int marks, String feedback,
                                FirebaseRepository.DataCallback<Void> callback) {
        post(() -> {
            Submission s = submissions.get(submissionId);
            if (s != null) {
                s.setMarksObtained(marks);
                s.setFeedback(feedback);
                s.setSubmissionStatus(Constants.STATUS_GRADED);
                s.setGradedAt(System.currentTimeMillis());
                saveStateToDisk();
                if (callback != null) callback.onSuccess(null);
            } else {
                if (callback != null) callback.onError("Submission not found");
            }
        });
    }

    // ======================== Announcements ========================

    public void createAnnouncement(Announcement announcement, FirebaseRepository.DataCallback<Void> callback) {
        post(() -> {
            if (announcement.getAnnouncementId() == null || announcement.getAnnouncementId().isEmpty()) {
                announcement.setAnnouncementId("ann_" + UUID.randomUUID().toString().substring(0, 8));
            }
            if (announcement.getCreatedAt() == 0) {
                announcement.setCreatedAt(System.currentTimeMillis());
            }
            announcements.put(announcement.getAnnouncementId(), announcement);
            saveStateToDisk();
            if (callback != null) callback.onSuccess(null);
        });
    }

    public void getAnnouncements(String classroomId, FirebaseRepository.DataCallback<List<Announcement>> callback) {
        post(() -> {
            List<Announcement> result = new ArrayList<>();
            for (Announcement a : announcements.values()) {
                if (classroomId != null && classroomId.equals(a.getClassroomId())) {
                    result.add(a);
                }
            }
            result.sort((a1, a2) -> Long.compare(a2.getCreatedAt(), a1.getCreatedAt()));
            if (callback != null) callback.onSuccess(result);
        });
    }

    // ======================== Materials ========================

    public void uploadMaterial(LearningMaterial material, FirebaseRepository.DataCallback<Void> callback) {
        post(() -> {
            if (material.getMaterialId() == null || material.getMaterialId().isEmpty()) {
                material.setMaterialId("mat_" + UUID.randomUUID().toString().substring(0, 8));
            }
            if (material.getUploadedAt() == 0) {
                material.setUploadedAt(System.currentTimeMillis());
            }
            materials.put(material.getMaterialId(), material);
            saveStateToDisk();
            if (callback != null) callback.onSuccess(null);
        });
    }

    public void getMaterials(String classroomId, FirebaseRepository.DataCallback<List<LearningMaterial>> callback) {
        post(() -> {
            List<LearningMaterial> result = new ArrayList<>();
            for (LearningMaterial m : materials.values()) {
                if (classroomId != null && classroomId.equals(m.getClassroomId())) {
                    result.add(m);
                }
            }
            result.sort((m1, m2) -> Long.compare(m2.getUploadedAt(), m1.getUploadedAt()));
            if (callback != null) callback.onSuccess(result);
        });
    }

    // ======================== File Storage ========================

    public void uploadFile(Uri fileUri, String storagePath, FirebaseRepository.DataCallback<String> callback) {
        post(() -> {
            String fakeFileName = fileUri != null && fileUri.getLastPathSegment() != null
                    ? fileUri.getLastPathSegment()
                    : "document_" + UUID.randomUUID().toString().substring(0, 6) + ".pdf";
            String mockUrl = "https://mock.storage/classconnect/" + fakeFileName;
            if (callback != null) callback.onSuccess(mockUrl);
        });
    }
}
