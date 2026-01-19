package com.textextractor.sdk

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.View
import android.view.WindowManager
import com.textextractor.sdk.config.TextExtractorConfig
import com.textextractor.sdk.extraction.ViewHierarchyTraverser
import com.textextractor.sdk.lifecycle.ScreenLifecycleObserver
import com.textextractor.sdk.models.BatchData
import com.textextractor.sdk.models.DeviceInfo
import com.textextractor.sdk.models.ScreenData
import com.textextractor.sdk.network.ApiClient
import com.textextractor.sdk.network.DataQueue
import com.textextractor.sdk.utils.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

/**
 * Main entry point for the TextExtractor SDK
 */
object TextExtractor {

    private var isInitialized = false
    private var isPaused = false
    private var application: Application? = null
    private var config: TextExtractorConfig? = null
    private var lifecycleObserver: ScreenLifecycleObserver? = null
    private var viewTraverser: ViewHierarchyTraverser? = null
    private var apiClient: ApiClient? = null
    private var dataQueue: DataQueue? = null
    private var logger: Logger? = null
    private var sessionId: String = UUID.randomUUID().toString()
    
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var flushJob: Job? = null

    /**
     * Initialize the SDK
     * @param application The application instance
     * @param config The SDK configuration
     */
    @Synchronized
    fun init(application: Application, config: TextExtractorConfig) {
        if (isInitialized) {
            throw IllegalStateException("TextExtractor SDK is already initialized")
        }

        this.application = application
        this.config = config
        this.logger = Logger(config.enableDebugLogging)
        this.sessionId = UUID.randomUUID().toString()

        logger?.log("Initializing TextExtractor SDK")
        logger?.log("Session ID: $sessionId")

        // Initialize components
        viewTraverser = ViewHierarchyTraverser(config)
        apiClient = ApiClient(config)
        dataQueue = DataQueue(config.batchSize, logger!!)

        // Register lifecycle observer
        lifecycleObserver = ScreenLifecycleObserver(config) { activity, screenName, view ->
            onScreenResumed(activity, screenName, view)
        }
        application.registerActivityLifecycleCallbacks(lifecycleObserver)

        // Start periodic flush job
        startFlushJob()

        isInitialized = true
        logger?.log("TextExtractor SDK initialized successfully")
    }

    /**
     * Pause text extraction
     */
    @Synchronized
    fun pause() {
        if (!isInitialized) {
            throw IllegalStateException("TextExtractor SDK is not initialized")
        }
        isPaused = true
        logger?.log("TextExtractor SDK paused")
    }

    /**
     * Resume text extraction
     */
    @Synchronized
    fun resume() {
        if (!isInitialized) {
            throw IllegalStateException("TextExtractor SDK is not initialized")
        }
        isPaused = false
        logger?.log("TextExtractor SDK resumed")
    }

    /**
     * Shutdown the SDK and cleanup resources
     */
    @Synchronized
    fun shutdown() {
        if (!isInitialized) {
            return
        }

        logger?.log("Shutting down TextExtractor SDK")

        // Unregister lifecycle observer
        lifecycleObserver?.let {
            application?.unregisterActivityLifecycleCallbacks(it)
        }

        // Cancel flush job
        flushJob?.cancel()

        // Flush remaining data
        scope.launch {
            flushQueue()
        }

        // Clear references
        lifecycleObserver = null
        viewTraverser = null
        apiClient = null
        dataQueue = null
        application = null
        config = null
        logger = null

        isInitialized = false
        logger?.log("TextExtractor SDK shutdown complete")
    }

    /**
     * Manually trigger a flush of queued data
     */
    fun flush() {
        if (!isInitialized) {
            throw IllegalStateException("TextExtractor SDK is not initialized")
        }

        scope.launch {
            flushQueue()
        }
    }

