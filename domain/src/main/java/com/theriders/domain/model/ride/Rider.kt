package com.theriders.domain.model.ride

/** A rider's public identity (organizer, avatar stack). */
data class Rider(
    val userId: String,
    val displayName: String?,
)
