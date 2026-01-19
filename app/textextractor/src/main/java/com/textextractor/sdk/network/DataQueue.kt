package com.textextractor.sdk.network

import com.textextractor.sdk.models.ScreenData
import com.textextractor.sdk.utils.Logger
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.LinkedList
import java.util.Queue

/**
 * In-memory queue for batching screen data
 * For production use, consider implementing persistent storage with Room
 */
internal class DataQueue(
    private val batchSize: Int,
    private val logger: Logger
) {
    private val mutex = Mutex()
    private val queue: Queue<ScreenData> = LinkedList()

    /**
     * Add screen data to the queue
     * @param screenData The screen data to add
     * @return true if the batch is ready to be flushed
     */
    suspend fun add(screenData: ScreenData): Boolean = mutex.withLock {
        queue.offer(screenData)
        logger.log("Queue size: ${queue.size}")
        queue.size >= batchSize
    }

    /**
     * Get all items from the queue and clear it
     * @return List of screen data
     */
    suspend fun drain(): List<ScreenData> = mutex.withLock {
        val items = queue.toList()
        queue.clear()
        logger.log("Drained ${items.size} items from queue")
        items
    }

    /**
     * Get current queue size
     */
    suspend fun size(): Int = mutex.withLock {
        queue.size
    }

    /**
     * Check if queue is empty
     */
    suspend fun isEmpty(): Boolean = mutex.withLock {
        queue.isEmpty()
    }
}
