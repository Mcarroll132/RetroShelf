package com.example.retroshelf.model

// Reference: GenAI (Claude, Anthropic) helped write the IGDB / Twitch network code in this file.

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.retroshelf.BuildConfig
import com.example.retroshelf.data.ItemDao
import com.example.retroshelf.data.ItemEntity
import com.example.retroshelf.network.GameLookupResult
import com.example.retroshelf.network.IgdbApiService
import com.example.retroshelf.network.IgdbGame
import com.example.retroshelf.network.IgdbQuery
import com.example.retroshelf.network.RetrofitInstance
import com.example.retroshelf.network.TwitchTokenStore
import com.example.retroshelf.network.rankByPopularity
import com.example.retroshelf.network.toLookupResult
import com.example.retroshelf.util.BrowseSort
import com.example.retroshelf.util.ItemCategory
import com.example.retroshelf.util.ItemCondition
import com.example.retroshelf.util.Platforms
import com.example.retroshelf.util.SortOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

/** Why Look up or Browse could not show any games. */
enum class LookupProblem { NO_RESULTS, UNAVAILABLE, MISSING_KEY }

/** Shown as a snackbar with Undo after a game is added from Browse. */
data class AddedToWishlist(val itemId: Long, val title: String)

/**
 * Network feature: everything that talks to IGDB, used by the Add screen's Look up button and by
 * the Browse tab. The Retrofit services are built as in the Retrofit lab (RetrofitInstance), but
 * the calls are made here rather than in the screens so both screens share one Twitch login.
 */
