package com.github.damontecres.wholphin.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.jellyfin.sdk.model.serializer.toUUIDOrNull
import java.util.UUID

/**
 * Remembers which item was opened from a page, in order to refresh it when returning to the page
 *
 * The item may have been watched, for example, so its data on the page would be outdated
 *
 * @param onReturn called with the ID of the opened item after returning to the page
 * @return a function to call with the ID of an item before opening it
 */
@Composable
fun rememberOpenedItem(onReturn: (itemId: UUID) -> Unit): (itemId: UUID) -> Unit {
    val currentOnReturn by rememberUpdatedState(onReturn)
    val openedId = rememberSaveable { mutableStateOf<String?>(null) }
    LifecycleResumeEffect(Unit) {
        openedId.value?.toUUIDOrNull()?.let {
            openedId.value = null
            currentOnReturn.invoke(it)
        }
        onPauseOrDispose { }
    }
    return remember { { openedId.value = it.toString() } }
}
