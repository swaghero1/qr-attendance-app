package com.example.qrattendanceapp

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.Calendar

object FirebaseHelper {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()

    // --- User Management ---

    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    /**
     * UPDATED to include subjects AND sections for teachers
     */
    fun createUserInDatabase(
        uid: String,
        fullName: String,
        email: String,
        role: String,
        studentSection: String?,
        teacherSubjects: Map<String, Boolean>?,
        teacherSections: Map<String, Boolean>?, // NEW PARAMETER
        onComplete: (Boolean, String?) -> Unit
    ) {
        // Use the new User model
        val user = User(uid, fullName, email, role, studentSection, teacherSubjects, teacherSections)

        database.reference.child("users").child(uid).setValue(user)
            .addOnSuccessListener {
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                onComplete(false, e.message)
            }
    }

    /**
     * Fetches user data (like role and name) from the database.
     */
    fun getUserData(uid: String, callback: (User?) -> Unit) {
        database.reference.child("users").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val user = snapshot.getValue(User::class.java)
                    callback(user)
                }

                override fun onCancelled(error: DatabaseError) {
                    callback(null)
                }
            })
    }

    // --- Attendance Management ---

    fun markAttendance(
        studentUid: String,
        studentSection: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR).toString()
        val month = (calendar.get(Calendar.MONTH) + 1).toString() // Calendar.MONTH is 0-indexed
        val day = calendar.get(Calendar.DAY_OF_MONTH).toString()

        val record = AttendanceRecord(
            status = "present",
            timestamp = System.currentTimeMillis()
        )

        val path = "attendance/$studentSection/$year/$month/$day/$studentUid"

        database.reference.child(path).setValue(record)
            .addOnSuccessListener {
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                onComplete(false, "Failed to mark attendance: ${e.message}")
            }
    }

    fun getAttendanceForDay(
        section: String,
        year: String,
        month: String,
        day: String,
        callback: (List<StudentAttendanceStatus>) -> Unit
    ) {
        val allStudentsRef = database.reference.child("users")
            .orderByChild("section").equalTo(section)

        val attendanceRef = database.reference.child("attendance/$section/$year/$month/$day")

        allStudentsRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(studentsSnapshot: DataSnapshot) {
                val allStudents = studentsSnapshot.children.mapNotNull {
                    it.getValue(User::class.java)
                }

                if (allStudents.isEmpty()) {
                    callback(emptyList())
                    return
                }

                attendanceRef.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(attendanceSnapshot: DataSnapshot) {
                        val finalSortedList = mutableListOf<StudentAttendanceStatus>()

                        for (student in allStudents) {
                            val attendanceRecord = attendanceSnapshot.child(student.uid)
                                .getValue(AttendanceRecord::class.java)

                            val status = if (attendanceRecord?.status == "present") {
                                "present"
                            } else {
                                "absent"
                            }
                            finalSortedList.add(
                                StudentAttendanceStatus(student.uid, student.fullName, status)
                            )
                        }

                        val sortedList = finalSortedList.sortedWith(
                            compareBy<StudentAttendanceStatus> { it.status == "absent" }
                                .thenBy { it.fullName }
                        )

                        callback(sortedList)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        callback(emptyList())
                    }
                })
            }

            override fun onCancelled(error: DatabaseError) {
                callback(emptyList())
            }
        })
    }
}