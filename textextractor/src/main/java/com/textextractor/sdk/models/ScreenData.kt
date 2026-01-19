package com.textextractor.sdk.models

import com.squareup.moshi.JsonClass

/**
 * Represents the complete data captured from a screen
 */
@JsonClass(generateAdapter = true)
data class ScreenData(
    val screenName: String,
    val timestamp: Long,
    val appVersion: String,
    val deviceInfo: DeviceInfo,
    val textElements: List<TextElement>,
    val sessionId: String
)
