package com.midas.habitflow.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "zone_observations")
data class ZoneObservationEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val observedAt: Long,
    val observedLocalDate: String,
    val observedZoneId: String,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
