package com.snapreminder.domain.model

data class InputHistory(
    val id: Long = 0,
    val text: String,
    val useCount: Int = 1
)
