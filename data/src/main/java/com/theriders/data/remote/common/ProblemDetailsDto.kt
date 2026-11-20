package com.theriders.data.remote.common

import kotlinx.serialization.Serializable

/** RFC 9457 body returned by the backend for every error (plus the machine-readable `code`). */
@Serializable
data class ProblemDetailsDto(
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    val code: String? = null,
)
