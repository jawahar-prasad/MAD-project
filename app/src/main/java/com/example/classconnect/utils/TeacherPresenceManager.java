package com.example.classconnect.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Process-scoped manager that publishes authenticated teachers' live presence
 * to Firebase Realtime Database at {@code /presence/{teacherId}}.
 *
 * <p>Uses {@link ProcessLifecycleOwner} so Activity navigation does not flap a
 * teacher offline, registers {@code onDisconnect().setValue(...)} before writing
 * {@code online: true}, sends throttled heartbeats, tracks server clock offset,
 * and degrades gracefully when RTDB is not configured in {@code google-services.json}.
 */
public class TeacherPresenceManager implements DefaultLifecycleObserver {

    private static final String TAG = "TeacherPresenceManager";
    private static final String INFO_CONNECTED_PATH = ".info/connected";
    private static final String INFO_SERVER_TIME_OFFSET_PATH = ".info/serverTimeOffset";

    public static final long HEARTBEAT_INTERVAL_MS = 90_000L;
    public static final long STALE_THRESHOLD_MS = 180_000L;
    private static final long SIGNOUT_WRITE_TIMEOUT_MS = 2_000L;
    private static final int MAX_PERMISSION_RETRIES = 4;
    private static final long INITIAL_PERMISSION_RETRY_DELAY_MS = 2_000L;

    public enum PresenceAction {
        GO_ONLINE,
        GO_OFFLINE,
        NOOP
    }

    private static TeacherPresenceManager instance;

    private volatile boolean initialized;
    private volatile boolean observersAttached;
    private volatile boolean rtdbAvailable;
    private final AtomicBoolean missingRtdbUrlLogged = new AtomicBoolean(false);

    private volatile boolean isForeground;
    private volatile boolean isConnected;
    private volatile boolean isSigningOut;
    private volatile boolean hasPublishedOnline;
    private volatile boolean onlineTransitionInFlight;
    private volatile boolean isTeacher;
    private volatile boolean roleRefreshPending;

    private volatile long sessionEpoch;
    private volatile long transitionToken;
    private volatile int permissionRetryCount;

    private volatile String currentUid;
    private volatile String roleLoadedForUid;
    private volatile boolean roleRequestInFlight;
    private volatile String roleRequestUid;

    private volatile long serverTimeOffsetMs;
    private volatile long lastHeartbeatAtMs;

    private Handler mainHandler;
    private FirebaseDatabase database;
    private FirebaseAuth.AuthStateListener authStateListener;
    private DatabaseReference connectedRef;
    private ValueEventListener connectedListener;
    private DatabaseReference offsetRef;
    private ValueEventListener offsetListener;
    private final Runnable permissionRetryRunnable = () -> {
        if (currentUid != null
                && isTeacher
                && shouldPublishOnline(true, true, isForeground, isConnected, isSigningOut)
                && !hasPublishedOnline) {
            syncPresenceState();
        }
    };

