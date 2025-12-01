package com.example.qrattendanceapp

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.qrattendanceapp.databinding.ActivityTeacherDashboardBinding
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.zxing.integration.android.IntentIntegrator

class TeacherDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTeacherDashboardBinding
    private lateinit var auth: FirebaseAuth

    // --- QR Scanner Launcher ---
    private val qrScannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val scanResult = IntentIntegrator.parseActivityResult(result.resultCode, result.data)
        if (scanResult.contents != null) {
            val studentUid = scanResult.contents
            markStudentPresent(studentUid)
        } else {
            Toast.makeText(this, "Scan cancelled", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTeacherDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Loading..."

        auth = FirebaseAuth.getInstance()
        val uid = auth.currentUser?.uid
        if (uid == null) {
            goToLogin()
            return
        }

        binding.btnScanQR.setOnClickListener {
            startQRScanner()
        }

        loadTeacherDataAndBuildUI(uid)
    }

    private fun loadTeacherDataAndBuildUI(uid: String) {
        FirebaseHelper.getUserData(uid) { user ->
            if (user != null) {

                // --- 1. Set Toolbar title to user's name ---
                supportActionBar?.title = "${user.fullName}'s Dashboard"

                // --- 2. NEW GREETING: Set Greeting text to be a bold title of subjects ---
                val subjectsList = user.subjects?.keys?.joinToString("\n")
                if (!subjectsList.isNullOrEmpty()) {
                    binding.tvGreeting.text = subjectsList
                } else {
                    binding.tvGreeting.text = "No subjects assigned."
                }

                // --- 3. Dynamically create buttons for handled sections ---
                populateSectionButtons(user.sections)

            } else {
                supportActionBar?.title = "Error"
                binding.tvGreeting.text = "Could not load user data."
            }
        }
    }

    /**
     * NEW FUNCTION
     * Creates a simple TextView to act as a header.
     */
    private fun createHeaderTextView(text: String): TextView {
        val textView = TextView(this)
        textView.text = text
        textView.textSize = 16f
        textView.typeface = Typeface.DEFAULT_BOLD
        textView.setTextColor(ContextCompat.getColor(this, R.color.textPrimary))

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 48, 0, 8) // Add extra top margin for spacing
        textView.layoutParams = params

        return textView
    }

    /**
     * UPDATED FUNCTION
     * Dynamically creates buttons WITH headers for each section group.
     */
    private fun populateSectionButtons(sections: Map<String, Boolean>?) {
        binding.sectionButtonContainer.removeAllViews()

        if (sections.isNullOrEmpty()) {
            binding.tvSectionsTitle.text = "You are not handling any sections."
            return
        }

        // 1. Sort all section names
        val allSectionNames = sections.keys.sorted()

        // 2. Split them into the 3 groups you requested
        val demoSections = allSectionNames.filter { it.contains("DEMO") }
        val bsnSections = allSectionNames.filter { it.startsWith("BSN") }
        val otherSections = allSectionNames.filterNot { it.contains("DEMO") || it.startsWith("BSN") }

        // Helper function to create a button
        val createButton = { sectionName: String ->
            val button = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            button.text = sectionName
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 8, 0, 8)
            button.layoutParams = params
            button.setOnClickListener {
                val intent = Intent(this, AttendanceHistoryActivity::class.java)
                intent.putExtra("SECTION_NAME", sectionName)
                startActivity(intent)
            }
            binding.sectionButtonContainer.addView(button)
        }

        // 3. Add DEMO section first (no header)
        demoSections.forEach { createButton(it) }

        // 4. Add BSN sections
        if (bsnSections.isNotEmpty()) {
            binding.sectionButtonContainer.addView(createHeaderTextView("BSN Sections"))
            bsnSections.forEach { createButton(it) }
        }

        // 5. Add Other sections (SITEAO, etc.)
        if (otherSections.isNotEmpty()) {
            binding.sectionButtonContainer.addView(createHeaderTextView("Other Sections"))
            otherSections.forEach { createButton(it) }
        }
    }

    private fun startQRScanner() {
        val integrator = IntentIntegrator(this)
        integrator.setPrompt("Scan a student's QR code")
        integrator.setOrientationLocked(true)
        integrator.setBeepEnabled(true)
        qrScannerLauncher.launch(integrator.createScanIntent())
    }

    private fun markStudentPresent(studentUid: String) {
        FirebaseHelper.getUserData(studentUid) { student ->
            if (student == null || student.role != "student" || student.section == null) {
                Toast.makeText(this, "Invalid QR Code: Not a valid student", Toast.LENGTH_LONG).show()
                return@getUserData
            }

            FirebaseHelper.getUserData(auth.currentUser!!.uid) { teacher ->
                if (teacher?.sections?.containsKey(student.section) != true) {
                    Toast.makeText(this, "Error: You do not handle ${student.section}.", Toast.LENGTH_LONG).show()
                    return@getUserData
                }

                val markingToast = Toast.makeText(this, "Marking ${student.fullName} present...", Toast.LENGTH_SHORT)
                markingToast.show()

                FirebaseHelper.markAttendance(student.uid, student.section) { success, error ->
                    markingToast.cancel()
                    if (success) {
                        Toast.makeText(this, "${student.fullName} marked PRESENT for ${student.section}", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "Error: $error", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // --- Toolbar Logout Menu ---

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.dashboard_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                auth.signOut()
                goToLogin()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun goToLogin() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}