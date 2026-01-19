package com.textextractor.sdk.models

import android.os.Build
import com.squareup.moshi.JsonClass

/**
 * Contains information about the device and OS
 */
@JsonClass(generateAdapter = true)
data class DeviceInfo(
    val manufacturer: String,
    val model: String,
    val osVersion: String,
    val sdkVersion: Int,
    val screenWidth: Int,
    val screenHeight: Int,
    val locale: String
) {
    companion object {
        fun current(screenWidth: Int, screenHeight: Int, locale: String): DeviceInfo {
            return DeviceInfo(
                manufacturer = Build.MANUFACTURER,
                model = Build.MODEL,
                osVersion = Build.VERSION.RELEASE,
                sdkVersion = Build.VERSION.SDK_INT,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                locale = locale
            )
        }
    }
}