    private final Runnable heartbeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (!shouldPublishOnline(currentUid != null, isTeacher, isForeground, isConnected, isSigningOut)
                    || !hasPublishedOnline
                    || database == null) {
                return;
            }
            long nowMs = System.currentTimeMillis();
            if (shouldSendHeartbeat(nowMs, lastHeartbeatAtMs, HEARTBEAT_INTERVAL_MS)) {
                final String uid = currentUid;
                final long tokenSnapshot = transitionToken;
                final long epochSnapshot = sessionEpoch;
                database.getReference(Constants.RTDB_PRESENCE)
                        .child(uid)
                        .setValue(buildPresencePayload(true), (error, ref) -> {
                            if (error != null) {
                                Log.w(TAG, "Presence heartbeat failed: " + error.getMessage());
                            } else if (epochSnapshot == sessionEpoch
                                    && tokenSnapshot == transitionToken
                                    && uid.equals(currentUid)
                                    && hasPublishedOnline) {
                                lastHeartbeatAtMs = System.currentTimeMillis();
                            }
                        });
            }
            scheduleHeartbeat();
        }
    };

    private TeacherPresenceManager() {
        // Handler is lazily initialized in init() so pure JVM tests can call static helpers.
    }

    public static synchronized TeacherPresenceManager getInstance() {
        if (instance == null) {
            instance = new TeacherPresenceManager();
        }
        return instance;
    }

    /**
     * Pure JVM-testable helper using {@link #STALE_THRESHOLD_MS}.
     */
    public static boolean isEffectivelyOnline(boolean online, long lastSeen, long serverNow) {
        return isEffectivelyOnline(online, lastSeen, serverNow, STALE_THRESHOLD_MS);
    }

    /**
     * Pure JVM-testable staleness check based on server-adjusted timestamps.
     */
    public static boolean isEffectivelyOnline(
            boolean online, long lastSeen, long serverNow, long staleThresholdMs) {
        return online && lastSeen > 0L && (serverNow - lastSeen) <= staleThresholdMs;
    }

    /**
     * Pure JVM-testable heartbeat throttling check.
     */
    public static boolean shouldSendHeartbeat(long nowMs, long lastHeartbeatAtMs, long intervalMs) {
        return lastHeartbeatAtMs <= 0L
                || nowMs < lastHeartbeatAtMs
                || (nowMs - lastHeartbeatAtMs) >= intervalMs;
    }

    /**
     * Pure JVM-testable guard deciding whether an online presence write is allowed.
     */
    public static boolean shouldPublishOnline(
            boolean isAuthenticated,
            boolean isTeacher,
            boolean isForeground,
            boolean isConnected,
            boolean isSigningOut) {
        return isAuthenticated && isTeacher && isForeground && isConnected && !isSigningOut;
    }

    /**
     * Pure JVM-testable state transition resolver.
     */
    public static PresenceAction resolveTransition(
            boolean isAuthenticated,
            boolean isTeacher,
            boolean isForeground,
            boolean isConnected,
            boolean isSigningOut,
            boolean hasPublishedOnline) {
        if (shouldPublishOnline(isAuthenticated, isTeacher, isForeground, isConnected, isSigningOut)) {
            return PresenceAction.GO_ONLINE;
        }
        if (hasPublishedOnline && isAuthenticated && isTeacher && (!isForeground || isSigningOut)) {
            return PresenceAction.GO_OFFLINE;
        }
        return PresenceAction.NOOP;
    }

    /**
     * Returns the default {@link FirebaseDatabase} instance or {@code null} if
     * {@code firebase_url} is absent from {@code google-services.json} or initialization fails.
     */
    public FirebaseDatabase getDatabaseOrNull() {
        try {
            FirebaseApp app = FirebaseApp.getInstance();
            String databaseUrl = app.getOptions() != null ? app.getOptions().getDatabaseUrl() : null;
            if (databaseUrl == null || databaseUrl.trim().isEmpty()) {
                logMissingRtdbUrlOnce("Firebase Realtime Database URL (firebase_url) is missing from google-services.json; presence tracking is disabled.");
                return null;
            }
            return FirebaseDatabase.getInstance();
        } catch (RuntimeException e) {
            logMissingRtdbUrlOnce("Firebase Realtime Database unavailable; presence tracking is disabled: " + e.getMessage());
            return null;
        }
    }

    public boolean isRealtimeDatabaseAvailable() {
        return getDatabaseOrNull() != null;
    }

    public long getServerNowMs() {
        return System.currentTimeMillis() + serverTimeOffsetMs;
    }

    /**
     * Idempotent process initialization. Safe to call when RTDB is not provisioned.
     */
    public void init() {
        runOnMainThread(this::initInternal);
    }

    private void initInternal() {
        if (initialized) {
            return;
        }
        initialized = true;
        getMainHandler();
        database = getDatabaseOrNull();
        rtdbAvailable = (database != null);
        if (!rtdbAvailable) {
            return;
        }
        attachGlobalObserversIfNeeded();
    }

    private void attachGlobalObserversIfNeeded() {
        if (observersAttached) {
            return;
        }
        observersAttached = true;

        Lifecycle lifecycle = ProcessLifecycleOwner.get().getLifecycle();
        isForeground = lifecycle.getCurrentState().isAtLeast(Lifecycle.State.STARTED);
        lifecycle.addObserver(this);

        authStateListener = this::handleAuthStateChanged;
        FirebaseAuth.getInstance().addAuthStateListener(authStateListener);
    }

    /**
     * Re-evaluates authentication, role, and RTDB availability (e.g., after login/registration).
     */
    public void refreshPresence() {
        runOnMainThread(this::refreshPresenceInternal);
    }

    private void refreshPresenceInternal() {
        if (!initialized) {
            initInternal();
        }
        if (!rtdbAvailable) {
            database = getDatabaseOrNull();
            rtdbAvailable = (database != null);
            if (!rtdbAvailable) {
                return;
            }
            attachGlobalObserversIfNeeded();
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }

        String uid = user.getUid();
        if (!uid.equals(currentUid)) {
            resetForUser(uid);
        }

        attachOffsetListenerIfNeeded();
        if (!Objects.equals(currentUid, roleLoadedForUid) || !isTeacher) {
            fetchRoleAndSync(currentUid);
        } else {
            attachConnectionListenersIfNeeded();
            syncPresenceState();
        }
    }

    private void handleAuthStateChanged(@NonNull FirebaseAuth auth) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            clearSessionState();
            return;
        }
        String uid = user.getUid();
        if (!uid.equals(currentUid)) {
            resetForUser(uid);
            fetchRoleAndSync(uid);
        }
    }

    private void resetSessionFields(String nextUid) {
        sessionEpoch++;
        transitionToken++;
        stopHeartbeat();
        cancelPermissionRetry();
        detachConnectionListeners();
        if (nextUid == null) {
            detachOffsetListener();
        }
        onlineTransitionInFlight = false;
        currentUid = nextUid;
        roleLoadedForUid = null;
        roleRequestInFlight = false;
        roleRequestUid = null;
        roleRefreshPending = false;
        isTeacher = false;
        hasPublishedOnline = false;
        isSigningOut = false;
        isConnected = false;
        lastHeartbeatAtMs = 0L;
        permissionRetryCount = 0;
    }

    private void clearSessionState() {
        resetSessionFields(null);
    }

    private void resetForUser(@NonNull String uid) {
        resetSessionFields(uid);
        attachOffsetListenerIfNeeded();
    }

    private void fetchRoleAndSync(@NonNull String uid) {
        if (roleRequestInFlight && uid.equals(roleRequestUid)) {
            roleRefreshPending = true;
            return;
        }
        roleRequestInFlight = true;
        roleRequestUid = uid;
        roleRefreshPending = false;
        final long epochAtRequest = sessionEpoch;

        FirebaseFirestore.getInstance()
                .collection(Constants.COLLECTION_USERS)
                .document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    boolean shouldRetryPending = false;
                    if (uid.equals(roleRequestUid)) {
                        roleRequestInFlight = false;
                        roleRequestUid = null;
                        shouldRetryPending = roleRefreshPending;
                        roleRefreshPending = false;
                    }
                    if (epochAtRequest != sessionEpoch || !uid.equals(currentUid)) {
                        return;
                    }
                    attachOffsetListenerIfNeeded();
                    if (snapshot == null || !snapshot.exists()) {
                        isTeacher = false;
                        if (shouldRetryPending) {
                            fetchRoleAndSync(uid);
                        }
                        return;
                    }
                    String role = snapshot.getString("role");
                    roleLoadedForUid = uid;
                    isTeacher = Constants.ROLE_TEACHER.equalsIgnoreCase(role);
                    if (isTeacher) {
                        attachConnectionListenersIfNeeded();
                        syncPresenceState();
                    } else {
                        stopHeartbeat();
                        cancelPermissionRetry();
                        detachConnectedListener();
                        hasPublishedOnline = false;
                        onlineTransitionInFlight = false;
                    }
                })
                .addOnFailureListener(e -> {
                    boolean shouldRetryPending = false;
                    if (uid.equals(roleRequestUid)) {
                        roleRequestInFlight = false;
                        roleRequestUid = null;
                        shouldRetryPending = roleRefreshPending;
                        roleRefreshPending = false;
                    }
                    Log.w(TAG, "Failed to load user role for presence: " + e.getMessage());
                    if (shouldRetryPending && epochAtRequest == sessionEpoch && uid.equals(currentUid)) {
                        fetchRoleAndSync(uid);
                    }
                });
    }

    private void attachOffsetListenerIfNeeded() {
        if (database == null || offsetListener != null) {
            return;
        }
        offsetRef = database.getReference(INFO_SERVER_TIME_OFFSET_PATH);
        offsetListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Object value = snapshot.getValue();
                if (value instanceof Number n) {
                    serverTimeOffsetMs = n.longValue();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.w(TAG, "Server time offset listener cancelled: " + error.getMessage());
            }
        };
        offsetRef.addValueEventListener(offsetListener);
    }

    private void attachConnectionListenersIfNeeded() {
        if (database == null) {
            return;
        }
        attachOffsetListenerIfNeeded();

        if (connectedListener == null) {
            connectedRef = database.getReference(INFO_CONNECTED_PATH);
            connectedListener = new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    boolean connected = Boolean.TRUE.equals(snapshot.getValue());
                    isConnected = connected;
                    if (!connected) {
                        transitionToken++;
                        stopHeartbeat();
                        cancelPermissionRetry();
                        hasPublishedOnline = false;
                        onlineTransitionInFlight = false;
                    }
                    syncPresenceState();
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.w(TAG, "Connection listener cancelled: " + error.getMessage());
                }
            };
            connectedRef.addValueEventListener(connectedListener);
        }
    }

    private void detachConnectedListener() {
        if (connectedRef != null && connectedListener != null) {
            connectedRef.removeEventListener(connectedListener);
        }
        connectedRef = null;
        connectedListener = null;
    }

    private void detachOffsetListener() {
        if (offsetRef != null && offsetListener != null) {
            offsetRef.removeEventListener(offsetListener);
        }
        offsetRef = null;
        offsetListener = null;
    }

    private void detachConnectionListeners() {
        detachConnectedListener();
    }

    private Map<String, Object> buildPresencePayload(boolean online) {
        Map<String, Object> payload = new HashMap<>(2);
        payload.put(Constants.FIELD_ONLINE, online);
        payload.put(Constants.FIELD_LAST_SEEN, ServerValue.TIMESTAMP);
        return payload;
    }

    private void syncPresenceState() {
        if (database == null) {
            return;
        }
        PresenceAction action = resolveTransition(
                currentUid != null,
                isTeacher,
                isForeground,
                isConnected,
                isSigningOut,
                hasPublishedOnline);

        if (action == PresenceAction.GO_ONLINE) {
            if (hasPublishedOnline) {
                scheduleHeartbeat();
                return;
            }
            if (onlineTransitionInFlight) {
                return;
            }
            final String uid = currentUid;
            if (uid == null) {
                return;
            }
            onlineTransitionInFlight = true;
            cancelPermissionRetry();
            final long tokenSnapshot = ++transitionToken;
            final long epochSnapshot = sessionEpoch;
            final DatabaseReference presenceRef = database.getReference(Constants.RTDB_PRESENCE).child(uid);

            // Register onDisconnect() BEFORE publishing online:true so abrupt disconnects never stick online.
            presenceRef.onDisconnect().setValue(buildPresencePayload(false), (disconnectError, disconnectRef) -> {
                if (epochSnapshot != sessionEpoch || tokenSnapshot != transitionToken || !uid.equals(currentUid)) {
                    onlineTransitionInFlight = false;
                    return;
                }
                if (disconnectError != null) {
                    onlineTransitionInFlight = false;
                    Log.w(TAG, "Failed to register onDisconnect presence handler: " + disconnectError.getMessage());
                    maybeSchedulePermissionRetry(disconnectError);
                    return;
                }
                if (!shouldPublishOnline(true, isTeacher, isForeground, isConnected, isSigningOut)) {
                    onlineTransitionInFlight = false;
                    return;
                }
                presenceRef.setValue(buildPresencePayload(true), (onlineError, onlineRef) -> {
                    if (epochSnapshot != sessionEpoch || tokenSnapshot != transitionToken || !uid.equals(currentUid)) {
                        onlineTransitionInFlight = false;
                        return;
                    }
                    onlineTransitionInFlight = false;
                    if (onlineError != null) {
                        hasPublishedOnline = false;
                        Log.w(TAG, "Failed to publish online presence: " + onlineError.getMessage());
                        maybeSchedulePermissionRetry(onlineError);
                        return;
                    }
                    if (!shouldPublishOnline(true, isTeacher, isForeground, isConnected, isSigningOut)) {
                        if (!isForeground || isSigningOut) {
                            writeOfflineNow(null);
                        }
                        return;
                    }
                    permissionRetryCount = 0;
                    hasPublishedOnline = true;
                    lastHeartbeatAtMs = System.currentTimeMillis();
                    scheduleHeartbeat();
                });
            });
        } else if (action == PresenceAction.GO_OFFLINE) {
            transitionToken++;
            onlineTransitionInFlight = false;
            cancelPermissionRetry();
            stopHeartbeat();
            writeOfflineNow(null);
        }
    }

    private void writeOfflineNow(Runnable onComplete) {
        final String uid = currentUid;
        hasPublishedOnline = false;
        if (database == null || uid == null || !isTeacher) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }
        final long epochSnapshot = sessionEpoch;
        final long tokenSnapshot = ++transitionToken;
        final DatabaseReference presenceRef = database.getReference(Constants.RTDB_PRESENCE).child(uid);
        presenceRef.setValue(buildPresencePayload(false), (error, ref) -> {
            if (error == null) {
                if (epochSnapshot == sessionEpoch
                        && uid.equals(currentUid)
                        && (!isForeground || isSigningOut)) {
                    ref.onDisconnect().cancel((cancelErr, cancelRef) -> {
                        if (cancelErr != null) {
                            Log.w(TAG, "onDisconnect cancel failed: " + cancelErr.getMessage());
                        }
                    });
                }
            } else {
                Log.w(TAG, "Failed to write offline presence: " + error.getMessage());
            }
            if (onComplete != null) {
                onComplete.run();
            }
            // If user returned to foreground before the offline write completed, re-publish online immediately.
            if (epochSnapshot == sessionEpoch
                    && tokenSnapshot == transitionToken
                    && uid.equals(currentUid)
                    && shouldPublishOnline(true, isTeacher, isForeground, isConnected, isSigningOut)) {
                syncPresenceState();
            }
        });
    }

    private void maybeSchedulePermissionRetry(@NonNull DatabaseError error) {
        if (error.getCode() != DatabaseError.PERMISSION_DENIED) {
            return;
        }
        if (!shouldPublishOnline(currentUid != null, isTeacher, isForeground, isConnected, isSigningOut)) {
            return;
        }
        if (permissionRetryCount >= MAX_PERMISSION_RETRIES) {
            return;
        }
        long delayMs = INITIAL_PERMISSION_RETRY_DELAY_MS << permissionRetryCount;
        permissionRetryCount++;
        cancelPermissionRetry();
        getMainHandler().postDelayed(permissionRetryRunnable, delayMs);
    }

    private void cancelPermissionRetry() {
        if (mainHandler != null) {
            mainHandler.removeCallbacks(permissionRetryRunnable);
        }
    }

    private void scheduleHeartbeat() {
        stopHeartbeat();
        if (!shouldPublishOnline(currentUid != null, isTeacher, isForeground, isConnected, isSigningOut)
                || !hasPublishedOnline) {
            return;
        }
        getMainHandler().postDelayed(heartbeatRunnable, HEARTBEAT_INTERVAL_MS);
    }

    private void stopHeartbeat() {
        if (mainHandler != null) {
            mainHandler.removeCallbacks(heartbeatRunnable);
        }
    }

    /**
     * Marks the teacher offline before clearing Firebase Auth, bounded by
     * {@link #SIGNOUT_WRITE_TIMEOUT_MS} so logout never hangs when offline.
     */
    public void goOfflineBeforeSignOut(Runnable onComplete) {
        runOnMainThread(() -> {
            final AtomicBoolean done = new AtomicBoolean(false);
            final Runnable finishOnce = () -> {
                if (done.compareAndSet(false, true) && onComplete != null) {
                    onComplete.run();
                }
            };

            isSigningOut = true;
            transitionToken++;
            onlineTransitionInFlight = false;
            hasPublishedOnline = false;
            cancelPermissionRetry();
            stopHeartbeat();
            detachConnectedListener();

            final String uid = currentUid;
            final long epochSnapshot = sessionEpoch;
            if (database == null || uid == null || !isTeacher) {
                finishOnce.run();
                return;
            }

            final Handler handler = getMainHandler();
            final Runnable timeoutRunnable = () -> {
                if (epochSnapshot == sessionEpoch) {
                    hasPublishedOnline = false;
                }
                finishOnce.run();
            };
            handler.postDelayed(timeoutRunnable, SIGNOUT_WRITE_TIMEOUT_MS);

            final DatabaseReference presenceRef = database.getReference(Constants.RTDB_PRESENCE).child(uid);
            presenceRef.setValue(buildPresencePayload(false), (error, ref) -> {
                handler.removeCallbacks(timeoutRunnable);
                if (error == null) {
                    if (epochSnapshot == sessionEpoch && uid.equals(currentUid) && isSigningOut) {
                        ref.onDisconnect().cancel((cancelErr, cancelRef) -> {
                            if (cancelErr != null) {
                                Log.w(TAG, "onDisconnect cancel on sign-out failed: " + cancelErr.getMessage());
                            }
                        });
                    }
                } else {
                    Log.w(TAG, "Failed to write offline presence before sign-out: " + error.getMessage());
                }
                if (epochSnapshot == sessionEpoch) {
                    hasPublishedOnline = false;
                }
                finishOnce.run();
            });
        });
    }

    /**
     * Resets the signing-out guard if {@code FirebaseAuth.signOut()} fails cleanly.
     */
    public void resetSigningOutState() {
        runOnMainThread(() -> {
            isSigningOut = false;
            if (currentUid != null && isTeacher) {
                attachConnectionListenersIfNeeded();
                syncPresenceState();
            }
        });
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        isForeground = true;
        if (currentUid != null && !Objects.equals(currentUid, roleLoadedForUid)) {
            fetchRoleAndSync(currentUid);
        } else {
            syncPresenceState();
        }
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        isForeground = false;
        transitionToken++;
        boolean hadPendingOrLiveOnline = hasPublishedOnline || onlineTransitionInFlight;
        onlineTransitionInFlight = false;
        cancelPermissionRetry();
        stopHeartbeat();
        if (hadPendingOrLiveOnline && !isSigningOut) {
            writeOfflineNow(null);
        }
    }

    private synchronized Handler getMainHandler() {
        if (mainHandler == null) {
            mainHandler = new Handler(Looper.getMainLooper());
        }
        return mainHandler;
    }

    private void runOnMainThread(Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            getMainHandler().post(action);
        }
    }

    private void logMissingRtdbUrlOnce(String message) {
        if (missingRtdbUrlLogged.compareAndSet(false, true)) {
            Log.w(TAG, message);
        }
    }
}
