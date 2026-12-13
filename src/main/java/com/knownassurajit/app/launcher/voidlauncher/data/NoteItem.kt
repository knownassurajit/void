package com.knownassurajit.app.launcher.voidlauncher.data

import androidx.compose.runtime.Immutable

@Immutable
data class NoteItem(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val isCompleted: Boolean = false,
    val isStarred: Boolean = false,
    val priority: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val reminderTime: Long? = null,
)
