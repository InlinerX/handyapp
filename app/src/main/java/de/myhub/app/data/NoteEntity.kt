package de.myhub.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Normale Notiz: content = Freitext.
 * Checkliste: content = eine Zeile pro Eintrag, "0|Text" (offen) oder "1|Text" (erledigt).
 */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val colorIndex: Int = 0,
    val favorite: Boolean = false,
    val isChecklist: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
