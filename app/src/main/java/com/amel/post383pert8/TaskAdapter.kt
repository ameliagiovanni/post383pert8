package com.amel.post383pert8

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.amel.post383pert8.databinding.ItemTaskBinding
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.database.DatabaseReference

class TaskAdapter(
    private val tasks: List<Task>,
    private val tasksRef: DatabaseReference,
    private val context: MainActivity
) :
    RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    inner class TaskViewHolder(private val binding: ItemTaskBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private var currentTask: Task? = null

        fun bind(task: Task){
            currentTask = task

            // STEP 1: Lepas listener untuk menghindari trigger saat set data
            binding.checkBoxTask.setOnCheckedChangeListener(null)

            // STEP 2: Set semua data dari task
            binding.tvTitle.text = task.title
            binding.tvDescription.text = task.description
            binding.tvDeadline.text = task.deadline
            binding.checkBoxTask.isChecked = task.isCompleted

            // STEP 3: Update tampilan berdasarkan status
            updateTaskAppearance(task.isCompleted)

            // STEP 4: Pasang listener setelah data sudah fix
            binding.checkBoxTask.setOnCheckedChangeListener { _, isChecked ->
                // Validasi bahwa ini masih task yang sama
                if (currentTask?.id != task.id) return@setOnCheckedChangeListener

                android.util.Log.d("TaskAdapter", "Checkbox clicked - Task: ${task.title}, isChecked: $isChecked")

                task.id?.let { taskId ->
                    // Buat map data untuk update ke Firebase
                    val updates = hashMapOf<String, Any>(
                        "id" to (task.id ?: ""),
                        "title" to (task.title ?: ""),
                        "description" to (task.description ?: ""),
                        "deadline" to (task.deadline ?: ""),
                        "isCompleted" to isChecked
                    )

                    android.util.Log.d("TaskAdapter", "Updating Firebase with: $updates")

                    tasksRef.child(taskId).updateChildren(updates)
                        .addOnSuccessListener {
                            android.util.Log.d("TaskAdapter", "✓ Firebase updated successfully!")
                            updateTaskAppearance(isChecked)
                            val message = if (isChecked) "Tugas Selesai! ✓" else "Tugas Belum Selesai"
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { error ->
                            android.util.Log.e("TaskAdapter", "✗ Firebase update failed: ${error.message}")
                            Toast.makeText(context, "Gagal update: ${error.message}", Toast.LENGTH_SHORT).show()
                            // Kembalikan checkbox ke state sebelumnya jika gagal
                            binding.checkBoxTask.isChecked = !isChecked
                        }
                }
            }

            binding.imageDelete.setOnClickListener {
                deleteTask(task, adapterPosition)
            }

            binding.root.setOnClickListener {
                val dialog = AddTaskDialog(context, tasksRef, task)
                dialog.show()
            }
        }

        private fun updateTaskAppearance(isCompleted: Boolean) {
            if (isCompleted) {
                // Tambahkan strikethrough dan ubah warna jadi abu-abu
                binding.tvTitle.paintFlags = binding.tvTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.tvTitle.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                binding.tvDescription.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                binding.tvDeadline.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
            } else {
                // Hapus strikethrough dan kembalikan warna normal
                binding.tvTitle.paintFlags = binding.tvTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.tvTitle.setTextColor(ContextCompat.getColor(context, android.R.color.black))
                binding.tvDescription.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                binding.tvDeadline.setTextColor(ContextCompat.getColor(context, R.color.blue_primary))
            }
        }

        private fun deleteTask(task: Task, position: Int) {
            task.id?.let { taskId ->
                tasksRef.child(taskId).removeValue()
                    .addOnSuccessListener {
                        Snackbar.make(binding.root, "Tugas dihapus", Snackbar.LENGTH_LONG)
                            .setAction("Undo") {
                                tasksRef.child(taskId).setValue(task)
                                Toast.makeText(context, "Tugas dikembalikan", Toast.LENGTH_SHORT).show()
                            }
                            .show()
                    }
                    .addOnFailureListener { error ->
                        Toast.makeText(context, "Gagal hapus: ${error.message}", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]
        holder.bind(task)
    }

    override fun getItemCount() = tasks.size
}