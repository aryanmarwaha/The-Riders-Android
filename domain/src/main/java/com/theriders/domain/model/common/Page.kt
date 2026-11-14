package com.theriders.domain.model.common

/**
 * One page of a cursor-paginated list. Pass [nextCursor] back to get the following page; null means this is the
 * last page. The cursor is opaque — never parse it.
 */
data class Page<out T>(
    val items: List<T>,
    val nextCursor: String?,
) {
    val isLastPage: Boolean get() = nextCursor == null
}
