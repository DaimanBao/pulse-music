package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class History(
    val id: Long = 0,
    val song: Song,
    val playedAt: Long,
    val seekPosition: Long = 0
)
