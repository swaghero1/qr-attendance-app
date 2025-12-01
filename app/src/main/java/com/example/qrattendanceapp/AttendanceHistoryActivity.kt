package com.example.qrattendanceapp

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.qrattendanceapp.databinding.ActivityAttendanceHistoryBinding
import java.util.Calendar

class AttendanceHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAttendanceHistoryBinding
    private lateinit var sectionName: String
    private lateinit var attendanceAdapter: AttendanceAdapter

    private val months = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val days = (1..31).map { it.toString() }.toTypedArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sectionName = intent.getStringExtra("SECTION_NAME") ?: "Unknown"

        // Setup Toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "$sectionName Attendance"
        supportActionBar?.setDisplayHomeAsUpEnabled(true) // Back button

        setupSpinners()
        setupRecyclerView()

        // Load data for the current date by default
        val calendar = Calendar.getInstance()
        binding.spinnerMonth.setSelection(calendar.get(Calendar.MONTH)) // 0-indexed
        binding.spinnerDay.setSelection(calendar.get(Calendar.DAY_OF_MONTH) - 1) // 1-indexed
    }

    private fun setupSpinners() {
        val monthAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, months)
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerMonth.adapter = monthAdapter

        val dayAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, days)
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerDay.adapter = dayAdapter

        val selectionListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                loadAttendanceData()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.spinnerMonth.onItemSelectedListener = selectionListener
        binding.spinnerDay.onItemSelectedListener = selectionListener
    }

    private fun setupRecyclerView() {
        attendanceAdapter = AttendanceAdapter(emptyList())
        binding.rvAttendanceList.apply {
            layoutManager = LinearLayoutManager(this@AttendanceHistoryActivity)
            adapter = attendanceAdapter
        }
    }

    private fun loadAttendanceData() {
        showLoading(true)
        val year = Calendar.getInstance().get(Calendar.YEAR).toString()
        val month = (binding.spinnerMonth.selectedItemPosition + 1).toString() // +1 for 1-indexing
        val day = binding.spinnerDay.selectedItem.toString()

        FirebaseHelper.getAttendanceForDay(sectionName, year, month, day) { studentList ->
            showLoading(false)
            if (studentList.isEmpty()) {
                binding.tvNoData.visibility = View.VISIBLE
                binding.rvAttendanceList.visibility = View.GONE
            } else {
                binding.tvNoData.visibility = View.GONE
                binding.rvAttendanceList.visibility = View.VISIBLE
                attendanceAdapter.updateData(studentList)
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.rvAttendanceList.visibility = if (isLoading) View.GONE else View.VISIBLE
        binding.tvNoData.visibility = View.GONE
    }

    override fun onSupportNavigateUp(): Boolean {
        // Handle toolbar back button
        finish()
        return true
    }
}