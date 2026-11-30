package com.example.eventia

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.Venue
import com.example.eventia.repositories.CatalogRepository
import com.example.eventia.repositories.CatalogEvents
import com.example.eventia.repositories.CategoryRepository
import com.example.eventia.data.connectivity.CatalogConnectivity
import com.example.eventia.ui.screens.explore.ExploreFilters
import com.example.eventia.ui.screens.explore.ExploreViewModel
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExploreFlowTest {
    @Test
    fun filtersCoalesceCancelAndRestore() = onMain {
        val repository = PendingCatalog()
        val saved = SavedStateHandle()
        val viewModel = ExploreViewModel(NoCategories, repository, saved, Offline)
        val initial = repository.requests.receive()

        viewModel.changeQuery("Co")
        viewModel.changeQuery("Compose")
        viewModel.selectCategory(7)
        initial.finished.await()
        assertTrue(repository.requests.tryReceive().isFailure)
        val filtered = repository.requests.receive()
        assertEquals(ExploreFilters("Compose", 7), filtered.filters)
        filtered.result.complete(emptyList())
        viewModel.state.first { !it.isLoading }

        val restored = ExploreViewModel(NoCategories, repository, saved, Offline)
        assertEquals(filtered.filters, restored.state.value.filters)
        val restoredRequest = repository.requests.receive()
        assertEquals(filtered.filters, restoredRequest.filters)

        restored.clearFilters()
        restoredRequest.finished.await()
        val cleared = repository.requests.receive()
        assertEquals(ExploreFilters(), cleared.filters)
        cleared.result.complete(emptyList())
        restored.state.first { !it.isLoading }
    }

    @Test
    fun refreshKeepsPreviousResultOnFailureAndCanRetry() = onMain {
        val repository = PendingCatalog()
        val viewModel = ExploreViewModel(NoCategories, repository, SavedStateHandle(), Offline)
        repository.requests.receive().result.complete(emptyList())
        val previous = viewModel.state.first { !it.isLoading }.content

        viewModel.refresh()
        assertTrue(viewModel.state.value.isLoading)
        assertSame(previous, viewModel.state.value.content)
        val refresh = repository.requests.receive()
        assertTrue(refresh.refresh)
        refresh.result.completeExceptionally(IOException())
        val failed = viewModel.state.first { !it.isLoading }
        assertTrue(failed.hasError)
        assertSame(previous, failed.content)

        viewModel.refresh()
        repository.requests.receive().result.complete(emptyList())
        val retried = viewModel.state.first { !it.isLoading }
        assertEquals(false, retried.hasError)
        assertEquals(previous, retried.content)
    }

    @Test
    fun reconnectDownloadsFullCatalogAndKeepsTheLatestFilters() = onMain {
        val repository = PendingCatalog()
        val reconnects = Channel<Unit>(Channel.UNLIMITED)
        val saved = SavedStateHandle(mapOf("exploreQuery" to "Compose"))
        val viewModel = ExploreViewModel(
            NoCategories, repository, saved, CatalogConnectivity { reconnects.receiveAsFlow() }
        )
        val initial = repository.requests.receive()
        assertEquals(ExploreFilters("Compose"), initial.filters)

        reconnects.send(Unit)
        initial.finished.await()
        val download = repository.requests.receive()
        assertEquals(initial.filters, download.filters)
        assertTrue(download.refresh)

        viewModel.selectCategory(7)
        download.finished.await()
        val restartedDownload = repository.requests.receive()
        assertEquals(ExploreFilters("Compose", 7), restartedDownload.filters)
        assertTrue(restartedDownload.refresh)
        restartedDownload.result.complete(emptyList())
        assertEquals(restartedDownload.filters, viewModel.state.first { !it.isLoading }.filters)
        reconnects.close()
    }

    private fun onMain(test: suspend () -> Unit) = runBlocking {
        withTimeout(15_000) { withContext(Dispatchers.Main.immediate) { test() } }
    }

    private val Offline = CatalogConnectivity { emptyFlow() }

    private object NoCategories : CategoryRepository {
        override suspend fun getCategories(): List<Category> = emptyList()
    }

    private class PendingCatalog : CatalogRepository {
        val requests = Channel<PendingRequest>(Channel.UNLIMITED)

        override suspend fun loadEvents(query: String?, categoryId: Long?, refresh: Boolean): CatalogEvents {
            val request = PendingRequest(ExploreFilters(query.orEmpty(), categoryId), refresh)
            return try {
                requests.send(request)
                CatalogEvents(request.result.await())
            } finally {
                request.finished.complete(Unit)
            }
        }

        override suspend fun getEvents(query: String?, categoryId: Long?): List<Event> =
            error("Explore must load through the catalog")

        override suspend fun getEvent(id: Long, authenticated: Boolean, allowSaved: Boolean): Event =
            error("Unexpected detail request")
        override suspend fun getVenues(): List<Venue> = error("Event search must not fetch venues")
        override suspend fun getVenue(id: Long): Venue = error("Event search must not fetch venue details")
        override suspend fun getVenueEvents(id: Long): List<Event> =
            error("Event search must not fetch venue events")
    }

    private class PendingRequest(val filters: ExploreFilters, val refresh: Boolean) {
        val result = CompletableDeferred<List<Event>>()
        val finished = CompletableDeferred<Unit>()
    }
}
