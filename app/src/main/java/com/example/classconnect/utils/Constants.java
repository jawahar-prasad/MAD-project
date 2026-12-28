package com.example.classconnect.utils;

public final class Constants {

    private Constants() {
        // Prevent instantiation
    }

    // Firestore Collection Names
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_CLASSROOMS = "classrooms";
    public static final String COLLECTION_CLASSROOM_MEMBERS = "classroom_members";
    public static final String COLLECTION_ASSIGNMENTS = "assignments";
    public static final String COLLECTION_SUBMISSIONS = "submissions";
    public static final String COLLECTION_ANNOUNCEMENTS = "announcements";
    public static final String COLLECTION_LEARNING_MATERIALS = "learning_materials";
    public static final String COLLECTION_DIRECT_MESSAGES = "direct_messages";
    public static final String COLLECTION_REMINDERS = "reminders";
    public static final String COLLECTION_PUBLIC_PROFILES = "public_profiles";
    public static final String COLLECTION_TEACHER_PROFILES = "teacher_profiles";
    public static final String SUBCOLLECTION_AUTHORIZED_STUDENTS = "authorized_students";

    // Realtime Database Paths
    public static final String RTDB_PRESENCE = "presence";
    public static final String RTDB_TEACHER_ROLES = "teacher_roles";
    public static final String RTDB_TEACHER_STUDENTS = "teacher_students";

    // User Roles
    public static final String ROLE_TEACHER = "teacher";
    public static final String ROLE_STUDENT = "student";

    // Submission Status Values
    public static final String STATUS_SUBMITTED = "submitted";
    public static final String STATUS_TURNED_IN_LATE = "TURNED_IN_LATE";
    public static final String STATUS_GRADED = "graded";
    public static final String STATUS_RETURNED = "returned";
    public static final String STATUS_MISSING = "missing";

    // Reminder Status Values
    public static final String REMINDER_STATUS_PENDING = "pending";
    public static final String REMINDER_STATUS_SENT = "sent";
    public static final String REMINDER_STATUS_CANCELLED = "cancelled";

    // Intent Extra Keys
    public static final String EXTRA_CLASSROOM_ID = "extra_classroom_id";
    public static final String EXTRA_CLASSROOM_NAME = "extra_classroom_name";
    public static final String EXTRA_ASSIGNMENT_ID = "extra_assignment_id";
    public static final String EXTRA_SUBMISSION_ID = "extra_submission_id";
    public static final String EXTRA_STUDENT_ID = "extra_student_id";
    public static final String EXTRA_USER_ID = "extra_user_id";
    public static final String EXTRA_USER_ROLE = "extra_user_role";
    public static final String EXTRA_CLASSROOM_CODE = "extra_classroom_code";
    public static final String EXTRA_ANNOUNCEMENT_ID = "extra_announcement_id";
    public static final String EXTRA_MATERIAL_ID = "extra_material_id";
    public static final String EXTRA_THREAD_ID = "extra_thread_id";
    public static final String EXTRA_RECEIVER_ID = "extra_receiver_id";
    public static final String EXTRA_RECEIVER_NAME = "extra_receiver_name";
    public static final String EXTRA_TEACHER_ID = "extra_teacher_id";

    // Firebase Storage Paths
    public static final String STORAGE_PROFILE_IMAGES = "profile_images";
    public static final String STORAGE_PROFILE_PICTURES = "profile_pictures";
    public static final String STORAGE_ASSIGNMENT_ATTACHMENTS = "assignment_attachments";
    public static final String STORAGE_SUBMISSION_ATTACHMENTS = "submission_attachments";
    public static final String STORAGE_LEARNING_MATERIALS = "learning_materials";

    // Firestore Field Names
    public static final String FIELD_TEACHER_ID = "teacherId";
    public static final String FIELD_STUDENT_ID = "studentId";
    public static final String FIELD_CLASSROOM_ID = "classroomId";
    public static final String FIELD_CLASSROOM_CODE = "classroomCode";
    public static final String FIELD_ASSIGNMENT_ID = "assignmentId";
    public static final String FIELD_CREATED_AT = "createdAt";
    public static final String FIELD_DUE_DATE = "dueDate";
    public static final String FIELD_SUBMISSION_STATUS = "submissionStatus";
    public static final String FIELD_MARKS = "marks";
    public static final String FIELD_FEEDBACK = "feedback";
    public static final String FIELD_GRADED_AT = "gradedAt";
    public static final String FIELD_THREAD_ID = "threadId";
    public static final String FIELD_TIMESTAMP = "timestamp";
    public static final String FIELD_PROFILE_PIC_URL = "profilePicUrl";
    public static final String FIELD_STATUS = "status";
    public static final String FIELD_REMINDER_TIME = "reminderTime";
    public static final String FIELD_ONLINE = "online";
    public static final String FIELD_LAST_SEEN = "lastSeen";
    public static final String FIELD_TEACHER_NAME = "fullName";
    public static final String FIELD_UPDATED_AT = "updatedAt";
}
