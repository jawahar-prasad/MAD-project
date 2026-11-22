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

    // User Roles
    public static final String ROLE_TEACHER = "teacher";
    public static final String ROLE_STUDENT = "student";

    // Submission Status Values
    public static final String STATUS_SUBMITTED = "submitted";
    public static final String STATUS_GRADED = "graded";
    public static final String STATUS_RETURNED = "returned";
    public static final String STATUS_MISSING = "missing";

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

    // Firebase Storage Paths
    public static final String STORAGE_PROFILE_IMAGES = "profile_images";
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
}
