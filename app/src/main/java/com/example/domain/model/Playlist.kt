package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Playlist(
    val id: Long,
    val name: String,
    val songs: List<Song> = emptyList(),
    val coverUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