class GamesViewModel(
    private val dao: ItemDao,
    private val igdbApi: IgdbApiService,
    private val tokens: TwitchTokenStore,
    private val clientId: String,
    clientSecret: String
) : ViewModel() {

    /** False when the keys are missing from local.properties. */
    private val isConfigured = clientId.isNotBlank() && clientSecret.isNotBlank()

    // ---- Look up (Add screen) ----

    private val _lookupResults = MutableStateFlow<List<GameLookupResult>>(emptyList())
    /** Games to pick from; the Add screen shows them in a dialog while this is not empty. */
    val lookupResults = _lookupResults.asStateFlow()

    private val _lookupLoading = MutableStateFlow(false)
    val lookupLoading = _lookupLoading.asStateFlow()

    private val _lookupProblem = MutableStateFlow<LookupProblem?>(null)
    val lookupProblem = _lookupProblem.asStateFlow()

    /** Searches IGDB by title and keeps the best-known matches. */
    fun lookUp(title: String) {
        if (_lookupLoading.value) return
        _lookupLoading.value = true
        _lookupProblem.value = null
        viewModelScope.launch {
            val problem = if (!isConfigured) {
                LookupProblem.MISSING_KEY
            } else {
                try {
                    val games = rankByPopularity(runQuery(IgdbQuery.searchGames(title, CANDIDATES)), LOOKUP_LIMIT)
                    _lookupResults.value = games
                    if (games.isEmpty()) LookupProblem.NO_RESULTS else null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (exception: Exception) {
                    LookupProblem.UNAVAILABLE
                }
            }
            _lookupProblem.value = problem
            _lookupLoading.value = false
        }
    }

    fun clearLookupResults() {
        _lookupResults.value = emptyList()
    }

    /** Typing a new title clears a message that belonged to the old one. */
    fun clearLookupProblem() {
        _lookupProblem.value = null
    }

    // ---- Browse tab ----

    private val _browsePlatform = MutableStateFlow<String?>(null)
    /** Platform being browsed, or null for every retro platform. */
    val browsePlatform = _browsePlatform.asStateFlow()

    private val _browseSort = MutableStateFlow(BrowseSort.POPULAR)
    val browseSort = _browseSort.asStateFlow()

    private val _browseGames = MutableStateFlow<List<GameLookupResult>>(emptyList())
    val browseGames = _browseGames.asStateFlow()

    private val _browseLoading = MutableStateFlow(false)
    /** Loading the first page (the list is empty). */
    val browseLoading = _browseLoading.asStateFlow()

    private val _loadingMore = MutableStateFlow(false)
    /** Loading the next page while the list is on screen. */
    val loadingMore = _loadingMore.asStateFlow()

    private val _endReached = MutableStateFlow(false)
    /** IGDB has no more games for this platform and sort order. */
    val endReached = _endReached.asStateFlow()

    private val _browseProblem = MutableStateFlow<LookupProblem?>(null)
    val browseProblem = _browseProblem.asStateFlow()

    /** Lower-case titles already on the wishlist, so Browse can show their star filled in. */
    val wishlistTitles: Flow<Set<String>> = dao.observeWishlist(SortOrder.TITLE_ASC.key)
        .map { items -> items.map { it.title.lowercase() }.toSet() }

    private val added = Channel<AddedToWishlist>(Channel.BUFFERED)
    /** One event per game added from Browse, for the snackbar. */
    val addedEvents: Flow<AddedToWishlist> = added.receiveAsFlow()

    /** How many games IGDB has returned so far for the current filter (the next page's offset). */
    private var nextOffset = 0
    private var browseJob: Job? = null
    private var browseStarted = false

    /** Loads the first page the first time the Browse tab is opened (not at app start). */
    fun startBrowsing() {
        if (browseStarted) return
        browseStarted = true
        reloadBrowse()
    }

    fun onBrowsePlatformChange(platform: String?) {
        if (platform == _browsePlatform.value) return
        _browsePlatform.value = platform
        reloadBrowse()
    }

    fun onBrowseSortChange(sort: BrowseSort) {
        if (sort == _browseSort.value) return
        _browseSort.value = sort
        reloadBrowse()
    }

    /** Called when the list is scrolled near its end. */
    fun loadMore() {
        if (_browseLoading.value || _loadingMore.value || _endReached.value || _browseProblem.value != null) return
        _loadingMore.value = true
        browseJob = viewModelScope.launch { loadBrowsePage() }
    }

    /** The retry button: starts again if nothing loaded, otherwise tries the next page again. */
    fun retryBrowse() {
        if (_browseGames.value.isEmpty()) {
            reloadBrowse()
        } else {
            _browseProblem.value = null
            loadMore()
        }
    }

    /**
     * INSERTs a browsed game as a wishlist item. The platform is the one being browsed, or else
     * the first platform the game came out on that the app knows.
     */
    fun addToWishlist(game: GameLookupResult) {
        viewModelScope.launch {
            val item = ItemEntity(
                title = game.title,
                category = ItemCategory.GAME.key,
                platform = _browsePlatform.value ?: Platforms.firstKnown(game.platforms) ?: Platforms.OTHER,
                itemCondition = ItemCondition.LOOSE.key,
                releaseYear = game.releaseYear,
                coverUrl = game.coverUrl,
                isWishlist = true
            )
            val id = dao.insert(item)
            added.send(AddedToWishlist(id, game.title))
        }
    }

    /** Undo after adding from Browse: DELETEs the new row again. */
    fun undoAdd(itemId: Long) {
        viewModelScope.launch { dao.getById(itemId)?.let { dao.delete(it) } }
    }

    /** Starts again from the first page, e.g. after the platform or sort order changes. */
    private fun reloadBrowse() {
        browseJob?.cancel()
        nextOffset = 0
        _browseGames.value = emptyList()
        _browseLoading.value = true
        _loadingMore.value = false
        _endReached.value = false
        _browseProblem.value = null
        browseJob = viewModelScope.launch { loadBrowsePage() }
    }

    private suspend fun loadBrowsePage() {
        if (!isConfigured) {
            _browseProblem.value = LookupProblem.MISSING_KEY
            _browseLoading.value = false
            _loadingMore.value = false
            return
        }
        try {
            val query = IgdbQuery.browseGames(
                Platforms.igdbIdsFor(_browsePlatform.value), _browseSort.value, BROWSE_PAGE_SIZE, nextOffset
            )
            val page = runQuery(query).map { it.toLookupResult() }.filter { it.title.isNotBlank() }
            nextOffset += BROWSE_PAGE_SIZE
            if (page.isEmpty()) {
                _endReached.value = true
            } else {
                // Games with equal sort values can move between pages, so skip any already shown.
                val shown = _browseGames.value.mapTo(HashSet()) { it.id }
                _browseGames.value = _browseGames.value + page.filter { it.id !in shown }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (exception: Exception) {
            _browseProblem.value = LookupProblem.UNAVAILABLE
        }
        _browseLoading.value = false
        _loadingMore.value = false
    }

    // ---- Helpers ----

    /** Sends one IGDB query; on HTTP 401 (token revoked or expired early) logs in again and retries once. */
    private suspend fun runQuery(query: String): List<IgdbGame> = try {
        igdbApi.getGames(clientId, "Bearer ${tokens.token()}", query.toRequestBody(PLAIN_TEXT))
    } catch (exception: HttpException) {
        if (exception.code() != HTTP_UNAUTHORIZED) throw exception
        tokens.clear()
        igdbApi.getGames(clientId, "Bearer ${tokens.token()}", query.toRequestBody(PLAIN_TEXT))
    }

    /** The keys come from local.properties through BuildConfig, so they never go to GitHub. */
    class Factory(private val dao: ItemDao) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(GamesViewModel::class.java))
            val tokens = TwitchTokenStore(
                RetrofitInstance.twitchApi, BuildConfig.IGDB_CLIENT_ID, BuildConfig.IGDB_CLIENT_SECRET
            )
            @Suppress("UNCHECKED_CAST")
            return GamesViewModel(
                dao, RetrofitInstance.igdbApi, tokens, BuildConfig.IGDB_CLIENT_ID, BuildConfig.IGDB_CLIENT_SECRET
            ) as T
        }
    }

    private companion object {
        val PLAIN_TEXT = "text/plain".toMediaType()
        const val HTTP_UNAUTHORIZED = 401
        /** Look up fetches this many matches, then shows the LOOKUP_LIMIT best known. */
        const val CANDIDATES = 50
        const val LOOKUP_LIMIT = 10
        const val BROWSE_PAGE_SIZE = 30
    }
}
