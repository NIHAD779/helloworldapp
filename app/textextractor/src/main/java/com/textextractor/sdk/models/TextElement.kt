package com.textextractor.sdk.models

import com.squareup.moshi.JsonClass

/**
 * Represents a single text element extracted from the screen
 */
@JsonClass(generateAdapter = true)
data class TextElement(
    val text: String,
    val viewType: String,
    val viewId: String?,
    val contentDescription: String?,
    val isVisible: Boolean = true,
    val bounds: ViewBounds?
)

/**
 * Represents the position and size of a view on screen
 */
@JsonClass(generateAdapter = true)
data class ViewBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)
