package com.amel.post383pert8

data class Task(
    var id: String? = null,
    val title: String? = null,
    val description: String? = null,
    val deadline: String? = null,
    val isCompleted: Boolean = false
)