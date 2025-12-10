package com.amel.post383pert8

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.amel.post383pert8.databinding.ActivityMainBinding
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {

    private lateinit var rvTasks: RecyclerView
    private lateinit var tasksRef: DatabaseReference
    private lateinit var binding: ActivityMainBinding
    private var allTasks = mutableListOf<Task>()
    private var currentFilter = "Semua Tugas"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        rvTasks = binding.rvTasks
        rvTasks.layoutManager = LinearLayoutManager(this)

        tasksRef = FirebaseDatabase.getInstance().getReference("tasks")

        setupFilter()
        fetchData()
        setupAddButton()
    }

    private fun setupFilter() {
        val filterOptions = arrayOf("Semua Tugas", "Aktif", "Selesai", "Prioritas Tinggi")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, filterOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerFilter.adapter = adapter

        binding.spinnerFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                currentFilter = filterOptions[position]
                applyFilter()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun fetchData() {
        tasksRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                android.util.Log.d("MainActivity", "=== FIREBASE DATA CHANGED ===")
                allTasks.clear()

                for (data in snapshot.children) {
                    android.util.Log.d("MainActivity", "Raw data: ${data.value}")

                    val task = data.getValue(Task::class.java)?.apply {
                        id = data.key
                    }

                    task?.let {
                        android.util.Log.d("MainActivity", "Parsed Task: title=${it.title}, isCompleted=${it.isCompleted}")
                        allTasks.add(it)
                    }
                }

                android.util.Log.d("MainActivity", "Total tasks loaded: ${allTasks.size}")
                applyFilter()
            }

            override fun onCancelled(error: DatabaseError) {
                android.util.Log.e("MainActivity", "Firebase error: ${error.message}")
                Toast.makeText(this@MainActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun applyFilter() {
        android.util.Log.d("MainActivity", "=== APPLYING FILTER ===")
        android.util.Log.d("MainActivity", "Total tasks: ${allTasks.size}")

        val filteredTasks = when (currentFilter) {
            "Aktif" -> {
                val result = allTasks.filter { !it.isCompleted }
                android.util.Log.d("MainActivity", "Filter Aktif: ${result.size} tasks")
                result
            }
            "Selesai" -> {
                val result = allTasks.filter { it.isCompleted }
                android.util.Log.d("MainActivity", "Filter Selesai: ${result.size} tasks")
                result.forEach {
                    android.util.Log.d("MainActivity", "  - ${it.title}: isCompleted=${it.isCompleted}")
                }
                result
            }
            "Prioritas Tinggi" -> {
                val result = allTasks.filter { task ->
                    !task.isCompleted && isDeadlineNear(task.deadline)
                }
                android.util.Log.d("MainActivity", "Filter Prioritas Tinggi: ${result.size} tasks")
                result
            }
            else -> {
                android.util.Log.d("MainActivity", "Filter Semua Tugas: ${allTasks.size} tasks")
                allTasks
            }
        }

        // Sort: tugas belum selesai dulu, baru yang sudah selesai
        val sortedTasks = filteredTasks.sortedBy { it.isCompleted }

        // Update empty state visibility
        if (sortedTasks.isEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
            binding.rvTasks.visibility = View.GONE
        } else {
            binding.emptyState.visibility = View.GONE
            binding.rvTasks.visibility = View.VISIBLE
        }

        // PENTING: Buat adapter baru setiap kali filter berubah
        rvTasks.adapter = TaskAdapter(sortedTasks, tasksRef, this)
        android.util.Log.d("MainActivity", "Adapter updated with ${sortedTasks.size} tasks")
    }

    private fun isDeadlineNear(deadline: String?): Boolean {
        if (deadline.isNullOrEmpty()) return false

        try {
            val parts = deadline.split("/")
            if (parts.size != 3) return false

            val day = parts[0].toInt()
            val month = parts[1].toInt()
            val year = parts[2].toInt()

            val deadlineTime = java.util.Calendar.getInstance().apply {
                set(year, month - 1, day, 23, 59, 59)
            }.timeInMillis

            val currentTime = System.currentTimeMillis()
            val sevenDaysInMillis = 7 * 24 * 60 * 60 * 1000L

            return deadlineTime > currentTime && (deadlineTime - currentTime) <= sevenDaysInMillis
        } catch (e: Exception) {
            return false
        }
    }

    private fun setupAddButton() {
        binding.fabAddTask.setOnClickListener {
            val dialog = AddTaskDialog(this, tasksRef)
            dialog.show()
        }
    }
}