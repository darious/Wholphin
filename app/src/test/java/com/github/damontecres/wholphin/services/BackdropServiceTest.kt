package com.github.damontecres.wholphin.services

import androidx.datastore.core.DataStore
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.util.WholphinDispatchers
import com.github.damontecres.wholphin.util.configure
import com.github.damontecres.wholphin.util.reset
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackdropServiceTest {
    private val testDispatcher = StandardTestDispatcher()
    private val preferences = mockk<DataStore<AppPreferences>>()

    @Before
    fun setUp() {
        WholphinDispatchers.configure(testDispatcher)
        every { preferences.data } returns flowOf(AppPreferences.getDefaultInstance())
    }

    @After
    fun tearDown() {
        WholphinDispatchers.reset()
    }

    @Test
    fun `Images of items passed by are not fetched`() =
        runTest(testDispatcher) {
            val service = spyk(BackdropService(mockk(relaxed = true), mockk(), preferences))
            coEvery { service.extractColorsFromBackdrop(any()) } returns ExtractedColors.DEFAULT
            repeat(5) {
                launch { service.submit("item$it", "url$it") }
                advanceTimeBy(100)
            }
            advanceUntilIdle()

            assertEquals("url4", service.backdropFlow.value.imageUrl)
            coVerify(exactly = 1) { service.extractColorsFromBackdrop(any()) }
            coVerify(exactly = 1) { service.extractColorsFromBackdrop("url4") }
        }
}
