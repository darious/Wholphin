package com.github.damontecres.wholphin.ui.util

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Hands Compose an empty accessibility tree while no enabled accessibility service can read it
 *
 * Compose maintains the tree on the main thread whenever any service is enabled, even one that cannot retrieve window
 * content, such as a button remapper or a launcher's home button redirect. On TVs that is enough to drop frames while
 * scrolling. Services that can read the screen, such as TalkBack, still get the full tree.
 */
@Composable
fun Modifier.semanticsOnlyWhenReadable(): Modifier {
    val context = LocalContext.current
    val manager =
        remember(context) { context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager }
    var readable by remember(manager) { mutableStateOf(manager.isTreeReadable()) }
    // There is no callback for individual services before Android 13, so check again when the app comes back
    LifecycleResumeEffect(manager) {
        readable = manager.isTreeReadable()
        onPauseOrDispose { }
    }
    DisposableEffect(manager) {
        val listener =
            AccessibilityManager.AccessibilityStateChangeListener { readable = manager.isTreeReadable() }
        manager.addAccessibilityStateChangeListener(listener)
        onDispose { manager.removeAccessibilityStateChangeListener(listener) }
    }
    return if (readable) this else this.clearAndSetSemantics { }
}

/**
 * False only if accessibility is on and none of the enabled services can retrieve window content
 */
internal fun AccessibilityManager.isTreeReadable(): Boolean {
    if (!isEnabled) return true
    val services = getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    return services.isEmpty() ||
        services.any {
            it.capabilities and AccessibilityServiceInfo.CAPABILITY_CAN_RETRIEVE_WINDOW_CONTENT != 0
        }
}
