package com.github.damontecres.wholphin.ui.search

import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.FavoriteWatchManager
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.services.NavDrawerService
import com.github.damontecres.wholphin.services.SeerrService
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.ui.successResponse
import com.github.damontecres.wholphin.util.WholphinDispatchers
import com.github.damontecres.wholphin.util.configure
import com.github.damontecres.wholphin.util.reset
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.model.UUID
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SearchViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val libraryApi = mockk<LibraryApi>()
    private val api = mockk<ApiClient>(relaxed = true) { every { libraryApi } returns this@SearchViewModelTest.libraryApi }
    private val favoriteWatchManager = mockk<FavoriteWatchManager>(relaxed = true)

    @Before
    fun setUp() {
        WholphinDispatchers.configure(testDispatcher)
    }

    @After
    fun tearDown() {
        WholphinDispatchers.reset()
    }

    private fun TestScope.createViewModel(): SearchViewModel {
        val navDrawerService =
            mockk<NavDrawerService> {
                every { state } returns
                    MutableStateFlow(
                        NavDrawerItemState(
                            allLibraries =
                                listOf(
                                    Library(UUID.randomUUID(), "Movies", BaseItemKind.COLLECTION_FOLDER, CollectionType.MOVIES, false),
                                ),
                        ),
                    )
            }
        return SearchViewModel(
            context = mockk(relaxed = true),
            api = api,
            navigationManager = mockk(relaxed = true),
            appPreferences = mockk(relaxed = true),
            seerrService = mockk<SeerrService> { every { active } returns flowOf(false) },
            voiceInputManager = mockk(relaxed = true),
            userPreferencesService = mockk(relaxed = true),
            serverRepository =
                mockk<ServerRepository>(relaxed = true) {
                    every { currentUser } returns null
                    every { currentUserDto } returns null
                },
            favoriteWatchManager = favoriteWatchManager,
            mediaManagementService = mockk(relaxed = true),
            serverReportService = mockk(relaxed = true),
            liveTvService = mockk(relaxed = true),
            keyValueService = mockk(relaxed = true),
            navDrawerService = navDrawerService,
        ).also { advanceUntilIdle() }
    }

    private fun response(vararg items: BaseItemDto) =
        successResponse(BaseItemDtoQueryResult(items = items.toList(), totalRecordCount = items.size, startIndex = 0))

    private fun SearchViewModel.movies(): List<BaseItem?> = (state.value.results[BaseItemKind.MOVIE] as SearchResult.Success).items

    /** Answers movie searches with [items] and any other type with nothing */
    private fun onSearch(items: suspend (query: String) -> List<BaseItemDto>) {
        coEvery { libraryApi.getItems(any<GetItemsRequest>()) } coAnswers {
            val request = firstArg<GetItemsRequest>()
            if (request.includeItemTypes == listOf(BaseItemKind.MOVIE)) {
                response(*items(request.searchTerm!!).toTypedArray())
            } else {
                response()
            }
        }
        coEvery { libraryApi.getItem(any(), any()) } coAnswers { successResponse(movie(id = firstArg(), name = "refreshed")) }
    }

    @Test
    fun `a slow response for an earlier query is ignored`() =
        runTest(testDispatcher) {
            val slow = CompletableDeferred<Unit>()
            val old = movie(name = "old")
            val new = movie(name = "new")
            onSearch { query ->
                if (query == "t") {
                    // Even if the response had already arrived when the search was cancelled
                    withContext(NonCancellable) { slow.await() }
                    listOf(old)
                } else {
                    listOf(new)
                }
            }
            val viewModel = createViewModel()

            viewModel.search("t")
            advanceUntilIdle()
            viewModel.search("the wire")
            advanceUntilIdle()
            slow.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(new.id), viewModel.movies().map { it?.id })
        }

    @Test
    fun `the card is updated after marking a result as watched`() =
        runTest(testDispatcher) {
            val movie = movie(name = "original")
            onSearch { listOf(movie) }
            val viewModel = createViewModel()
            viewModel.search("movie")
            advanceUntilIdle()

            val row =
                viewModel.state.value.includedSearchableTypes
                    .indexOf(BaseItemKind.MOVIE)
            viewModel.position.value = RowColumn(RESULTS_START + row, 0)
            viewModel.setWatched(0, movie.id, true)
            advanceUntilIdle()

            assertEquals("refreshed", viewModel.movies().single()?.name)
        }
}