    /**
     * Called when a screen is resumed
     */
    private fun onScreenResumed(activity: Activity, screenName: String, view: View?) {
        if (!isInitialized || isPaused) {
            return
        }

        val currentConfig = config ?: return

        // Apply sampling rate
        if (currentConfig.samplingRate < 1.0f) {
            val random = Random.nextFloat()
            if (random > currentConfig.samplingRate) {
                logger?.log("Skipping screen due to sampling rate: $screenName")
                return
            }
        }

        logger?.log("Processing screen: $screenName")

        // Extract text from view hierarchy
        scope.launch(Dispatchers.Default) {
            try {
                val rootView = view ?: activity.window?.decorView
                rootView?.let {
                    val textElements = viewTraverser?.extractTextElements(it) ?: emptyList()

                    if (textElements.isNotEmpty()) {
                        val screenData = createScreenData(activity, screenName, textElements)
                        
                        // Add to queue
                        val shouldFlush = dataQueue?.add(screenData) ?: false
                        
                        // Flush if batch size reached
                        if (shouldFlush) {
                            logger?.log("Batch size reached, flushing queue")
                            flushQueue()
                        }
                    } else {
                        logger?.log("No text elements found on screen: $screenName")
                    }
                    Unit
                }
            } catch (e: Exception) {
                logger?.logError("Error processing screen: $screenName", e)
            }
        }
    }

    /**
     * Create ScreenData object
     */
    private fun createScreenData(
        activity: Activity,
        screenName: String,
        textElements: List<com.textextractor.sdk.models.TextElement>
    ): ScreenData {
        val appVersion = getAppVersion(activity)
        val deviceInfo = getDeviceInfo(activity)

        return ScreenData(
            screenName = screenName,
            timestamp = System.currentTimeMillis(),
            appVersion = appVersion,
            deviceInfo = deviceInfo,
            textElements = textElements,
            sessionId = sessionId
        )
    }

    /**
     * Get app version
     */
    private fun getAppVersion(context: Context): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            packageInfo.versionName ?: "unknown"
        } catch (e: Exception) {
            logger?.logError("Error getting app version", e)
            "unknown"
        }
    }

    /**
     * Get device information
     */
    private fun getDeviceInfo(context: Context): DeviceInfo {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val displayMetrics = DisplayMetrics()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val display = context.display
            display?.getRealMetrics(displayMetrics)
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(displayMetrics)
        }

        val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.resources.configuration.locales[0].toString()
        } else {
            @Suppress("DEPRECATION")
            context.resources.configuration.locale.toString()
        }

        return DeviceInfo.current(
            screenWidth = displayMetrics.widthPixels,
            screenHeight = displayMetrics.heightPixels,
            locale = locale
        )
    }

    /**
     * Start periodic flush job
     */
    private fun startFlushJob() {
        val currentConfig = config ?: return
        
        flushJob = scope.launch {
            while (isActive) {
                delay(currentConfig.flushIntervalMs)
                
                if (!isPaused) {
                    logger?.log("Periodic flush triggered")
                    flushQueue()
                }
            }
        }
    }

    /**
     * Flush queued data to server
     */
    private suspend fun flushQueue() {
        try {
            val queue = dataQueue ?: return
            val client = apiClient ?: return

            if (queue.isEmpty()) {
                logger?.log("Queue is empty, nothing to flush")
                return
            }

            val screens = queue.drain()
            if (screens.isEmpty()) {
                return
            }

            val batchData = BatchData(
                screens = screens,
                batchId = UUID.randomUUID().toString(),
                batchTimestamp = System.currentTimeMillis()
            )

            logger?.log("Flushing ${screens.size} screens to server")

            val result = client.sendBatch(batchData)
            
            result.onSuccess {
                logger?.log("Successfully flushed batch")
            }.onFailure { error ->
                logger?.logError("Failed to flush batch", error as? Throwable)
                // In a production implementation, you might want to re-queue failed items
            }
        } catch (e: Exception) {
            logger?.logError("Error flushing queue", e)
        }
    }
}
