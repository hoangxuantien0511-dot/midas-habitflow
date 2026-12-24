package com.midas.habitflow.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String? = null,
    val colorKey: String? = null,
    val createdAt: Long,
    val createdLocalDate: String,
    val archivedAt: Long? = null,
    val sortOrder: Int,
    val reminderMinuteOfDay: Int? = null,
)
