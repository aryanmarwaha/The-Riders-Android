package com.theriders.domain.model.ride

/**
 * A ride image. [url] is short-lived (presigned, ~1 h); cache by [mediaKey], which never changes.
 */
data class RideImage(
    val mediaKey: String,
    val url: String?,
    val width: Int?,
    val height: Int?,
    /** Needed to remove or reorder (organizer). */
    val id: String? = null,
)
