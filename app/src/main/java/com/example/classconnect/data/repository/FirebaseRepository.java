package com.example.classconnect.data.repository;

import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.classconnect.data.model.Announcement;
import com.example.classconnect.data.model.Assignment;
import com.example.classconnect.data.model.Classroom;
import com.example.classconnect.data.model.ClassroomMember;
import com.example.classconnect.data.model.DirectMessage;
import com.example.classconnect.data.model.LearningMaterial;
import com.example.classconnect.data.model.Reminder;
import com.example.classconnect.data.model.Submission;
import com.example.classconnect.data.model.TeacherPresence;
import com.example.classconnect.data.model.TeacherProfile;
import com.example.classconnect.data.model.User;
import com.example.classconnect.utils.AppConfig;
import com.example.classconnect.utils.Constants;
import com.example.classconnect.utils.TeacherPresenceManager;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class FirebaseRepository {

    public interface DataCallback<T> {
        void onSuccess(T result);
        default void onError(String message) {
            onFailure(new Exception(message != null ? message : "Unknown error"));
        }
        default void onFailure(Exception e) {
            // Default implementation
        }
    }

    public interface OnRegistrationCompleteListener {
        void onSuccess();
        void onFailure(String errorMessage);
    }

    public interface AuthCallback {
        void onSuccess(User user);
        void onFailure(String errorMessage);
    }

    private static final String TAG = "FirebaseRepository";

    private static FirebaseRepository instance;

    private final boolean demoMode;
    private final MockDataManager mockDataManager;
    private final FirebaseAuth firebaseAuth;
    private final FirebaseFirestore firebaseFirestore;
    private final FirebaseStorage firebaseStorage;
    private final Map<String, String> lastSyncedPublicProfileKeys = new ConcurrentHashMap<>();

    private static final String CLASSROOM_CODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CLASSROOM_CODE_LENGTH = 6;

    private FirebaseRepository() {
        demoMode = AppConfig.DEMO_MODE;
        mockDataManager = AppConfig.DEMO_MODE ? MockDataManager.getInstance() : null;
        firebaseAuth = FirebaseAuth.getInstance();
        firebaseFirestore = FirebaseFirestore.getInstance();
        firebaseStorage = FirebaseStorage.getInstance();
    }

    FirebaseRepository(boolean demoMode, MockDataManager mockDataManager) {
        this.demoMode = demoMode;
        this.mockDataManager = mockDataManager;
        this.firebaseAuth = null;
        this.firebaseFirestore = null;
        this.firebaseStorage = null;
    }

    private MockDataManager getMockDataManager() {
        return this.mockDataManager != null ? this.mockDataManager : MockDataManager.getInstance();
    }

    public static synchronized FirebaseRepository getInstance() {
        if (instance == null) {
            instance = new FirebaseRepository();
        }
        return instance;
    }

    // ======================== Mode & Session Helpers ========================

    public static boolean isDemoMode() {
        return AppConfig.DEMO_MODE;
    }

    public String getCurrentUserId() {
        if (AppConfig.DEMO_MODE) {
            return MockDataManager.getInstance().getCurrentUserId();
        }
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public boolean isUserLoggedIn() {
        if (AppConfig.DEMO_MODE) {
            return MockDataManager.getInstance().isUserLoggedIn();
        }
        return firebaseAuth.getCurrentUser() != null;
    }

    public User getCurrentUserData() {
        if (AppConfig.DEMO_MODE) {
            return MockDataManager.getInstance().getCurrentUser();
        }
        return null;
    }

    public void setDemoCurrentUserId(String userId) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().setCurrentUserId(userId);
        }
    }

    public User getUserByIdSync(String userId) {
        if (AppConfig.DEMO_MODE) {
            return MockDataManager.getInstance().getUserById(userId);
        }
        return null;
    }

    public void resetDemoData() {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().resetToDefault();
        }
    }

    // ======================== Authentication ========================

    public void registerUser(String email, String password, String fullName, String role,
                             OnRegistrationCompleteListener listener) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().registerUser(email, password, fullName, role, listener);
            return;
        }

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                        String userId = firebaseUser.getUid();

                        User user = new User(userId, fullName, email, role, "", System.currentTimeMillis());

                        firebaseFirestore.collection(Constants.COLLECTION_USERS)
                                .document(userId)
                                .set(user)
                                .addOnCompleteListener(dbTask -> {
                                    if (dbTask.isSuccessful()) {
                                        syncPublicProfile(user);
                                        if (listener != null) listener.onSuccess();
                                    } else {
                                        String err = dbTask.getException() != null ? dbTask.getException().getMessage() : "Failed to save user data";
                                        if (listener != null) listener.onFailure(err);
                                    }
                                });
                    } else {
                        String err = task.getException() != null ? task.getException().getMessage() : "Registration failed";
                        if (listener != null) listener.onFailure(err);
                    }
                });
    }



    public void registerUser(String email, String password, String fullName, String role,
                             OnCompleteListener<Void> listener) {
        registerUser(email, password, fullName, role, new OnRegistrationCompleteListener() {
            @Override
            public void onSuccess() {
                if (listener != null) listener.onComplete(null);
            }

            @Override
            public void onFailure(String errorMessage) {
                if (listener != null) listener.onComplete(null);
            }
        });
    }

    public void loginUser(String email, String password, AuthCallback callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().loginUser(email, password, callback);
            return;
        }

        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                        String userId = firebaseAuth.getCurrentUser().getUid();
                        getUserData(userId, user -> {
                            if (user != null) {
                                if (callback != null) callback.onSuccess(user);
                            } else {
                                if (callback != null) callback.onFailure("Failed to retrieve user data");
                            }
                        });
                    } else {
                        String errorMsg = task.getException() != null ? task.getException().getMessage() : "Login failed";
                        if (callback != null) callback.onFailure(errorMsg);
                    }
                });
    }



    public void loginUser(String email, String password, OnCompleteListener<AuthResult> listener) {
        if (AppConfig.DEMO_MODE) {
            loginUser(email, password, new AuthCallback() {
                @Override
                public void onSuccess(User user) {
                    if (listener != null) listener.onComplete(null);
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (listener != null) listener.onComplete(null);
                }
            });
            return;
        }

        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(listener);
    }

    public FirebaseUser getCurrentUser() {
        return firebaseAuth.getCurrentUser();
    }

    public void getUserData(String userId, OnSuccessListener<User> listener) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getUserData(userId, new DataCallback<User>() {
                @Override
                public void onSuccess(User user) {
                    if (listener != null) listener.onSuccess(user);
                }

                @Override
                public void onError(String message) {
                    if (listener != null) listener.onSuccess(null);
                }
            });
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null && userId != null && userId.equals(getCurrentUserId())) {
                            if (user.getUserId() == null || user.getUserId().trim().isEmpty()) {
                                user.setUserId(userId);
                            }
                            syncPublicProfile(user);
                        }
                        if (listener != null) {
                            listener.onSuccess(user);
                        }
                    } else {
                        if (listener != null) {
                            listener.onSuccess(null);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (listener != null) {
                        listener.onSuccess(null);
                    }
                });
    }



    public void getUserProfile(String userId, DataCallback<User> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getUserData(userId, callback);
            return;
        }

        getUserData(userId, (OnSuccessListener<User>) user -> {
            if (callback != null) {
                if (user != null) callback.onSuccess(user);
                else callback.onError("User not found");
            }
        });
    }

    public void updateUserProfile(String userId, Map<String, Object> updates,
                                  OnCompleteListener<Void> listener) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().updateUserProfile(userId, updates, new DataCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    if (listener != null) listener.onComplete(null);
                }
            });
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .update(updates)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && userId != null) {
                        lastSyncedPublicProfileKeys.remove(userId);
                        getUserData(userId, unused -> {
                            // syncPublicProfile runs inside getUserData for the current user
                        });
                    }
                    if (listener != null) listener.onComplete(task);
                });
    }

    public void updateUserProfile(String userId, Map<String, Object> updates,
                                  DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().updateUserProfile(userId, updates, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    if (userId != null) {
                        lastSyncedPublicProfileKeys.remove(userId);
                        getUserData(userId, unused -> {
                            // syncPublicProfile runs inside getUserData for the current user
                        });
                    }
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    /**
     * Syncs strictly non-PII display fields (userId, fullName, role, profilePicUrl, updatedAt)
     * to public_profiles/{userId} so teachers and students see real names without exposing email PII
     * or requiring Cloud Functions on the Spark plan.
     */
    private void syncPublicProfile(User user) {
        if (demoMode || firebaseFirestore == null || user == null) {
            return;
        }
        String uid = user.getUserId();
        if (uid == null || uid.trim().isEmpty()) {
            return;
        }
        uid = uid.trim();
        String currentUid = getCurrentUserId();
        if (currentUid == null || !currentUid.equals(uid)) {
            return;
        }
        String rawName = user.getFullName() != null ? user.getFullName() : user.getName();
        String fullName = rawName != null ? rawName.trim() : "";
        if (fullName.isEmpty()) {
            return;
        }
        if (fullName.length() > 100) {
            fullName = fullName.substring(0, 100);
        }
        String role = user.getRole() != null ? user.getRole().trim().toLowerCase(Locale.ROOT) : "";
        if (!Constants.ROLE_STUDENT.equals(role) && !Constants.ROLE_TEACHER.equals(role)) {
            return;
        }
        String rawPic = user.getProfilePicUrl();
        String safePic = "";
        if (rawPic != null) {
            String trimmedPic = rawPic.trim();
            if ((trimmedPic.startsWith("https://") || trimmedPic.startsWith("http://"))
                    && trimmedPic.length() <= 2048) {
                safePic = trimmedPic;
            }
        }

        String signature = uid + "|" + fullName + "|" + role + "|" + safePic;
        if (signature.equals(lastSyncedPublicProfileKeys.get(uid))) {
            return;
        }
        lastSyncedPublicProfileKeys.put(uid, signature);

        Map<String, Object> publicProfile = new HashMap<>();
        publicProfile.put("userId", uid);
        publicProfile.put(Constants.FIELD_TEACHER_NAME, fullName);
        publicProfile.put("role", role);
        publicProfile.put(Constants.FIELD_PROFILE_PIC_URL, safePic);
        publicProfile.put(Constants.FIELD_UPDATED_AT, System.currentTimeMillis());

        final String targetUid = uid;
        firebaseFirestore.collection(Constants.COLLECTION_PUBLIC_PROFILES)
                .document(targetUid)
                .set(publicProfile)
                .addOnFailureListener(e -> {
                    lastSyncedPublicProfileKeys.remove(targetUid);
                    Log.w(TAG, "Failed to sync public profile for " + targetUid + ": " + e.getMessage());
                });
    }

    public void getDisplayProfile(String userId, DataCallback<User> callback) {
        if (callback == null) {
            return;
        }
        if (userId == null || userId.trim().isEmpty()) {
            callback.onError("User ID is required");
            return;
        }
        String uid = userId.trim();
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getUserData(uid, callback);
            return;
        }
        if (uid.equals(getCurrentUserId())) {
            getUserProfile(uid, callback);
            return;
        }
        firebaseFirestore.collection(Constants.COLLECTION_PUBLIC_PROFILES)
                .document(uid)
                .get()
                .addOnSuccessListener(snap -> {
                    if (snap != null && snap.exists()) {
                        User user = toDisplayUser(uid, snap, 0L);
                        if (user != null) {
                            callback.onSuccess(user);
                            return;
                        }
                    }
                    callback.onError("Profile not found");
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void getDisplayProfiles(List<String> userIds, DataCallback<Map<String, User>> callback) {
        if (callback == null) {
            return;
        }
        if (userIds == null || userIds.isEmpty()) {
            callback.onSuccess(new HashMap<>());
            return;
        }
        Set<String> uniqueIds = new LinkedHashSet<>();
        for (String id : userIds) {
            if (id != null && !id.trim().isEmpty()) {
                uniqueIds.add(id.trim());
            }
        }
        if (uniqueIds.isEmpty()) {
            callback.onSuccess(new HashMap<>());
            return;
        }
        Map<String, User> results = new ConcurrentHashMap<>();
        AtomicInteger remaining = new AtomicInteger(uniqueIds.size());
        for (String uid : uniqueIds) {
            getDisplayProfile(uid, new DataCallback<User>() {
                @Override
                public void onSuccess(User user) {
                    if (user != null) {
                        results.put(uid, user);
                    }
                    if (remaining.decrementAndGet() == 0) {
                        callback.onSuccess(new HashMap<>(results));
                    }
                }

                @Override
                public void onError(String message) {
                    if (remaining.decrementAndGet() == 0) {
                        callback.onSuccess(new HashMap<>(results));
                    }
                }
            });
        }
    }

    private User toDisplayUser(String userId, DocumentSnapshot snap, long fallbackCreatedAt) {
        String fullName = snap.getString(Constants.FIELD_TEACHER_NAME);
        if (fullName == null || fullName.trim().isEmpty()) {
            return null;
        }
        String role = snap.getString("role");
        String pic = snap.getString(Constants.FIELD_PROFILE_PIC_URL);
        Long updatedAt = snap.getLong(Constants.FIELD_UPDATED_AT);
        return new User(
                userId,
                fullName.trim(),
                "",
                role != null && !role.trim().isEmpty() ? role.trim() : Constants.ROLE_STUDENT,
                pic != null ? pic : "",
                updatedAt != null ? updatedAt : fallbackCreatedAt
        );
    }

    // ======================== Classrooms ========================

    public void createClassroom(Classroom classroom, OnCompleteListener<Void> listener) {
        createClassroom(classroom, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (listener != null) listener.onComplete(null);
            }

            @Override
            public void onError(String message) {
                if (listener != null) listener.onComplete(null);
            }
        });
    }

    public void createClassroom(Classroom classroom, DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().createClassroom(classroom, callback);
            return;
        }

        String classroomId = classroom.getClassroomId();
        if (classroomId == null || classroomId.isEmpty()) {
            classroomId = firebaseFirestore.collection(Constants.COLLECTION_CLASSROOMS).document().getId();
            classroom.setClassroomId(classroomId);
        }

        firebaseFirestore.collection(Constants.COLLECTION_CLASSROOMS)
                .document(classroomId)
                .set(classroom)
                .addOnSuccessListener(aVoid -> {
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onFailure(e);
                });
    }

    public void getClassroom(String classroomId, DataCallback<Classroom> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getClassroom(classroomId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_CLASSROOMS)
                .document(classroomId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Classroom classroom = documentSnapshot.toObject(Classroom.class);
                        if (callback != null) callback.onSuccess(classroom);
                    } else {
                        if (callback != null) callback.onFailure(new Exception("Classroom not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onFailure(e);
                });
    }

    public void getTeacherClassrooms(String teacherId,
                                     OnSuccessListener<List<Classroom>> listener) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getTeacherClassrooms(teacherId, new DataCallback<List<Classroom>>() {
                @Override
                public void onSuccess(List<Classroom> result) {
                    if (listener != null) listener.onSuccess(result);
                }
            });
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_CLASSROOMS)
                .whereEqualTo(Constants.FIELD_TEACHER_ID, teacherId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Classroom> classrooms = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Classroom classroom = document.toObject(Classroom.class);
                        classrooms.add(classroom);
                    }
                    if (listener != null) {
                        listener.onSuccess(classrooms);
                    }
                });
    }



    public void getStudentClassrooms(String studentId,
                                     OnSuccessListener<List<Classroom>> listener) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getStudentClassrooms(studentId, new DataCallback<List<Classroom>>() {
                @Override
                public void onSuccess(List<Classroom> result) {
                    if (listener != null) listener.onSuccess(result);
                }
            });
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_CLASSROOM_MEMBERS)
                .whereEqualTo(Constants.FIELD_STUDENT_ID, studentId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<String> classroomIds = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        ClassroomMember member = document.toObject(ClassroomMember.class);
                        String status = member.getStatus();
                        if (status == null || status.trim().isEmpty()
                                || "active".equalsIgnoreCase(status.trim())) {
                            if (member.getClassroomId() != null && !member.getClassroomId().trim().isEmpty()) {
                                classroomIds.add(member.getClassroomId());
                            }
                        }
                    }

                    if (classroomIds.isEmpty()) {
                        if (listener != null) {
                            listener.onSuccess(new ArrayList<>());
                        }
                        return;
                    }

                    List<Classroom> classrooms = new ArrayList<>();
                    final int[] remaining = {classroomIds.size()};

                    for (String classroomId : classroomIds) {
                        firebaseFirestore.collection(Constants.COLLECTION_CLASSROOMS)
                                .document(classroomId)
                                .get()
                                .addOnSuccessListener(documentSnapshot -> {
                                    if (documentSnapshot.exists()) {
                                        Classroom classroom = documentSnapshot.toObject(Classroom.class);
                                        classrooms.add(classroom);
                                    }
                                    remaining[0]--;
                                    if (remaining[0] == 0 && listener != null) {
                                        listener.onSuccess(classrooms);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    remaining[0]--;
                                    if (remaining[0] == 0 && listener != null) {
                                        listener.onSuccess(classrooms);
                                    }
                                });
                    }
                });
    }

    public void getStudentClassroomsWithCallback(String studentId, DataCallback<List<Classroom>> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getStudentClassrooms(studentId, callback);
            return;
        }

        getStudentClassrooms(studentId, (OnSuccessListener<List<Classroom>>) classrooms -> {
            if (callback != null) callback.onSuccess(classrooms);
        });
    }



    public void joinClassroom(String classroomCode, String studentId,
                              OnCompleteListener<Void> listener) {
        joinClassroom(classroomCode, studentId, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (listener != null) listener.onComplete(null);
            }

            @Override
            public void onError(String message) {
                if (listener != null) listener.onComplete(null);
            }
        });
    }

    public void joinClassroom(String classroomCode, String studentId, DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().joinClassroom(classroomCode, studentId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_CLASSROOMS)
                .whereEqualTo(Constants.FIELD_CLASSROOM_CODE, classroomCode)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot classroomDoc = queryDocumentSnapshots.getDocuments().get(0);
                        Classroom classroom = classroomDoc.toObject(Classroom.class);

                        if (classroom != null) {
                            String membershipId = firebaseFirestore
                                     .collection(Constants.COLLECTION_CLASSROOM_MEMBERS)
                                    .document().getId();

                            ClassroomMember member = new ClassroomMember(
                                    membershipId,
                                    classroom.getClassroomId(),
                                    studentId,
                                    "active",
                                    System.currentTimeMillis()
                            );

                            firebaseFirestore.collection(Constants.COLLECTION_CLASSROOM_MEMBERS)
                                    .document(membershipId)
                                    .set(member)
                                    .addOnSuccessListener(aVoid -> {
                                        if (callback != null) callback.onSuccess(null);
                                    })
                                    .addOnFailureListener(e -> {
                                        if (callback != null) callback.onFailure(e);
                                    });
                        } else {
                            if (callback != null) callback.onFailure(new Exception("Classroom not found"));
                        }
                    } else {
                        if (callback != null) callback.onFailure(new Exception("Invalid classroom code"));
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onFailure(e);
                });
    }

    public void getClassroomByCode(String code, OnSuccessListener<Classroom> listener) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getClassroomByCode(code, new DataCallback<Classroom>() {
                @Override
                public void onSuccess(Classroom result) {
                    if (listener != null) listener.onSuccess(result);
                }
            });
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_CLASSROOMS)
                .whereEqualTo(Constants.FIELD_CLASSROOM_CODE, code)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        Classroom classroom = queryDocumentSnapshots.getDocuments()
                                .get(0).toObject(Classroom.class);
                        if (listener != null) {
                            listener.onSuccess(classroom);
                        }
                    } else {
                        if (listener != null) {
                            listener.onSuccess(null);
                        }
                    }
                });
    }



    public void getClassroomMembers(String classroomId,
                                    OnSuccessListener<List<User>> listener) {
        getClassroomMembers(classroomId, new DataCallback<List<User>>() {
            @Override
            public void onSuccess(List<User> result) {
                if (listener != null) listener.onSuccess(result);
            }
        });
    }

    public void getClassroomMembers(String classroomId, DataCallback<List<User>> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getClassroomMembers(classroomId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_CLASSROOM_MEMBERS)
                .whereEqualTo(Constants.FIELD_CLASSROOM_ID, classroomId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<User> users = new ArrayList<>();
                    Map<String, Long> studentJoinedMap = new LinkedHashMap<>();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        ClassroomMember member = document.toObject(ClassroomMember.class);
                        String status = member.getStatus();
                        boolean isActive = status == null || status.trim().isEmpty()
                                || "active".equalsIgnoreCase(status.trim());
                        String sid = member.getStudentId();
                        if (isActive && sid != null && !sid.trim().isEmpty()) {
                            studentJoinedMap.putIfAbsent(sid.trim(), member.getJoinedAt());
                        }
                    }

                    if (studentJoinedMap.isEmpty()) {
                        if (callback != null) {
                            callback.onSuccess(users);
                        }
                        return;
                    }

                    final int[] remaining = {studentJoinedMap.size()};
                    final String currentUid = getCurrentUserId();

                    for (Map.Entry<String, Long> entry : studentJoinedMap.entrySet()) {
                        String studentId = entry.getKey();
                        long joinedAt = entry.getValue() != null ? entry.getValue() : 0L;

                        Runnable finishOne = () -> {
                            remaining[0]--;
                            if (remaining[0] == 0 && callback != null) {
                                callback.onSuccess(users);
                            }
                        };

                        if (studentId.equals(currentUid)) {
                            firebaseFirestore.collection(Constants.COLLECTION_USERS)
                                    .document(studentId)
                                    .get()
                                    .addOnSuccessListener(doc -> {
                                        User user = doc.exists() ? doc.toObject(User.class) : null;
                                        if (user != null) {
                                            if (user.getUserId() == null || user.getUserId().trim().isEmpty()) {
                                                user.setUserId(studentId);
                                            }
                                            syncPublicProfile(user);
                                            users.add(user);
                                        } else {
                                            users.add(new User(studentId, "Student", "", Constants.ROLE_STUDENT, "", joinedAt));
                                        }
                                        finishOne.run();
                                    })
                                    .addOnFailureListener(e -> {
                                        users.add(new User(studentId, "Student", "", Constants.ROLE_STUDENT, "", joinedAt));
                                        finishOne.run();
                                    });
                            continue;
                        }

                        firebaseFirestore.collection(Constants.COLLECTION_PUBLIC_PROFILES)
                                .document(studentId)
                                .get()
                                .addOnSuccessListener(documentSnapshot -> {
                                    User user = documentSnapshot.exists()
                                            ? toDisplayUser(studentId, documentSnapshot, joinedAt)
                                            : null;
                                    if (user != null) {
                                        users.add(user);
                                        finishOne.run();
                                    } else {
                                        resolveStudentNameFromDirectMessages(
                                                classroomId, studentId, currentUid, joinedAt, users, finishOne);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.w(TAG, "Unable to read public profile for " + studentId + ": " + e.getMessage());
                                    resolveStudentNameFromDirectMessages(
                                            classroomId, studentId, currentUid, joinedAt, users, finishOne);
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to load classroom members: " + e.getMessage());
                    if (callback != null) {
                        callback.onFailure(e);
                    }
                });
    }

    private void resolveStudentNameFromDirectMessages(
            String classroomId,
            String studentId,
            String currentUid,
            long joinedAt,
            List<User> users,
            Runnable finishOne) {
        if (currentUid == null || currentUid.trim().isEmpty() || currentUid.equals(studentId)) {
            users.add(new User(studentId, "Student", "", Constants.ROLE_STUDENT, "", joinedAt));
            finishOne.run();
            return;
        }
        String threadId = DirectMessage.buildThreadId(classroomId, studentId, currentUid);
        firebaseFirestore.collection(Constants.COLLECTION_DIRECT_MESSAGES)
                .whereEqualTo(Constants.FIELD_THREAD_ID, threadId)
                .whereEqualTo("receiverId", currentUid)
                .limit(10)
                .get()
                .addOnSuccessListener(msgSnapshots -> {
                    String foundName = null;
                    for (QueryDocumentSnapshot msgDoc : msgSnapshots) {
                        String senderName = msgDoc.getString("senderName");
                        if (senderName != null && !senderName.trim().isEmpty()) {
                            foundName = senderName.trim();
                            break;
                        }
                    }
                    users.add(new User(
                            studentId,
                            foundName != null ? foundName : "Student",
                            "",
                            Constants.ROLE_STUDENT,
                            "",
                            joinedAt));
                    finishOne.run();
                })
                .addOnFailureListener(err -> {
                    users.add(new User(studentId, "Student", "", Constants.ROLE_STUDENT, "", joinedAt));
                    finishOne.run();
                });
    }



    // ======================== Assignments ========================

    public void createAssignment(Assignment assignment, OnCompleteListener<Void> listener) {
        createAssignment(assignment, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (listener != null) listener.onComplete(null);
            }

            @Override
            public void onError(String message) {
                if (listener != null) listener.onComplete(null);
            }
        });
    }

    public void createAssignment(Assignment assignment, DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().createAssignment(assignment, callback);
            return;
        }

        String assignmentId = assignment.getAssignmentId();
        if (assignmentId == null || assignmentId.isEmpty()) {
            assignmentId = firebaseFirestore.collection(Constants.COLLECTION_ASSIGNMENTS).document().getId();
            assignment.setAssignmentId(assignmentId);
        }

        firebaseFirestore.collection(Constants.COLLECTION_ASSIGNMENTS)
                .document(assignmentId)
                .set(assignment)
                .addOnSuccessListener(aVoid -> {
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public void getAssignments(String classroomId,
                               OnSuccessListener<List<Assignment>> listener) {
        getAssignments(classroomId, new DataCallback<List<Assignment>>() {
            @Override
            public void onSuccess(List<Assignment> result) {
                if (listener != null) listener.onSuccess(result);
            }
        });
    }

    public void getAssignments(String classroomId, DataCallback<List<Assignment>> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getAssignments(classroomId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_ASSIGNMENTS)
                .whereEqualTo(Constants.FIELD_CLASSROOM_ID, classroomId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Assignment> assignments = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Assignment assignment = document.toObject(Assignment.class);
                        assignments.add(assignment);
                    }
                    if (callback != null) {
                        callback.onSuccess(assignments);
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public void getUpcomingAssignmentsCallback(String studentId, DataCallback<List<Assignment>> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getUpcomingAssignments(studentId, callback);
            return;
        }

        getStudentClassroomsWithCallback(studentId, new DataCallback<List<Classroom>>() {
            @Override
            public void onSuccess(List<Classroom> classrooms) {
                if (classrooms == null || classrooms.isEmpty()) {
                    if (callback != null) callback.onSuccess(new ArrayList<>());
                    return;
                }
                List<String> classroomIds = new ArrayList<>();
                for (Classroom c : classrooms) {
                    if (c != null && c.getClassroomId() != null && !c.getClassroomId().trim().isEmpty()) {
                        classroomIds.add(c.getClassroomId().trim());
                    }
                }
                if (classroomIds.isEmpty()) {
                    if (callback != null) callback.onSuccess(new ArrayList<>());
                    return;
                }

                // Firestore whereIn supports max 10 values per query; chunk safely.
                int batchSize = 10;
                List<List<String>> chunks = new ArrayList<>();
                for (int i = 0; i < classroomIds.size(); i += batchSize) {
                    chunks.add(classroomIds.subList(i, Math.min(i + batchSize, classroomIds.size())));
                }

                long now = System.currentTimeMillis();
                List<Assignment> mergedUpcoming = Collections.synchronizedList(new ArrayList<>());
                AtomicInteger remainingChunks = new AtomicInteger(chunks.size());
                AtomicReference<String> firstError = new AtomicReference<>();

                for (List<String> chunk : chunks) {
                    firebaseFirestore.collection(Constants.COLLECTION_ASSIGNMENTS)
                            .whereIn(Constants.FIELD_CLASSROOM_ID, chunk)
                            .get()
                            .addOnSuccessListener(queryDocumentSnapshots -> {
                                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                                    Assignment a = document.toObject(Assignment.class);
                                    if (a != null && a.getDueDate() > now) {
                                        mergedUpcoming.add(a);
                                    }
                                }
                                if (remainingChunks.decrementAndGet() == 0 && callback != null) {
                                    if (firstError.get() != null && mergedUpcoming.isEmpty()) {
                                        callback.onError(firstError.get());
                                    } else {
                                        List<Assignment> sorted;
                                        synchronized (mergedUpcoming) {
                                            sorted = new ArrayList<>(mergedUpcoming);
                                        }
                                        sorted.sort(Comparator.comparingLong(Assignment::getDueDate));
                                        callback.onSuccess(sorted);
                                    }
                                }
                            })
                            .addOnFailureListener(e -> {
                                firstError.compareAndSet(null, e.getMessage());
                                if (remainingChunks.decrementAndGet() == 0 && callback != null) {
                                    if (firstError.get() != null && mergedUpcoming.isEmpty()) {
                                        callback.onError(firstError.get());
                                    } else {
                                        List<Assignment> sorted;
                                        synchronized (mergedUpcoming) {
                                            sorted = new ArrayList<>(mergedUpcoming);
                                        }
                                        sorted.sort(Comparator.comparingLong(Assignment::getDueDate));
                                        callback.onSuccess(sorted);
                                    }
                                }
                            });
                }
            }

            @Override
            public void onFailure(Exception e) {
                if (callback != null) callback.onError(e.getMessage());
            }
        });
    }

    public void getUpcomingAssignments(String studentId, OnSuccessListener<List<Assignment>> listener) {
        getUpcomingAssignmentsCallback(studentId, new DataCallback<List<Assignment>>() {
            @Override
            public void onSuccess(List<Assignment> result) {
                if (listener != null) listener.onSuccess(result);
            }
        });
    }

    public void getAllAssignmentsForStudent(String studentId, DataCallback<List<Assignment>> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getAllAssignmentsForStudent(studentId, callback);
            return;
        }
        if (studentId == null || studentId.trim().isEmpty()) {
            if (callback != null) callback.onError("Student ID is required");
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_CLASSROOM_MEMBERS)
                .whereEqualTo(Constants.FIELD_STUDENT_ID, studentId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Set<String> classroomIdSet = new LinkedHashSet<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        ClassroomMember member = document.toObject(ClassroomMember.class);
                        String cid = member.getClassroomId();
                        String status = member.getStatus();
                        boolean isActive = status == null || status.trim().isEmpty()
                                || "active".equalsIgnoreCase(status.trim());
                        if (isActive && cid != null && !cid.trim().isEmpty()) {
                            classroomIdSet.add(cid.trim());
                        }
                    }

                    if (classroomIdSet.isEmpty()) {
                        if (callback != null) callback.onSuccess(new ArrayList<>());
                        return;
                    }

                    List<String> classroomIds = new ArrayList<>(classroomIdSet);
                    int batchSize = 10;
                    List<List<String>> chunks = new ArrayList<>();
                    for (int i = 0; i < classroomIds.size(); i += batchSize) {
                        chunks.add(classroomIds.subList(i, Math.min(i + batchSize, classroomIds.size())));
                    }

                    List<Assignment> merged = Collections.synchronizedList(new ArrayList<>());
                    AtomicInteger remaining = new AtomicInteger(chunks.size());
                    AtomicReference<String> firstError = new AtomicReference<>();

                    for (List<String> chunk : chunks) {
                        firebaseFirestore.collection(Constants.COLLECTION_ASSIGNMENTS)
                                .whereIn(Constants.FIELD_CLASSROOM_ID, chunk)
                                .get()
                                .addOnSuccessListener(assignmentSnapshots -> {
                                    for (QueryDocumentSnapshot doc : assignmentSnapshots) {
                                        Assignment assignment = doc.toObject(Assignment.class);
                                        if (assignment.getAssignmentId() == null || assignment.getAssignmentId().isEmpty()) {
                                            assignment.setAssignmentId(doc.getId());
                                        }
                                        merged.add(assignment);
                                    }
                                    if (remaining.decrementAndGet() == 0 && callback != null) {
                                        finishMergedAssignmentsCallback(merged, firstError.get(), callback);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    firstError.compareAndSet(null, e.getMessage() != null ? e.getMessage() : "Failed to load assignments");
                                    if (remaining.decrementAndGet() == 0 && callback != null) {
                                        finishMergedAssignmentsCallback(merged, firstError.get(), callback);
                                    }
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    private void finishMergedAssignmentsCallback(List<Assignment> merged, String error,
                                                 DataCallback<List<Assignment>> callback) {
        if (error != null && merged.isEmpty()) {
            callback.onError(error);
            return;
        }
        List<Assignment> result;
        synchronized (merged) {
            result = new ArrayList<>(merged);
        }
        MockDataManager.sortAssignmentsByDueDate(result);
        callback.onSuccess(result);
    }

    public void scheduleAssignmentReminder(Reminder reminder, DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().scheduleAssignmentReminder(reminder, callback);
            return;
        }
        if (reminder == null || reminder.getReminderTime() <= System.currentTimeMillis()) {
            if (callback != null) callback.onError("Reminder time must be in the future");
            return;
        }

        String reminderId = reminder.getReminderId();
        if (reminderId == null || reminderId.trim().isEmpty()) {
            reminderId = firebaseFirestore.collection(Constants.COLLECTION_REMINDERS).document().getId();
            reminder.setReminderId(reminderId);
        }
        if (reminder.getStudentId() == null || reminder.getStudentId().trim().isEmpty()) {
            reminder.setStudentId(getCurrentUserId());
        }
        reminder.setStatus(Constants.REMINDER_STATUS_PENDING);
        if (reminder.getCreatedAt() <= 0) {
            reminder.setCreatedAt(System.currentTimeMillis());
        }

        firebaseFirestore.collection(Constants.COLLECTION_REMINDERS)
                .document(reminderId)
                .set(reminder)
                .addOnSuccessListener(aVoid -> {
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public void getAssignmentById(String assignmentId, DataCallback<Assignment> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getAssignmentById(assignmentId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_ASSIGNMENTS)
                .document(assignmentId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Assignment assignment = documentSnapshot.toObject(Assignment.class);
                        if (callback != null) callback.onSuccess(assignment);
                    } else {
                        if (callback != null) callback.onError("Assignment not found");
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    // ======================== Submissions ========================

    public void submitAssignment(Submission submission, OnCompleteListener<Void> listener) {
        submitAssignment(submission, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (listener != null) listener.onComplete(null);
            }

            @Override
            public void onError(String message) {
                if (listener != null) listener.onComplete(null);
            }
        });
    }

    public void submitAssignment(Submission submission, DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().submitAssignment(submission, callback);
            return;
        }

        String submissionId = submission.getSubmissionId();
        if (submissionId == null || submissionId.isEmpty()) {
            submissionId = firebaseFirestore.collection(Constants.COLLECTION_SUBMISSIONS).document().getId();
            submission.setSubmissionId(submissionId);
        }
        if (submission.getSubmittedAt() == 0) {
            submission.setSubmittedAt(System.currentTimeMillis());
        }
        if (submission.getSubmissionStatus() == null) {
            submission.setSubmissionStatus(Constants.STATUS_SUBMITTED);
        }

        firebaseFirestore.collection(Constants.COLLECTION_SUBMISSIONS)
                .document(submissionId)
                .set(submission)
                .addOnSuccessListener(aVoid -> {
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public void getSubmission(String assignmentId, String studentId,
                              OnSuccessListener<Submission> listener) {
        getSubmission(assignmentId, studentId, new DataCallback<Submission>() {
            @Override
            public void onSuccess(Submission result) {
                if (listener != null) listener.onSuccess(result);
            }
        });
    }

    public void getSubmission(String assignmentId, String studentId, DataCallback<Submission> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getSubmission(assignmentId, studentId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_SUBMISSIONS)
                .whereEqualTo(Constants.FIELD_ASSIGNMENT_ID, assignmentId)
                .whereEqualTo(Constants.FIELD_STUDENT_ID, studentId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        Submission submission = queryDocumentSnapshots.getDocuments()
                                .get(0).toObject(Submission.class);
                        if (callback != null) {
                            callback.onSuccess(submission);
                        }
                    } else {
                        if (callback != null) {
                            callback.onSuccess(null);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public void getSubmissionById(String submissionId, DataCallback<Submission> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getSubmissionById(submissionId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_SUBMISSIONS)
                .document(submissionId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Submission submission = documentSnapshot.toObject(Submission.class);
                        if (callback != null) callback.onSuccess(submission);
                    } else {
                        if (callback != null) callback.onError("Submission not found");
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public void getSubmissions(String assignmentId,
                               OnSuccessListener<List<Submission>> listener) {
        getSubmissions(assignmentId, new DataCallback<List<Submission>>() {
            @Override
            public void onSuccess(List<Submission> result) {
                if (listener != null) listener.onSuccess(result);
            }
        });
    }

    public void getSubmissions(String assignmentId, DataCallback<List<Submission>> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getSubmissions(assignmentId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_SUBMISSIONS)
                .whereEqualTo(Constants.FIELD_ASSIGNMENT_ID, assignmentId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Submission> submissions = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Submission submission = document.toObject(Submission.class);
                        submissions.add(submission);
                    }
                    if (callback != null) {
                        callback.onSuccess(submissions);
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public void gradeSubmission(String submissionId, int marks, String feedback,
                                OnCompleteListener<Void> listener) {
        gradeSubmission(submissionId, marks, feedback, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (listener != null) listener.onComplete(null);
            }

            @Override
            public void onError(String message) {
                if (listener != null) listener.onComplete(null);
            }
        });
    }

    public void gradeSubmission(String submissionId, int marks, String feedback, DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().gradeSubmission(submissionId, marks, feedback, callback);
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put(Constants.FIELD_MARKS, marks);
        updates.put(Constants.FIELD_FEEDBACK, feedback);
        updates.put(Constants.FIELD_SUBMISSION_STATUS, Constants.STATUS_GRADED);
        updates.put(Constants.FIELD_GRADED_AT, System.currentTimeMillis());

        firebaseFirestore.collection(Constants.COLLECTION_SUBMISSIONS)
                .document(submissionId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    // ======================== Announcements ========================

    public void createAnnouncement(Announcement announcement,
                                   OnCompleteListener<Void> listener) {
        createAnnouncement(announcement, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (listener != null) listener.onComplete(null);
            }

            @Override
            public void onError(String message) {
                if (listener != null) listener.onComplete(null);
            }
        });
    }

    public void createAnnouncement(Announcement announcement, DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().createAnnouncement(announcement, callback);
            return;
        }

        String announcementId = announcement.getAnnouncementId();
        if (announcementId == null || announcementId.isEmpty()) {
            announcementId = firebaseFirestore.collection(Constants.COLLECTION_ANNOUNCEMENTS).document().getId();
            announcement.setAnnouncementId(announcementId);
        }
        if (announcement.getCreatedAt() == 0) {
            announcement.setCreatedAt(System.currentTimeMillis());
        }

        firebaseFirestore.collection(Constants.COLLECTION_ANNOUNCEMENTS)
                .document(announcementId)
                .set(announcement)
                .addOnSuccessListener(aVoid -> {
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public void getAnnouncements(String classroomId,
                                 OnSuccessListener<List<Announcement>> listener) {
        getAnnouncements(classroomId, new DataCallback<List<Announcement>>() {
            @Override
            public void onSuccess(List<Announcement> result) {
                if (listener != null) listener.onSuccess(result);
            }
        });
    }

    public void getAnnouncements(String classroomId, DataCallback<List<Announcement>> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getAnnouncements(classroomId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_ANNOUNCEMENTS)
                .whereEqualTo(Constants.FIELD_CLASSROOM_ID, classroomId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Announcement> announcements = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Announcement announcement = document.toObject(Announcement.class);
                        announcements.add(announcement);
                    }
                    if (callback != null) {
                        callback.onSuccess(announcements);
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    // ======================== Learning Materials ========================

    public void uploadMaterial(LearningMaterial material,
                               OnCompleteListener<Void> listener) {
        uploadMaterial(material, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (listener != null) listener.onComplete(null);
            }

            @Override
            public void onError(String message) {
                if (listener != null) listener.onComplete(null);
            }
        });
    }

    public void uploadMaterial(LearningMaterial material, DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().uploadMaterial(material, callback);
            return;
        }

        String materialId = material.getMaterialId();
        if (materialId == null || materialId.isEmpty()) {
            materialId = firebaseFirestore.collection(Constants.COLLECTION_LEARNING_MATERIALS).document().getId();
            material.setMaterialId(materialId);
        }
        if (material.getUploadedAt() == 0) {
            material.setUploadedAt(System.currentTimeMillis());
        }

        firebaseFirestore.collection(Constants.COLLECTION_LEARNING_MATERIALS)
                .document(materialId)
                .set(material)
                .addOnSuccessListener(aVoid -> {
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public void getMaterials(String classroomId,
                             OnSuccessListener<List<LearningMaterial>> listener) {
        getMaterials(classroomId, new DataCallback<List<LearningMaterial>>() {
            @Override
            public void onSuccess(List<LearningMaterial> result) {
                if (listener != null) listener.onSuccess(result);
            }
        });
    }

    public void getMaterials(String classroomId, DataCallback<List<LearningMaterial>> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().getMaterials(classroomId, callback);
            return;
        }

        firebaseFirestore.collection(Constants.COLLECTION_LEARNING_MATERIALS)
                .whereEqualTo(Constants.FIELD_CLASSROOM_ID, classroomId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<LearningMaterial> materials = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        LearningMaterial material = document.toObject(LearningMaterial.class);
                        materials.add(material);
                    }
                    if (callback != null) {
                        callback.onSuccess(materials);
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    // ======================== Private Direct Messaging ========================

    public void sendDirectMessage(DirectMessage message, DataCallback<Void> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().sendDirectMessage(message, callback);
            return;
        }

        String messageId = message.getMessageId();
        if (messageId == null || messageId.isEmpty()) {
            messageId = firebaseFirestore.collection(Constants.COLLECTION_DIRECT_MESSAGES).document().getId();
            message.setMessageId(messageId);
        }
        if (message.getTimestamp() == 0) {
            message.setTimestamp(System.currentTimeMillis());
        }

        firebaseFirestore.collection(Constants.COLLECTION_DIRECT_MESSAGES)
                .document(messageId)
                .set(message)
                .addOnSuccessListener(aVoid -> {
                    if (callback != null) callback.onSuccess(null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
    }

    public ListenerRegistration listenToDirectMessages(String threadId, DataCallback<List<DirectMessage>> callback) {
        if (AppConfig.DEMO_MODE) {
            return MockDataManager.getInstance().listenToDirectMessages(threadId, callback);
        }

        String currentUid = getCurrentUserId();
        if (threadId == null || threadId.trim().isEmpty()
                || currentUid == null || currentUid.trim().isEmpty()) {
            if (callback != null) {
                callback.onError("User must be signed in to read messages");
            }
            return () -> {};
        }

        // Firestore rules require senderId == uid OR receiverId == uid on every query.
        // Run two scoped queries (sent + received) and merge by messageId sorted by timestamp.
        final Map<String, DirectMessage> sentMessages = new ConcurrentHashMap<>();
        final Map<String, DirectMessage> receivedMessages = new ConcurrentHashMap<>();
        final boolean[] sentLoaded = {false};
        final boolean[] receivedLoaded = {false};

        Runnable emitMerged = () -> {
            if (callback == null || (!sentLoaded[0] && !receivedLoaded[0])) {
                return;
            }
            Map<String, DirectMessage> merged = new HashMap<>(sentMessages);
            merged.putAll(receivedMessages);
            List<DirectMessage> sorted = new ArrayList<>(merged.values());
            sorted.sort(Comparator.comparingLong(DirectMessage::getTimestamp));
            callback.onSuccess(sorted);
        };

        ListenerRegistration sentReg = firebaseFirestore.collection(Constants.COLLECTION_DIRECT_MESSAGES)
                .whereEqualTo(Constants.FIELD_THREAD_ID, threadId)
                .whereEqualTo("senderId", currentUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.w(TAG, "Sent messages listener error: " + error.getMessage());
                        if (callback != null) callback.onError(error.getMessage());
                        return;
                    }
                    sentMessages.clear();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            DirectMessage msg = doc.toObject(DirectMessage.class);
                            if (msg != null) {
                                String key = (msg.getMessageId() != null && !msg.getMessageId().isEmpty())
                                        ? msg.getMessageId() : doc.getId();
                                sentMessages.put(key, msg);
                            }
                        }
                    }
                    sentLoaded[0] = true;
                    emitMerged.run();
                });

        ListenerRegistration receivedReg = firebaseFirestore.collection(Constants.COLLECTION_DIRECT_MESSAGES)
                .whereEqualTo(Constants.FIELD_THREAD_ID, threadId)
                .whereEqualTo("receiverId", currentUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.w(TAG, "Received messages listener error: " + error.getMessage());
                        if (callback != null) callback.onError(error.getMessage());
                        return;
                    }
                    receivedMessages.clear();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            DirectMessage msg = doc.toObject(DirectMessage.class);
                            if (msg != null) {
                                String key = (msg.getMessageId() != null && !msg.getMessageId().isEmpty())
                                        ? msg.getMessageId() : doc.getId();
                                receivedMessages.put(key, msg);
                            }
                        }
                    }
                    receivedLoaded[0] = true;
                    emitMerged.run();
                });

        return () -> {
            sentReg.remove();
            receivedReg.remove();
        };
    }

    // ======================== File Upload ========================

    public void uploadFile(Uri fileUri, String storagePath,
                           OnSuccessListener<String> listener) {
        uploadFile(fileUri, storagePath, new DataCallback<String>() {
            @Override
            public void onSuccess(String result) {
                if (listener != null) listener.onSuccess(result);
            }
        });
    }

    public void uploadFile(Uri fileUri, String storagePath, DataCallback<String> callback) {
        if (AppConfig.DEMO_MODE) {
            MockDataManager.getInstance().uploadFile(fileUri, storagePath, callback);
            return;
        }

        StorageReference storageRef = firebaseStorage.getReference().child(storagePath);

        storageRef.putFile(fileUri)
                .addOnSuccessListener(taskSnapshot ->
                        storageRef.getDownloadUrl()
                                .addOnSuccessListener(uri -> {
                                    if (callback != null) {
                                        callback.onSuccess(uri.toString());
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    if (callback != null) {
                                        callback.onError(e.getMessage());
                                    }
                                })
                )
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }



    // ======================== Teacher Presence & Profiles ========================

    public long getEstimatedServerNowMs() {
        return demoMode
                ? System.currentTimeMillis()
                : TeacherPresenceManager.getInstance().getServerNowMs();
    }

    public void getTeacherProfiles(List<String> teacherIds, DataCallback<Map<String, TeacherProfile>> callback) {
        if (callback == null) {
            return;
        }
        if (teacherIds == null || teacherIds.isEmpty()) {
            callback.onSuccess(new HashMap<>());
            return;
        }
        Set<String> uniqueIds = new LinkedHashSet<>();
        for (String id : teacherIds) {
            if (id != null && !id.trim().isEmpty()) {
                uniqueIds.add(id.trim());
            }
        }
        if (uniqueIds.isEmpty()) {
            callback.onSuccess(new HashMap<>());
            return;
        }
        if (demoMode) {
            getMockDataManager().getTeacherProfilesByIds(new ArrayList<>(uniqueIds), callback);
            return;
        }
        if (firebaseFirestore == null) {
            callback.onSuccess(new HashMap<>());
            return;
        }

        Map<String, TeacherProfile> results = new ConcurrentHashMap<>();
        AtomicInteger remaining = new AtomicInteger(uniqueIds.size());
        for (String tid : uniqueIds) {
            firebaseFirestore.collection(Constants.COLLECTION_TEACHER_PROFILES)
                    .document(tid)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (snap != null && snap.exists()) {
                            TeacherProfile profile = snap.toObject(TeacherProfile.class);
                            if (profile != null) {
                                if (profile.getTeacherId() == null || profile.getTeacherId().trim().isEmpty()) {
                                    profile.setTeacherId(snap.getId());
                                }
                                results.put(tid, profile);
                            }
                            if (remaining.decrementAndGet() == 0) {
                                callback.onSuccess(new HashMap<>(results));
                            }
                            return;
                        }
                        fetchTeacherFallbackFromPublicProfile(tid, results, remaining, callback);
                    })
                    .addOnFailureListener(e -> {
                        Log.w(TAG, "Failed to fetch teacher profile for " + tid + ": " + e.getMessage());
                        fetchTeacherFallbackFromPublicProfile(tid, results, remaining, callback);
                    });
        }
    }

    private void fetchTeacherFallbackFromPublicProfile(
            String tid,
            Map<String, TeacherProfile> results,
            AtomicInteger remaining,
            DataCallback<Map<String, TeacherProfile>> callback) {
        firebaseFirestore.collection(Constants.COLLECTION_PUBLIC_PROFILES)
                .document(tid)
                .get()
                .addOnSuccessListener(pubSnap -> {
                    if (pubSnap != null && pubSnap.exists()) {
                        String fullName = pubSnap.getString(Constants.FIELD_TEACHER_NAME);
                        String pic = pubSnap.getString(Constants.FIELD_PROFILE_PIC_URL);
                        Long updatedAt = pubSnap.getLong(Constants.FIELD_UPDATED_AT);
                        if (fullName != null && !fullName.trim().isEmpty()) {
                            results.put(tid, new TeacherProfile(
                                    tid,
                                    fullName.trim(),
                                    pic != null ? pic : "",
                                    updatedAt != null ? updatedAt : 0L));
                        }
                    }
                    if (remaining.decrementAndGet() == 0) {
                        callback.onSuccess(new HashMap<>(results));
                    }
                })
                .addOnFailureListener(err -> {
                    Log.w(TAG, "Failed to fetch public fallback for teacher " + tid + ": " + err.getMessage());
                    if (remaining.decrementAndGet() == 0) {
                        callback.onSuccess(new HashMap<>(results));
                    }
                });
    }

    public ListenerRegistration observeTeacherPresence(String teacherId, DataCallback<TeacherPresence> callback) {
        if (teacherId == null || teacherId.trim().isEmpty() || callback == null) {
            return () -> {};
        }
        String normalizedId = teacherId.trim();
        if (demoMode) {
            return getMockDataManager().observeTeacherPresence(normalizedId, callback);
        }

        FirebaseDatabase db = TeacherPresenceManager.getInstance().getDatabaseOrNull();
        if (db == null) {
            callback.onSuccess(new TeacherPresence(normalizedId, false, 0L));
            return () -> {};
        }

        DatabaseReference ref = db.getReference(Constants.RTDB_PRESENCE).child(normalizedId);
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean online = Boolean.TRUE.equals(
                        snapshot.child(Constants.FIELD_ONLINE).getValue());
                Object lastSeenValue = snapshot.child(Constants.FIELD_LAST_SEEN).getValue();
                long lastSeen = lastSeenValue instanceof Number n ? n.longValue() : 0L;
                callback.onSuccess(new TeacherPresence(normalizedId, online, lastSeen));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.w(TAG, "Presence listener cancelled for " + normalizedId + ": " + error.getMessage());
                callback.onSuccess(new TeacherPresence(normalizedId, false, 0L));
            }
        };
        ref.addValueEventListener(listener);
        return () -> ref.removeEventListener(listener);
    }

    // ======================== Sign Out ========================

    public void signOut() {
        signOut(null);
    }

    public void signOut(Runnable onComplete) {
        lastSyncedPublicProfileKeys.clear();
        if (demoMode) {
            getMockDataManager().signOut();
            if (firebaseAuth != null) {
                try {
                    firebaseAuth.signOut();
                } catch (Exception e) {
                    Log.w(TAG, "FirebaseAuth signOut failed in demo mode: " + e.getMessage(), e);
                }
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }
        TeacherPresenceManager.getInstance().goOfflineBeforeSignOut(() -> {
            if (firebaseAuth != null) {
                try {
                    firebaseAuth.signOut();
                } catch (Exception e) {
                    Log.w(TAG, "FirebaseAuth signOut failed: " + e.getMessage(), e);
                    TeacherPresenceManager.getInstance().resetSigningOutState();
                    return;
                }
            }
            if (onComplete != null) {
                onComplete.run();
            }
        });
    }

    // ======================== Utility ========================

    public String generateClassroomCode() {
        SecureRandom random = new SecureRandom();
        StringBuilder code = new StringBuilder(CLASSROOM_CODE_LENGTH);
        for (int i = 0; i < CLASSROOM_CODE_LENGTH; i++) {
            int index = random.nextInt(CLASSROOM_CODE_CHARS.length());
            code.append(CLASSROOM_CODE_CHARS.charAt(index));
        }
        return code.toString();
    }
}
