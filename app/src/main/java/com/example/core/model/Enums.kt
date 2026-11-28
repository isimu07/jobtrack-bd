package com.example.core.model

enum class JobCategory(val key: String) {
    GOVERNMENT("GOVERNMENT"),
    BANK("BANK"),
    PRIVATE("PRIVATE"),
    OTHER("OTHER");

    companion object {
        fun fromKey(key: String?): JobCategory =
            entries.firstOrNull { it.key == key } ?: OTHER
    }
}

enum class ApplicationStatus(val key: String) {
    NOT_APPLIED("NOT_APPLIED"),
    APPLICATION_STARTED("APPLICATION_STARTED"),
    APPLIED_SUCCESSFULLY("APPLIED_SUCCESSFULLY"),
    PAYMENT_PENDING("PAYMENT_PENDING"),
    PAYMENT_COMPLETED("PAYMENT_COMPLETED"),
    APPLICATION_CANCELLED("APPLICATION_CANCELLED");

    fun isSubmittedOrComplete(): Boolean =
        this == APPLIED_SUCCESSFULLY || this == PAYMENT_COMPLETED

    fun isActiveApplication(): Boolean =
        this == APPLICATION_STARTED || this == PAYMENT_PENDING

    fun isTerminalCancelled(): Boolean =
        this == APPLICATION_CANCELLED

    companion object {
        fun fromKey(key: String?): ApplicationStatus =
            entries.firstOrNull { it.key == key } ?: NOT_APPLIED
    }
}

enum class AdmitCardStatus(val key: String) {
    NOT_AVAILABLE("NOT_AVAILABLE"),
    AVAILABLE("AVAILABLE"),
    DOWNLOADED("DOWNLOADED");

    companion object {
        fun fromKey(key: String?): AdmitCardStatus =
            entries.firstOrNull { it.key == key } ?: NOT_AVAILABLE
    }
}

enum class ExamType(val key: String) {
    PRELIMINARY("PRELIMINARY"),
    MCQ("MCQ"),
    WRITTEN("WRITTEN"),
    PRACTICAL("PRACTICAL"),
    VIVA("VIVA"),
    FINAL("FINAL");

    companion object {
        fun fromKey(key: String?): ExamType =
            entries.firstOrNull { it.key == key } ?: PRELIMINARY
    }
}

enum class UrgencyLevel {
    COMPLETED, // Green
    UPCOMING,  // Blue
    DUE_SOON,  // Orange (within 3 days)
    OVERDUE    // Red
}

enum class ReminderEventType(val key: String) {
    APPLICATION_DEADLINE("APPLICATION_DEADLINE"),
    ADMIT_CARD_DEADLINE("ADMIT_CARD_DEADLINE"),
    EXAM_DATE("EXAM_DATE");

    companion object {
        fun fromKey(key: String?): ReminderEventType =
            entries.firstOrNull { it.key == key } ?: APPLICATION_DEADLINE
    }
}

enum class AppLanguage(val code: String) {
    EN("en"),
    BN("bn");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class JobFilter {
    ALL,
    GOVERNMENT,
    BANK,
    PRIVATE,
    APPLIED,
    NOT_APPLIED,
    UPCOMING_EXAMS,
    COMPLETED_EXAMS,
    OVERDUE
}

enum class JobSort {
    NEAREST_DEADLINE,
    LATEST_CIRCULAR,
    ORGANIZATION_NAME,
    EXAM_DATE
}
