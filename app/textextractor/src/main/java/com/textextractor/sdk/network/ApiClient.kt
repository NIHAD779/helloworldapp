package com.textextractor.sdk.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.textextractor.sdk.config.TextExtractorConfig
import com.textextractor.sdk.models.BatchData
import com.textextractor.sdk.utils.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPOutputStream
import java.io.ByteArrayOutputStream

/**
 * Handles network communication with the analytics API
 */
internal class ApiClient(private val config: TextExtractorConfig) {

    private val logger = Logger(config.enableDebugLogging)
    
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(config.connectionTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(config.readTimeoutMs, TimeUnit.MILLISECONDS)
            .writeTimeout(config.readTimeoutMs, TimeUnit.MILLISECONDS)

        // Add logging interceptor if debug is enabled
        if (config.enableDebugLogging) {
            val loggingInterceptor = HttpLoggingInterceptor { message ->
                logger.log(message)
            }.apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
            builder.addInterceptor(loggingInterceptor)
        }

        builder.build()
    }

    /**
     * Send batch data to the server
     * @param batchData The batch data to send
     * @return Result indicating success or failure
     */
    suspend fun sendBatch(batchData: BatchData): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            logger.log("Sending batch with ${batchData.screens.size} screens")

            // Convert batch to JSON
            val adapter = moshi.adapter(BatchData::class.java)
            val json = adapter.toJson(batchData)

            // Compress the JSON data
            val compressedData = compressData(json)

            // Create request body
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = compressedData.toRequestBody(mediaType)

            // Build request
            val request = Request.Builder()
                .url(config.apiEndpoint)
                .addHeader("Authorization", "Bearer ${config.apiKey}")
                .addHeader("Content-Encoding", "gzip")
                .addHeader("Content-Type", "application/json")
                .post(requestBody)
                .build()

            // Execute request with retries
            var lastException: Exception? = null
            var attempt = 0

            while (attempt <= config.maxRetries) {
                try {
                    val response = okHttpClient.newCall(request).execute()
                    
                    if (response.isSuccessful) {
                        logger.log("Batch sent successfully")
                        response.close()
                        return@withContext Result.success(Unit)
                    } else {
                        val errorBody = response.body?.string() ?: "Unknown error"
                        logger.logError("Failed to send batch: ${response.code} - $errorBody")
                        response.close()
                        
                        // Don't retry on client errors (4xx)
                        if (response.code in 400..499) {
                            return@withContext Result.failure(
                                ApiException("Client error: ${response.code}", response.code)
                            )
                        }
                        
                        lastException = ApiException("Server error: ${response.code}", response.code)
                    }
                } catch (e: IOException) {
                    logger.logError("Network error on attempt ${attempt + 1}", e)
                    lastException = e
                }

                attempt++
                
                if (attempt <= config.maxRetries) {
                    // Exponential backoff
                    val delay = calculateBackoffDelay(attempt)
                    logger.log("Retrying in ${delay}ms...")
                    kotlinx.coroutines.delay(delay)
                }
            }

            // All retries failed
            Result.failure(lastException ?: Exception("Unknown error"))
        } catch (e: Exception) {
            logger.logError("Error sending batch", e)
            Result.failure(e)
        }
    }

    /**
     * Compress data using GZIP
     */
    private fun compressData(data: String): ByteArray {
        val outputStream = ByteArrayOutputStream()
        GZIPOutputStream(outputStream).use { gzip ->
            gzip.write(data.toByteArray(Charsets.UTF_8))
        }
        return outputStream.toByteArray()
    }

    /**
     * Calculate exponential backoff delay
     */
    private fun calculateBackoffDelay(attempt: Int): Long {
        val baseDelay = 1000L // 1 second
        val maxDelay = 32000L // 32 seconds
        val delay = baseDelay * (1 shl (attempt - 1)) // 2^(attempt-1) * baseDelay
        return minOf(delay, maxDelay)
    }

    /**
     * Exception for API errors
     */
    class ApiException(message: String, val statusCode: Int) : Exception(message)
}
