package com.personallife.app.core.data.you

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class QuickAppCategory(val label: String) {
    BELAJAR("Belajar"), KOMUNIKASI("Komunikasi"), UTILITAS("Utilitas"), HIBURAN("Hiburan"),
}

@Entity(tableName = "quick_apps", indices = [Index("packageName", unique = true)])
data class QuickApp(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val packageName: String,
    val position: Int,
    val deepLink: String? = null,
    val fallbackUrl: String? = null,
    @ColumnInfo(defaultValue = "'UTILITAS'") val category: QuickAppCategory = QuickAppCategory.UTILITAS,
)

enum class Messenger { WHATSAPP, TELEGRAM }

@Entity(tableName = "favorite_contacts")
data class FavoriteContact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val messenger: Messenger,
    val address: String,
)
