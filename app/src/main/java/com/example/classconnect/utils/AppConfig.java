package com.example.classconnect.utils;

/**
 * Global configuration settings for ClassConnect.
 */
public final class AppConfig {

    private AppConfig() {
        // Prevent instantiation
    }

    /**
     * Master toggle for Offline Demo Mode.
     * When TRUE: The app operates entirely offline using in-memory mock
     * repositories and pre-seeded academic data.
     * When FALSE: The app connects directly to live Firebase services (Auth,
     * Firestore, Storage).
     */
    public static final boolean DEMO_MODE = false;

    // Demo Account Credentials
    public static final String DEMO_TEACHER_EMAIL = "teacher@classconnect.edu";
    public static final String DEMO_TEACHER_PASSWORD = "password123";
    public static final String DEMO_TEACHER_NAME = "Prof. Priya Sharma";
    public static final String DEMO_TEACHER_ID = "teacher_priya_001";

    public static final String DEMO_STUDENT_EMAIL = "student@classconnect.edu";
    public static final String DEMO_STUDENT_PASSWORD = "password123";
    public static final String DEMO_STUDENT_NAME = "Arjun Patel";
    public static final String DEMO_STUDENT_ID = "student_arjun_001";

    public static final String DEMO_STUDENT_2_EMAIL = "neha@classconnect.edu";
    public static final String DEMO_STUDENT_2_PASSWORD = "password123";
    public static final String DEMO_STUDENT_2_NAME = "Neha Gupta";
    public static final String DEMO_STUDENT_2_ID = "student_neha_002";
}
