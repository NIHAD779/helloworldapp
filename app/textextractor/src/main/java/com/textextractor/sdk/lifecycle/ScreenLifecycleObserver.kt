package com.textextractor.sdk.lifecycle

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentManager
import com.textextractor.sdk.config.TextExtractorConfig
import com.textextractor.sdk.utils.Logger
import java.lang.ref.WeakReference

/**
 * Observes activity and fragment lifecycle events to trigger text extraction
 */
internal class ScreenLifecycleObserver(
    private val config: TextExtractorConfig,
    private val onScreenResumed: (Activity, String, View?) -> Unit
) : Application.ActivityLifecycleCallbacks {

    private val logger = Logger(config.enableDebugLogging)
    private val fragmentCallbacks = FragmentLifecycleCallbacksImpl()

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        // Register fragment callbacks if activity is FragmentActivity
        if (activity is FragmentActivity) {
            activity.supportFragmentManager.registerFragmentLifecycleCallbacks(
                fragmentCallbacks,
                true // recursive
            )
        }
    }

    override fun onActivityStarted(activity: Activity) {
        // Not used
    }

    override fun onActivityResumed(activity: Activity) {
        logger.log("Activity resumed: ${activity.javaClass.simpleName}")
        
        // Wait for the view to be laid out before extracting
        val decorView = activity.window?.decorView
        decorView?.let { view ->
            if (view.isLaidOut) {
                // View is already laid out, extract immediately
                onScreenResumed(activity, activity.javaClass.simpleName, view)
            } else {
                // Wait for layout to complete
                view.viewTreeObserver.addOnGlobalLayoutListener(
                    object : android.view.ViewTreeObserver.OnGlobalLayoutListener {
                        override fun onGlobalLayout() {
                            view.viewTreeObserver.removeOnGlobalLayoutListener(this)
                            onScreenResumed(activity, activity.javaClass.simpleName, view)
                        }
                    }
                )
            }
        }
    }

    override fun onActivityPaused(activity: Activity) {
        // Not used
    }

    override fun onActivityStopped(activity: Activity) {
        // Not used
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {
        // Not used
    }

    override fun onActivityDestroyed(activity: Activity) {
        // Unregister fragment callbacks if activity is FragmentActivity
        if (activity is FragmentActivity) {
            activity.supportFragmentManager.unregisterFragmentLifecycleCallbacks(fragmentCallbacks)
        }
    }

    /**
     * Fragment lifecycle callbacks to track fragment transitions
     */
    private inner class FragmentLifecycleCallbacksImpl : FragmentManager.FragmentLifecycleCallbacks() {
        
        private val activityRefs = mutableMapOf<Fragment, WeakReference<Activity>>()

        override fun onFragmentAttached(fm: FragmentManager, fragment: Fragment, context: android.content.Context) {
            super.onFragmentAttached(fm, fragment, context)
            if (context is Activity) {
                activityRefs[fragment] = WeakReference(context)
            }
        }

        override fun onFragmentResumed(fm: FragmentManager, fragment: Fragment) {
            super.onFragmentResumed(fm, fragment)
            
            logger.log("Fragment resumed: ${fragment.javaClass.simpleName}")
            
            val activity = activityRefs[fragment]?.get() ?: fragment.activity
            activity?.let { act ->
                val fragmentView = fragment.view
                fragmentView?.let { view ->
                    if (view.isLaidOut) {
                        // View is already laid out, extract immediately
                        onScreenResumed(act, "${act.javaClass.simpleName}.${fragment.javaClass.simpleName}", view)
                    } else {
                        // Wait for layout to complete
                        view.viewTreeObserver.addOnGlobalLayoutListener(
                            object : android.view.ViewTreeObserver.OnGlobalLayoutListener {
                                override fun onGlobalLayout() {
                                    view.viewTreeObserver.removeOnGlobalLayoutListener(this)
                                    onScreenResumed(act, "${act.javaClass.simpleName}.${fragment.javaClass.simpleName}", view)
                                }
                            }
                        )
                    }
                }
            }
        }

        override fun onFragmentDetached(fm: FragmentManager, fragment: Fragment) {
            super.onFragmentDetached(fm, fragment)
            activityRefs.remove(fragment)
        }
    }
}
