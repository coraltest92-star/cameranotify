package io.heckel.ntfy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cameras")
data class Camera(
    @PrimaryKey
    val id: String,              // UUID, generated on creation
    val name: String,            // display name e.g. "Front Door"
    val rtspUrl: String,         // e.g. rtsp://192.168.1.10:554/stream
    val thumbnailUrl: String? = null,  // optional snapshot URL
    val createdAt: Long = System.currentTimeMillis()
)