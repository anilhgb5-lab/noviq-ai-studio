package com.noviq.aistudio.core

data class Utility(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val offline: Boolean = true
)
