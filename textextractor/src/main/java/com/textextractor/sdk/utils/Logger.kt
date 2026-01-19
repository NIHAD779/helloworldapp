package com.textextractor.sdk.utils

import android.util.Log

/**
 * Internal logger for the SDK
 */
internal class Logger(private val enabled: Boolean) {
    
    companion object {
        private const val TAG = "TextExtractorSDK"
    }

    fun log(message: String) {
        if (enabled) {
            Log.d(TAG, message)
        }
    }

    fun logError(message: String, throwable: Throwable? = null) {
        if (enabled) {
            if (throwable != null) {
                Log.e(TAG, message, throwable)
            } else {
                Log.e(TAG, message)
            }
        }
    }

    fun logWarning(message: String) {
        if (enabled) {
            Log.w(TAG, message)
        }
    }
}
