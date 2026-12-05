package com.example.one.data

data class DiaryEntry(
    val id: Long = System.currentTimeMillis(),
    var title: String,
    var content: String,
    val createdAt: Long = System.currentTimeMillis()
)