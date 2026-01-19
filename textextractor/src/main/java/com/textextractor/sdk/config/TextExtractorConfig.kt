package com.textextractor.sdk.config

/**
 * Configuration class for the TextExtractor SDK
 */
data class TextExtractorConfig internal constructor(
    val apiEndpoint: String,
    val apiKey: String,
    val samplingRate: Float,
    val excludedViewIds: Set<Int>,
    val excludedViewTypes: Set<String>,
    val sensitivePatterns: List<Regex>,
    val batchSize: Int,
    val flushIntervalMs: Long,
    val enableDebugLogging: Boolean,
    val hashSensitiveData: Boolean,
    val captureContentDescriptions: Boolean,
    val captureViewBounds: Boolean,
    val maxRetries: Int,
    val connectionTimeoutMs: Long,
    val readTimeoutMs: Long
) {
    /**
     * Builder class for creating TextExtractorConfig instances
     */
    class Builder {
        private var apiEndpoint: String = ""
        private var apiKey: String = ""
        private var samplingRate: Float = 1.0f
        private val excludedViewIds: MutableSet<Int> = mutableSetOf()
        private val excludedViewTypes: MutableSet<String> = mutableSetOf()
        private val sensitivePatterns: MutableList<Regex> = mutableListOf()
        private var batchSize: Int = 10
        private var flushIntervalMs: Long = 30_000L // 30 seconds
        private var enableDebugLogging: Boolean = false
        private var hashSensitiveData: Boolean = false
        private var captureContentDescriptions: Boolean = true
        private var captureViewBounds: Boolean = true
        private var maxRetries: Int = 3
        private var connectionTimeoutMs: Long = 30_000L
        private var readTimeoutMs: Long = 30_000L

        /**
         * Set the API endpoint URL where screen data will be sent
         * @param endpoint The complete URL (e.g., "https://api.example.com/analytics")
         */
        fun setApiEndpoint(endpoint: String) = apply {
            this.apiEndpoint = endpoint
        }

        /**
         * Set the API key for authentication
         * @param key The API key
         */
        fun setApiKey(key: String) = apply {
            this.apiKey = key
        }

        /**
         * Set the sampling rate for screen captures
         * @param rate A value between 0.0 and 1.0 (default: 1.0 = 100%)
         */
        fun setSamplingRate(rate: Float) = apply {
            require(rate in 0.0f..1.0f) { "Sampling rate must be between 0.0 and 1.0" }
            this.samplingRate = rate
        }

        /**
         * Exclude specific views by their resource ID
         * @param viewId The resource ID of the view to exclude
         */
        fun excludeViewsWithId(viewId: Int) = apply {
            this.excludedViewIds.add(viewId)
        }

        /**
         * Exclude multiple views by their resource IDs
         * @param viewIds The resource IDs of views to exclude
         */
        fun excludeViewsWithIds(vararg viewIds: Int) = apply {
            this.excludedViewIds.addAll(viewIds.toSet())
        }

        /**
         * Exclude views by their type (class name)
         * @param viewType The fully qualified class name (e.g., "com.example.CustomView")
         */
        fun excludeViewType(viewType: String) = apply {
            this.excludedViewTypes.add(viewType)
        }

        /**
         * Add a regex pattern to identify sensitive data
         * @param pattern The regex pattern to match sensitive text
         */
        fun addSensitivePattern(pattern: String) = apply {
            this.sensitivePatterns.add(Regex(pattern))
        }

        /**
         * Add multiple regex patterns to identify sensitive data
         * @param patterns The regex patterns to match sensitive text
         */
        fun addSensitivePatterns(vararg patterns: String) = apply {
            patterns.forEach { this.sensitivePatterns.add(Regex(it)) }
        }

        /**
         * Set the batch size for grouping screen captures
         * @param size Number of screens to batch together (default: 10)
         */
        fun setBatchSize(size: Int) = apply {
            require(size > 0) { "Batch size must be greater than 0" }
            this.batchSize = size
        }

        /**
         * Set the interval for flushing batched data
         * @param intervalMs Interval in milliseconds (default: 30000 = 30 seconds)
         */
        fun setFlushInterval(intervalMs: Long) = apply {
            require(intervalMs > 0) { "Flush interval must be greater than 0" }
            this.flushIntervalMs = intervalMs
        }

        /**
         * Enable or disable debug logging
         * @param enabled true to enable debug logging (default: false)
         */
        fun setDebugLogging(enabled: Boolean) = apply {
            this.enableDebugLogging = enabled
        }

        /**
         * Enable or disable hashing of sensitive data
         * @param enabled true to hash sensitive data (default: false)
         */
        fun setHashSensitiveData(enabled: Boolean) = apply {
            this.hashSensitiveData = enabled
        }

        /**
         * Enable or disable capturing content descriptions
         * @param enabled true to capture content descriptions (default: true)
         */
        fun setCaptureContentDescriptions(enabled: Boolean) = apply {
            this.captureContentDescriptions = enabled
        }

        /**
         * Enable or disable capturing view bounds
         * @param enabled true to capture view bounds (default: true)
         */
        fun setCaptureViewBounds(enabled: Boolean) = apply {
            this.captureViewBounds = enabled
        }

        /**
         * Set the maximum number of retries for failed network requests
         * @param retries Number of retries (default: 3)
         */
        fun setMaxRetries(retries: Int) = apply {
            require(retries >= 0) { "Max retries must be >= 0" }
            this.maxRetries = retries
        }

        /**
         * Set the connection timeout for network requests
         * @param timeoutMs Timeout in milliseconds (default: 30000)
         */
        fun setConnectionTimeout(timeoutMs: Long) = apply {
            require(timeoutMs > 0) { "Connection timeout must be greater than 0" }
            this.connectionTimeoutMs = timeoutMs
        }

        /**
         * Set the read timeout for network requests
         * @param timeoutMs Timeout in milliseconds (default: 30000)
         */
        fun setReadTimeout(timeoutMs: Long) = apply {
            require(timeoutMs > 0) { "Read timeout must be greater than 0" }
            this.readTimeoutMs = timeoutMs
        }

        /**
         * Build the configuration object
         * @return TextExtractorConfig instance
         * @throws IllegalStateException if required fields are not set
         */
        fun build(): TextExtractorConfig {
            require(apiEndpoint.isNotBlank()) { "API endpoint must be set" }
            require(apiKey.isNotBlank()) { "API key must be set" }

            return TextExtractorConfig(
                apiEndpoint = apiEndpoint,
                apiKey = apiKey,
                samplingRate = samplingRate,
                excludedViewIds = excludedViewIds.toSet(),
                excludedViewTypes = excludedViewTypes.toSet(),
                sensitivePatterns = sensitivePatterns.toList(),
                batchSize = batchSize,
                flushIntervalMs = flushIntervalMs,
                enableDebugLogging = enableDebugLogging,
                hashSensitiveData = hashSensitiveData,
                captureContentDescriptions = captureContentDescriptions,
                captureViewBounds = captureViewBounds,
                maxRetries = maxRetries,
                connectionTimeoutMs = connectionTimeoutMs,
                readTimeoutMs = readTimeoutMs
            )
        }
    }
}
