package com.textextractor.sdk.models

import com.squareup.moshi.JsonClass

/**
 * Represents a batch of screen data to be sent to the server
 */
@JsonClass(generateAdapter = true)
data class BatchData(
    val screens: List<ScreenData>,
    val batchId: String,
    val batchTimestamp: Long
)
