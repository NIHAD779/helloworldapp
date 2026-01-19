package com.textextractor.sdk.extraction

import com.textextractor.sdk.config.TextExtractorConfig
import com.textextractor.sdk.utils.Logger
import java.security.MessageDigest

/**
 * Processes and filters extracted text
 */
internal class TextCollector(private val config: TextExtractorConfig) {

    private val logger = Logger(config.enableDebugLogging)

    /**
     * Process text by checking for sensitive content and applying filters
     * @param text The raw text to process
     * @return Processed text (may be hashed or redacted)
     */
    fun processText(text: String): String {
        if (text.isBlank()) {
            return text
        }

        // Check if text matches sensitive patterns
        val isSensitive = config.sensitivePatterns.any { pattern ->
            pattern.containsMatchIn(text)
        }

        if (isSensitive) {
            logger.log("Sensitive text detected")
            return if (config.hashSensitiveData) {
                hashText(text)
            } else {
                "[REDACTED]"
            }
        }

        return text
    }

    /**
     * Hash sensitive text using SHA-256
     */
    private fun hashText(text: String): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hash = digest.digest(text.toByteArray())
            "[HASHED:${hash.joinToString("") { "%02x".format(it) }.take(16)}]"
        } catch (e: Exception) {
            logger.logError("Error hashing text", e)
            "[REDACTED]"
        }
    }
}
