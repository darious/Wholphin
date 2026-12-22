package com.github.damontecres.wholphin.test

import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityManager
import com.github.damontecres.wholphin.ui.util.isTreeReadable
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TestAccessibilityGate {
    private val blind = service(0)
    private val screenReader = service(AccessibilityServiceInfo.CAPABILITY_CAN_RETRIEVE_WINDOW_CONTENT)

    private fun service(serviceCapabilities: Int) =
        mockk<AccessibilityServiceInfo> {
            every { capabilities } returns serviceCapabilities
        }

    private fun manager(
        enabled: Boolean,
        vararg services: AccessibilityServiceInfo,
    ) = mockk<AccessibilityManager> {
        every { isEnabled } returns enabled
        every { getEnabledAccessibilityServiceList(any()) } returns services.toList()
    }

    @Test
    fun `Only services that cannot read the screen`() {
        assertFalse(manager(true, blind).isTreeReadable())
        assertFalse(manager(true, blind, blind).isTreeReadable())
    }

    @Test
    fun `Any screen reader keeps the tree`() {
        assertTrue(manager(true, screenReader).isTreeReadable())
        assertTrue(manager(true, blind, screenReader).isTreeReadable())
    }

    @Test
    fun `Unlisted services or accessibility off keep the tree`() {
        assertTrue(manager(true).isTreeReadable())
        assertTrue(manager(false).isTreeReadable())
    }
}
