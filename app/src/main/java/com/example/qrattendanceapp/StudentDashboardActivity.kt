package com.example.qrattendanceapp

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.qrattendanceapp.databinding.ActivityStudentDashboardBinding
import com.google.firebase.auth.FirebaseAuth
import java.util.concurrent.Executors // We need this for the background thread

class StudentDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentDashboardBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup Toolbar
        setSupportActionBar(binding.toolbar)

        auth = FirebaseAuth.getInstance()
        val uid = auth.currentUser?.uid

        if (uid == null) {
            // Should not happen, but good to check
            goToLogin()
            return
        }

        loadUserData(uid)
        generateAndDisplayQR(uid) // This function is now safe
    }

    private fun loadUserData(uid: String) {
        FirebaseHelper.getUserData(uid) { user ->
            if (user != null) {
                binding.tvGreeting.text = "Hello! ${user.fullName}"
            } else {
                Toast.makeText(this, "Could not load user data", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * THIS IS THE NEW, FIXED FUNCTION.
     * It runs the heavy QR code generation on a background thread.
     */
    private fun generateAndDisplayQR(uid: String) {
        binding.progressBar.visibility = View.VISIBLE

        // Create a handler for the main thread
        val mainThreadHandler = Handler(Looper.getMainLooper())

        // Run the heavy work on a background thread
        Executors.newSingleThreadExecutor().execute {
            // 1. This happens in the BACKGROUND
            val qrBitmap = QRGenerator.generate(uid)

            // 2. This happens back on the MAIN thread
            mainThreadHandler.post {
                binding.progressBar.visibility = View.GONE
                if (qrBitmap != null) {
                    binding.ivQRCode.setImageBitmap(qrBitmap)
                } else {
                    Toast.makeText(this, "Failed to generate QR code", Toast.LENGTH_SHORT).show()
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