package com.example.qrattendanceapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.qrattendanceapp.databinding.ListItemStudentAttendanceBinding

class AttendanceAdapter(
    private var studentList: List<StudentAttendanceStatus>
) : RecyclerView.Adapter<AttendanceAdapter.AttendanceViewHolder>() {

    inner class AttendanceViewHolder(val binding: ListItemStudentAttendanceBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttendanceViewHolder {
        val binding = ListItemStudentAttendanceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AttendanceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AttendanceViewHolder, position: Int) {
        val student = studentList[position]
        with(holder.binding) {
            tvStudentName.text = student.fullName
            tvStatus.text = student.status.replaceFirstChar { it.uppercase() } // "Present" or "Absent"

            // Set background and text color based on status
            if (student.status == "present") {
                tvStatus.background = ContextCompat.getDrawable(
                    holder.itemView.context,
                    R.drawable.status_background_present
                )
            } else {
                tvStatus.background = ContextCompat.getDrawable(
                    holder.itemView.context,
                    R.drawable.status_background_absent
                )
            }
        }
    }

    override fun getItemCount(): Int = studentList.size

    fun updateData(newList: List<StudentAttendanceStatus>) {
        studentList = newList
        notifyDataSetChanged() // A simple way to refresh the list
    }
}