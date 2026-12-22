package com.github.damontecres.wholphin.ui.util

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@Config(application = Application::class, sdk = [34])
@RunWith(RobolectricTestRunner::class)
class OpenedItemTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private class TestOwner : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this)
    }

    @Test
    fun `Only returning from an opened item refreshes it`() {
        val owner = TestOwner()
        composeTestRule.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        val refreshed = mutableListOf<UUID>()
        lateinit var onOpenItem: (UUID) -> Unit
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                onOpenItem = rememberOpenedItem { refreshed.add(it) }
            }
        }

        fun leaveAndReturn() {
            composeTestRule.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.STARTED }
            composeTestRule.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
            composeTestRule.waitForIdle()
        }

        leaveAndReturn()
        assertEquals(emptyList<UUID>(), refreshed)

        val id = UUID.randomUUID()
        composeTestRule.runOnIdle { onOpenItem.invoke(id) }
        composeTestRule.waitForIdle()
        assertEquals(emptyList<UUID>(), refreshed)
        leaveAndReturn()
        assertEquals(listOf(id), refreshed)
        leaveAndReturn()
        assertEquals(listOf(id), refreshed)
    }
}
