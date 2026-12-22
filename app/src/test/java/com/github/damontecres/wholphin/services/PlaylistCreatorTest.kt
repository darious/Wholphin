package com.github.damontecres.wholphin.services

import com.github.damontecres.wholphin.test.item
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.successQueryResult
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistCreatorTest {
    private val api = mockk<ApiClient>()
    private val libraryApi = mockk<LibraryApi>()
    private val creator = PlaylistCreator(mockk(relaxed = true), api, mockk(relaxed = true))
    private val collection = item(BaseItemKind.BOX_SET)

    private fun sortFor(block: suspend () -> Unit): ItemSortBy? {
        val request = slot<GetItemsRequest>()
        every { api.libraryApi } returns libraryApi
        coEvery { libraryApi.getItems(capture(request)) } returns successQueryResult(listOf(movie()))
        runTest { block() }
        return request.captured.sortBy?.first()
    }

    @Test
    fun `Collections play in release order`() {
        assertEquals(ItemSortBy.PREMIERE_DATE, sortFor { creator.createFrom(collection) })
        assertEquals(ItemSortBy.PREMIERE_DATE, sortFor { creator.createFrom(collection, sortAndDirection = null) })
    }

    @Test
    fun `Collections play in the chosen order`() {
        val sort = SortAndDirection(ItemSortBy.COMMUNITY_RATING, SortOrder.DESCENDING)
        assertEquals(ItemSortBy.COMMUNITY_RATING, sortFor { creator.createFrom(collection, sortAndDirection = sort) })
        assertEquals(ItemSortBy.RANDOM, sortFor { creator.createFrom(collection, shuffled = true) })
    }

    @Test
    fun `Libraries still play by name`() {
        assertEquals(ItemSortBy.SORT_NAME, sortFor { creator.createFrom(item(BaseItemKind.COLLECTION_FOLDER)) })
    }
}
