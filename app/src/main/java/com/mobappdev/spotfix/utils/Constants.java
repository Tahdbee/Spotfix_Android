package com.mobappdev.spotfix.utils;


public final class Constants {

    private Constants() {
    }

    // Report status 
    public static final String STATUS_SUBMITTED = "submitted";
    public static final String STATUS_IN_PROGRESS = "in_progress";
    public static final String STATUS_COMPLETED = "completed";

    // User roles
    public static final String ROLE_REPORTER = "reporter";
    public static final String ROLE_TECHNICIAN = "technician";

    // Urgency
    public static final String URGENCY_LOW = "low";
    public static final String URGENCY_MEDIUM = "medium";
    public static final String URGENCY_HIGH = "high";

    // Firestore collections
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_COMPLAINTS = "complaints";

    // Intent extras
    public static final String EXTRA_REPORT_ID = "extra_report_id";

    // Validation rules
    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MIN_DESCRIPTION_LENGTH = 10;
    public static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024; // 5 MB

    public static String nextStatus(String status) {
        if (STATUS_SUBMITTED.equals(status)) return STATUS_IN_PROGRESS;
        if (STATUS_IN_PROGRESS.equals(status)) return STATUS_COMPLETED;
        return null;
    }
}
