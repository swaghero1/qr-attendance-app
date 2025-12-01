package com.example.qrattendanceapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.qrattendanceapp.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // --- Check if user is already logged in ---
        if (auth.currentUser != null) {
            // User is already logged in, redirect them
            showLoading(true)
            redirectUser(auth.currentUser!!.uid)
            return // Skip remaining setup
        }

        // --- Setup Listeners for Login ---
        binding.btnLogin.setOnClickListener {
            handleLogin()
        }

        binding.tvGoToSignup.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }

    private fun handleLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        showLoading(true)
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                authResult.user?.uid?.let {
                    redirectUser(it)
                } ?: run {
                    showLoading(false)
                    Toast.makeText(this, "Login failed. User not found.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                showLoading(false)
                Toast.makeText(this, "Login failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun redirectUser(uid: String) {
        // We MUST check the user's role in the database before redirecting
        FirebaseHelper.getUserData(uid) { user ->
            showLoading(false) // Hide loading once data is fetched
            if (user == null) {
                // This can happen if auth succeeds but database write failed during signup
                Toast.makeText(this, "Error: User data not found.", Toast.LENGTH_LONG).show()
                auth.signOut() // Log them out
                return@getUserData
            }

            // Redirect based on role
            val intent = when (user.role) {
                "student" -> Intent(this, StudentDashboardActivity::class.java)
                "teacher" -> Intent(this, TeacherDashboardActivity::class.java)
                else -> {
                    Toast.makeText(this, "Error: Unknown user role.", Toast.LENGTH_LONG).show()
                    auth.signOut()
                    return@getUserData
                }
            }
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !isLoading
        binding.tvGoToSignup.isEnabled = !isLoading
    }
}