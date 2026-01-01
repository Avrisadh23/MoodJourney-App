package com.example.moodjourney

import androidx.room.Entity
import androidx.room.PrimaryKey

// Tabel untuk Riwayat Mood
@Entity(tableName = "mood_table")
data class MoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val moodName: String,
    val moodEmoji: String,
    val percentage: Int,
    val label: String,
    val date: String,
    val analysisNote: String
)

// Tabel baru untuk menyimpan Nama Pengguna
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1, // Selalu ID 1 karena hanya ada satu pengguna
    val fullName: String
)