package com.midas.habitflow.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "calendar_bridges",
    indices = [Index(value = ["localDate", "reason"], unique = true)],
)
data class BridgeDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val localDate: String,
    val reason: String,
    val createdAt: Long,
)
