package com.sortly.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "reminders", indices = [Index(value = ["itemKey"], unique = true)])
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemKey: String,
    val kind: String,
    val title: String,
    val subtitle: String?,
    val amount: Double?,
    val dueDay: Long?,
    val lastFour: String?,
    val stage: String?,
    val pnr: String?,
    val route: String?,
    val vehicle: String?,
    val coach: String?,
    val seat: String?,
    val travelClass: String?,
    val gate: String?,
    val departure: String?,
    val status: String?,
    val sourceMessageId: Long,
    val sourceAddress: String,
    val updatedAt: Long,
)
