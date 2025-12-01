package com.example.qrattendanceapp

import com.google.firebase.database.IgnoreExtraProperties

/**
 * Data class for User information
 * 'section' is for Students.
 * 'subjects' and 'sections' are for Teachers.
 */
@IgnoreExtraProperties
data class User(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = "", // "student" or "teacher"
    val section: String? = null, // Nullable, only for students
    val subjects: Map<String, Boolean>? = null, // Nullable, only for teachers
    val sections: Map<String, Boolean>? = null // Nullable, only for teachers
)

/**
 * Data class for Attendance records
 */
@IgnoreExtraProperties
data class AttendanceRecord(
    val status: String = "", // "present" or "absent"
    val timestamp: Long = 0L
)

/**
 * Helper model for displaying sorted attendance in the RecyclerView
 */
data class StudentAttendanceStatus(
    val uid: String,
    val fullName: String,
    val status: String // "present" or "absent"
)