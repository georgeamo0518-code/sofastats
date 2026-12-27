package com.lucas.amorimscore.ui

data class Incident(
    val minute: Int,
    val team: String,
    val player: String,
    val type: String
)

data class PlayerRating(
    val name: String,
    val team: String,
    val rating: Double
)
