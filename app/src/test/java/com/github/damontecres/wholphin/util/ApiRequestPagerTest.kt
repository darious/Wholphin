package com.github.damontecres.wholphin.util

import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.successQueryResult
import com.github.damontecres.wholphin.ui.successResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.exception.TimeoutException
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class ApiRequestPagerTest {
    private val testDispatcher = StandardTestDispatcher()
    private val api = mockk<ApiClient>()
    private val libraryApi = mockk<LibraryApi>()
    private val movies = List(6) { movie(name = "Movie $it") }

    @Before
    fun setUp() {
        WholphinDispatchers.configure(testDispatcher)
        every { api.libraryApi } returns libraryApi
        coEvery { libraryApi.getItems(any<GetItemsRequest>()) } answers {
            val request = firstArg<GetItemsRequest>()
            successQueryResult(movies.drop(request.startIndex!!).take(request.limit!!), movies.size)
        }
    }

    @After
    fun tearDown() {
        WholphinDispatchers.reset()
    }

    @Test
    fun `Refreshes an item by its ID`() =
        runTest(testDispatcher) {
            val pager = ApiRequestPager(api, GetItemsRequest(), GetItemsRequestHandler, this, pageSize = 2).init()
            pager.getBlocking(3)
            coEvery { libraryApi.getItem(movies[3].id) } returns successResponse(movies[3].copy(name = "Watched"))

            pager.refreshItem(movies[3].id)

            assertEquals(listOf("Movie 0", "Movie 1", "Movie 2", "Watched"), (0..3).map { pager.getBlocking(it)?.name })
        }

    @Test
    fun `Does not fetch an item that is not shown`() =
        runTest(testDispatcher) {
            val pager = ApiRequestPager(api, GetItemsRequest(), GetItemsRequestHandler, this, pageSize = 2).init()
            pager.refreshItem(UUID.randomUUID())
            coVerify(exactly = 0) { libraryApi.getItem(any()) }
        }

    @Test
    fun `Keeps the item if it cannot be refreshed`() =
        runTest(testDispatcher) {
            val pager = ApiRequestPager(api, GetItemsRequest(), GetItemsRequestHandler, this, pageSize = 2).init()
            coEvery { libraryApi.getItem(movies[0].id) } throws TimeoutException("test")
            pager.refreshItem(movies[0].id)
            assertEquals("Movie 0", pager.getBlocking(0)?.name)
        }
}
