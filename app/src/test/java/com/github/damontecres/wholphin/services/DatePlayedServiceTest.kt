package com.github.damontecres.wholphin.services

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.test.episode
import com.github.damontecres.wholphin.ui.successQueryResult
import com.github.damontecres.wholphin.util.WholphinDispatchers
import com.github.damontecres.wholphin.util.configure
import com.github.damontecres.wholphin.util.reset
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.exception.TimeoutException
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.api.operations.ShowApi
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.request.GetEpisodesRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class DatePlayedServiceTest {
    private val testDispatcher = StandardTestDispatcher()
    private val api = mockk<ApiClient>()
    private val showApi = mockk<ShowApi>()
    private val premiereDate = LocalDateTime.of(2026, 1, 1, 0, 0)
    private val datePlayed = LocalDateTime.of(2026, 2, 1, 0, 0)

    @Before
    fun setUp() {
        WholphinDispatchers.configure(testDispatcher)
        every { api.showApi } returns showApi
    }

    @After
    fun tearDown() {
        WholphinDispatchers.reset()
    }

    @Test
    fun `A failed lookup is not cached`() =
        runTest(testDispatcher) {
            val seriesId = UUID.randomUUID()
            val item = BaseItem(episode(seriesId = seriesId).copy(premiereDate = premiereDate))
            val previous =
                episode(seriesId = seriesId).copy(
                    userData =
                        UserItemDataDto(
                            playbackPositionTicks = 0,
                            playCount = 1,
                            isFavorite = false,
                            played = true,
                            key = "",
                            itemId = UUID.randomUUID(),
                            lastPlayedDate = datePlayed,
                        ),
                )
            coEvery { showApi.getEpisodes(any<GetEpisodesRequest>()) } throws
                TimeoutException("test") andThen successQueryResult(listOf(previous))
            val service = DatePlayedService(api, backgroundScope)

            assertEquals(premiereDate, service.getLastPlayed(item))
            assertEquals(datePlayed, service.getLastPlayed(item))
            assertEquals(datePlayed, service.getLastPlayed(item))
            coVerify(exactly = 2) { showApi.getEpisodes(any<GetEpisodesRequest>()) }
        }
}
