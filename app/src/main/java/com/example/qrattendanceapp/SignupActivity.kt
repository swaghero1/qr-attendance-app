package com.example.qrattendanceapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.qrattendanceapp.databinding.ActivitySignupBinding
import com.google.firebase.auth.FirebaseAuth

class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private lateinit var auth: FirebaseAuth

    // Define the subjects
    private val subjectRizal = "Life and Works Of Rizal"
    private val subjectSTS = "Science, Technology and the World"
    private val subjectContemporary = "Contemporary World"

    // Define the sections
    private val allSections = arrayOf(
        "DEMO SECTION",
        "BSN-3C",
        "BSN-3D",
        "BSN-F",
        "CE-3P",
        "SITEAO-3K",
        "CPE-3N"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // --- Setup Student Section Spinner ---
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, allSections)
        binding.spinnerSection.setAdapter(adapter)

        // --- Setup Role Toggle (NEW LOGIC) ---
        binding.rgRole.setOnCheckedChangeListener { _, checkedId ->
            val params = binding.tilPassword.layoutParams as androidx.constraintlayout.widget.ConstraintLayout.LayoutParams

            if (checkedId == R.id.rbStudent) {
                // Show student section, hide teacher subjects AND sections
                binding.tilSection.visibility = View.VISIBLE
                binding.llTeacherSubjects.visibility = View.GONE
                binding.llTeacherSections.visibility = View.GONE

                // Adjust password field constraint to follow student section
                params.topToBottom = R.id.tilSection
            } else {
                // Show teacher subjects AND sections, hide student section
                binding.tilSection.visibility = View.GONE
                binding.llTeacherSubjects.visibility = View.VISIBLE
                binding.llTeacherSections.visibility = View.VISIBLE

                // Adjust password field constraint to follow new teacher sections
                params.topToBottom = R.id.llTeacherSections
            }
            binding.tilPassword.layoutParams = params
        }

        // --- Setup Checkbox Labels ---
        binding.cbSubjectRizal.text = subjectRizal
        binding.cbSubjectSTS.text = subjectSTS
        binding.cbSubjectContemporary.text = subjectContemporary

        binding.cbSectionDEMO.text = "DEMO SECTION"
        binding.cbSectionBSN3C.text = "BSN-3C"
        binding.cbSectionBSN3D.text = "BSN-3D"
        binding.cbSectionBSNF.text = "BSN-F"
        binding.cbSectionCE3P.text = "CE-3P"
        binding.cbSectionSITEAO3K.text = "SITEAO-3K"
        binding.cbSectionCPE3N.text = "CPE-3N"

        // --- Setup Listeners ---
        binding.btnSignup.setOnClickListener {
            handleSignup()
        }

        binding.tvGoToLogin.setOnClickListener {
            finish() // Go back to the login activity
        }
    }

    private fun handleSignup() {
        val fullName = binding.etFullName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val role = if (binding.rbStudent.isChecked) "student" else "teacher"

        // --- Data to be saved ---
        var studentSection: String? = null
        var teacherSubjects: MutableMap<String, Boolean>? = null
        var teacherSections: MutableMap<String, Boolean>? = null

        // --- Validation ---
        if (fullName.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (role == "student") {
            studentSection = binding.spinnerSection.text.toString()
            if (studentSection.isEmpty()) {
                Toast.makeText(this, "Please select a section", Toast.LENGTH_SHORT).show()
                return
            }
        } else {
            // Teacher role: build the subjects map
            teacherSubjects = mutableMapOf()
            if (binding.cbSubjectRizal.isChecked) teacherSubjects[subjectRizal] = true
            if (binding.cbSubjectSTS.isChecked) teacherSubjects[subjectSTS] = true
            if (binding.cbSubjectContemporary.isChecked) teacherSubjects[subjectContemporary] = true

            if (teacherSubjects.isEmpty()) {
                Toast.makeText(this, "Please select at least one subject", Toast.LENGTH_SHORT).show()
                return
            }

            // Teacher role: build the sections map
            teacherSections = mutableMapOf()
            if (binding.cbSectionDEMO.isChecked) teacherSections["DEMO SECTION"] = true
            if (binding.cbSectionBSN3C.isChecked) teacherSections["BSN-3C"] = true
            if (binding.cbSectionBSN3D.isChecked) teacherSections["BSN-3D"] = true
            if (binding.cbSectionBSNF.isChecked) teacherSections["BSN-F"] = true
            if (binding.cbSectionCE3P.isChecked) teacherSections["CE-3P"] = true
            if (binding.cbSectionSITEAO3K.isChecked) teacherSections["SITEAO-3K"] = true
            if (binding.cbSectionCPE3N.isChecked) teacherSections["CPE-3N"] = true

            if (teacherSections.isEmpty()) {
                Toast.makeText(this, "Please select at least one section", Toast.LENGTH_SHORT).show()
                return
            }
        }

        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }

        showLoading(true)

        // --- 1. Create user in Firebase Auth ---
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid
                if (uid == null) {
                    showLoading(false)
                    Toast.makeText(this, "Signup failed. Please try again.", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                // --- 2. Create user in Firebase Database (NOW WITH SUBJECTS AND SECTIONS) ---
                FirebaseHelper.createUserInDatabase(uid, fullName, email, role, studentSection, teacherSubjects, teacherSections) { success, error ->
                    if (success) {
                        // Success! Redirect to the correct dashboard
                        showLoading(false)
                        val intent = if (role == "student") {
                            Intent(this, StudentDashboardActivity::class.java)
                        } else {
                            Intent(this, TeacherDashboardActivity::class.java)
                        }
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    } else {
                        // Database write failed
                        authResult.user?.delete()?.addOnCompleteListener {
                            showLoading(false)
                            Toast.makeText(this, "Signup failed: $error", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                // Auth creation failed
                showLoading(false)
                Toast.makeText(this, "Signup failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnSignup.isEnabled = !isLoading
    }
}