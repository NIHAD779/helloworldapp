package com.textextractor.sdk.extraction

import android.graphics.Rect
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.textextractor.sdk.config.TextExtractorConfig
import com.textextractor.sdk.models.TextElement
import com.textextractor.sdk.models.ViewBounds
import com.textextractor.sdk.utils.Logger

/**
 * Traverses the view hierarchy and extracts text from views
 */
internal class ViewHierarchyTraverser(private val config: TextExtractorConfig) {

    private val logger = Logger(config.enableDebugLogging)
    private val textCollector = TextCollector(config)

    /**
     * Extract all text elements from a view hierarchy
     * @param rootView The root view to start traversal from
     * @return List of extracted text elements
     */
    fun extractTextElements(rootView: View): List<TextElement> {
        val elements = mutableListOf<TextElement>()
        traverseView(rootView, elements)
        logger.log("Extracted ${elements.size} text elements")
        return elements
    }

    /**
     * Recursively traverse the view hierarchy
     */
    private fun traverseView(view: View, elements: MutableList<TextElement>) {
        // Skip if view is not visible
        if (view.visibility != View.VISIBLE) {
            return
        }

        // Check if view should be excluded by ID
        if (view.id != View.NO_ID && config.excludedViewIds.contains(view.id)) {
            logger.log("Skipping excluded view ID: ${view.id}")
            return
        }

        // Check if view type should be excluded
        val viewClassName = view.javaClass.name
        if (config.excludedViewTypes.contains(viewClassName)) {
            logger.log("Skipping excluded view type: $viewClassName")
            return
        }

        // Extract text from the current view
        extractFromView(view)?.let { element ->
            elements.add(element)
        }

        // If it's a ViewGroup, traverse children
        if (view is ViewGroup) {
            // Special handling for RecyclerView
            if (view is RecyclerView) {
                traverseRecyclerView(view, elements)
            } else {
                // Traverse all children
                for (i in 0 until view.childCount) {
                    val child = view.getChildAt(i)
                    traverseView(child, elements)
                }
            }
        }
    }

    /**
     * Extract text from a single view
     */
    private fun extractFromView(view: View): TextElement? {
        // Check if it's a password field
        if (view is EditText && isPasswordField(view)) {
            logger.log("Skipping password field")
            return null
        }

        val text = when (view) {
            is TextView -> view.text?.toString()
            else -> null
        }

        val contentDescription = if (config.captureContentDescriptions) {
            view.contentDescription?.toString()
        } else {
            null
        }

        // Only create element if there's text or content description
        if (text.isNullOrBlank() && contentDescription.isNullOrBlank()) {
            return null
        }

        // Get view resource ID name
        val viewId = getResourceIdName(view)

        // Get view bounds
        val bounds = if (config.captureViewBounds) {
            getViewBounds(view)
        } else {
            null
        }

        // Process the text (check for sensitive content, etc.)
        val processedText = if (!text.isNullOrBlank()) {
            textCollector.processText(text)
        } else {
            ""
        }

        return TextElement(
            text = processedText,
            viewType = view.javaClass.simpleName,
            viewId = viewId,
            contentDescription = contentDescription,
            isVisible = view.isShown,
            bounds = bounds
        )
    }

    /**
     * Special handling for RecyclerView to extract visible items
     */
    private fun traverseRecyclerView(recyclerView: RecyclerView, elements: MutableList<TextElement>) {
        logger.log("Traversing RecyclerView with ${recyclerView.childCount} visible items")
        
        // Only traverse visible items in RecyclerView
        for (i in 0 until recyclerView.childCount) {
            val child = recyclerView.getChildAt(i)
            traverseView(child, elements)
        }
    }

    /**
     * Check if an EditText is a password field
     */
    private fun isPasswordField(editText: EditText): Boolean {
        val inputType = editText.inputType
        val passwordTypes = listOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_NUMBER_VARIATION_PASSWORD
        )
        return passwordTypes.any { (inputType and it) == it }
    }

    /**
     * Get the resource ID name of a view
     */
    private fun getResourceIdName(view: View): String? {
        if (view.id == View.NO_ID) {
            return null
        }

        return try {
            view.resources.getResourceEntryName(view.id)
        } catch (e: Exception) {
            logger.logError("Error getting resource name for ID ${view.id}", e)
            null
        }
    }

    /**
     * Get the bounds of a view on screen
     */
    private fun getViewBounds(view: View): ViewBounds {
        val rect = Rect()
        view.getGlobalVisibleRect(rect)
        return ViewBounds(
            left = rect.left,
            top = rect.top,
            right = rect.right,
            bottom = rect.bottom
        )
    }
}
