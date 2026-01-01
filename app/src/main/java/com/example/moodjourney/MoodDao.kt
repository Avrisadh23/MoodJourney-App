package com.example.moodjourney

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodDao {
    // Fungsi untuk Mood
    @Insert
    suspend fun insertMood(mood: MoodEntry)

    @Query("SELECT * FROM mood_table ORDER BY id DESC")
    fun getAllMoods(): Flow<List<MoodEntry>>

    // Fungsi untuk User Profile
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUser(): Flow<UserProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUser(user: UserProfile)
}