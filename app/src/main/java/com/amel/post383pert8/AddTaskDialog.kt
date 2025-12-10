package com.amel.post383pert8

import android.app.DatePickerDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.Toast
import com.amel.post383pert8.databinding.UploadDialogBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.database.DatabaseReference
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTaskDialog(
    private val context: Context,
    private val tasksRef: DatabaseReference,
    private val taskToEdit: Task? = null
) {

    private val dateFormat = SimpleDateFormat("d/M/yyyy", Locale("in", "ID"))

    fun show() {
        val dialogBinding = UploadDialogBinding.inflate(LayoutInflater.from(context))

        val dialogTitle = if (taskToEdit == null) "Tambah Tugas Baru" else "Edit Tugas"
        val positiveButtonText = if (taskToEdit == null) "Simpan" else "Simpan"

        taskToEdit?.let {
            dialogBinding.editTextTitleTask.setText(it.title)
            dialogBinding.editTextDescription.setText(it.description)
            dialogBinding.editTextDeadline.setText(it.deadline)
        }

        dialogBinding.editTextDeadline.setOnClickListener {
            val calendar = Calendar.getInstance()

            if (taskToEdit != null && !taskToEdit.deadline.isNullOrEmpty()) {
                try {
                    calendar.time = dateFormat.parse(taskToEdit.deadline)!!
                } catch (_: Exception) {}
            }

            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePickerDialog = DatePickerDialog(
                context,
                { _, selectedYear, selectedMonth, selectedDay ->
                    val selectedCalendar = Calendar.getInstance()
                    selectedCalendar.set(selectedYear, selectedMonth, selectedDay)
                    dialogBinding.editTextDeadline.setText(dateFormat.format(selectedCalendar.time))
                },
                year, month, day
            )
            datePickerDialog.show()
        }

        MaterialAlertDialogBuilder(context)
            .setTitle(dialogTitle)
            .setView(dialogBinding.root)
            .setPositiveButton(positiveButtonText) { dialog, _ ->
                val title = dialogBinding.editTextTitleTask.text.toString()
                val description = dialogBinding.editTextDescription.text.toString()
                val deadline = dialogBinding.editTextDeadline.text.toString()

                if (title.isEmpty() || deadline.isEmpty()) {
                    Toast.makeText(context, "Judul dan Deadline wajib diisi!", Toast.LENGTH_SHORT).show()
                } else {
                    if (taskToEdit == null) {
                        saveDataToFirebase(title, description, deadline)
                    } else {
                        updateDataInFirebase(taskToEdit, title, description, deadline)
                    }
                }
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun saveDataToFirebase(title: String, description: String, deadline: String) {
        val id = tasksRef.push().key
        val newTask = Task(id, title, description, deadline, false)

        id?.let {
            tasksRef.child(it).setValue(newTask)
                .addOnSuccessListener {
                    Toast.makeText(context, "Tugas berhasil ditambah!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { error ->
                    Toast.makeText(context, "Gagal: ${error.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun updateDataInFirebase(task: Task, title: String, description: String, deadline: String) {
        val updatedTask = Task(task.id, title, description, deadline, task.isCompleted)

        task.id?.let {
            tasksRef.child(it).setValue(updatedTask)
                .addOnSuccessListener {
                    Toast.makeText(context, "Tugas diperbarui!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { error ->
                    Toast.makeText(context, "Gagal update: ${error.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }
}
