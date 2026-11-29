package com.example.retroshelf.ui.screens

// Reference: GenAI (Claude, Anthropic) helped write the retro arcade styling in this file. See Entry 2 in the AI log.
// Reference: GenAI (Claude, Anthropic) helped write the IGDB Browse screen in this file.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.retroshelf.R
import com.example.retroshelf.model.GamesViewModel
import com.example.retroshelf.model.LookupProblem
import com.example.retroshelf.network.GameLookupResult
import com.example.retroshelf.ui.components.ItemThumbnail
import com.example.retroshelf.ui.components.MessageState
import com.example.retroshelf.ui.components.categoryColor
import com.example.retroshelf.util.BrowseSort
import com.example.retroshelf.util.ItemCategory
import com.example.retroshelf.util.Platforms

/**
 * Network feature: browse IGDB games for one retro platform (or all of them), sorted by
 * popularity, title, rating or release date. More games load as the list is scrolled.
 * The star adds a game to the wishlist in one tap; tapping the game opens the Add screen
 * filled in, so condition and price can be set first.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    games: GamesViewModel,
    onOpenGame: (game: GameLookupResult, browsedPlatform: String?) -> Unit
) {
    val platform by games.browsePlatform.collectAsStateWithLifecycle()
    val sort by games.browseSort.collectAsStateWithLifecycle()
    val list by games.browseGames.collectAsStateWithLifecycle()
    val loading by games.browseLoading.collectAsStateWithLifecycle()
    val loadingMore by games.loadingMore.collectAsStateWithLifecycle()
    val endReached by games.endReached.collectAsStateWithLifecycle()
    val problem by games.browseProblem.collectAsStateWithLifecycle()
    val wishlistTitles by games.wishlistTitles.collectAsStateWithLifecycle(initialValue = emptySet())
    val snackbarHostState = remember { SnackbarHostState() }
    val addedTemplate = stringResource(R.string.browse_added)
    val undoLabel = stringResource(R.string.undo_add)

    // The first page loads the first time this tab is opened.
    LaunchedEffect(Unit) { games.startBrowsing() }

    LaunchedEffect(games) {
        games.addedEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = String.format(addedTemplate, event.title),
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) games.undoAdd(event.itemId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.browse_title)) },
                actions = { BrowseSortMenu(selected = sort, onSelect = games::onBrowseSortChange) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val currentProblem = problem
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PlatformChips(selected = platform, onSelect = games::onBrowsePlatformChange)
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                list.isEmpty() && currentProblem != null -> ProblemMessage(currentProblem, games::retryBrowse)

                list.isEmpty() -> MessageState(
                    icon = Icons.Default.Search,
                    title = stringResource(R.string.browse_empty_title),
                    body = stringResource(R.string.browse_empty_body)
                )

                else -> GameList(
                    games = list,
                    platform = platform,
                    sort = sort,
                    loadingMore = loadingMore,
                    endReached = endReached,
                    hasProblem = currentProblem != null,
                    isOnWishlist = { game -> game.title.lowercase() in wishlistTitles },
                    onLoadMore = games::loadMore,
                    onRetry = games::retryBrowse,
                    onAdd = games::addToWishlist,
                    onOpen = { game -> onOpenGame(game, platform) }
                )
            }
        }
    }
}

@Composable
private fun GameList(
    games: List<GameLookupResult>,
    platform: String?,
    sort: BrowseSort,
    loadingMore: Boolean,
    endReached: Boolean,
    hasProblem: Boolean,
    isOnWishlist: (GameLookupResult) -> Boolean,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onAdd: (GameLookupResult) -> Unit,
    onOpen: (GameLookupResult) -> Unit
) {
    val listState = rememberLazyListState()

    // Back to the top whenever a different platform or sort order is picked.
    LaunchedEffect(platform, sort) { listState.scrollToItem(0) }

    // Ask for the next page when the last few games come into view.
    val nearEnd by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= listState.layoutInfo.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(nearEnd, games.size) {
        if (nearEnd) onLoadMore()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items = games, key = { it.id }) { game ->
            BrowseGameRow(
                game = game,
                onWishlist = isOnWishlist(game),
                onAdd = { onAdd(game) },
                onOpen = { onOpen(game) }
            )
        }
        item(key = "footer") {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                when {
                    loadingMore -> CircularProgressIndicator()
                    hasProblem -> TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.retry))
                    }
                    else -> Text(
                        text = stringResource(
                            if (endReached) R.string.browse_end else R.string.igdb_credit
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowseGameRow(
    game: GameLookupResult,
    onWishlist: Boolean,
    onAdd: () -> Unit,
    onOpen: () -> Unit
) {
    // Same arcade card as the Collection list: dark panel with a neon (game) border.
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(2.dp, categoryColor(ItemCategory.GAME))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ItemThumbnail(category = ItemCategory.GAME, coverUrl = game.coverUrl, size = 56.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val details = listOfNotNull(
                    game.releaseYear?.toString(),
                    game.platforms.take(2).joinToString(", ").ifBlank { null }
                ).joinToString(" · ")
                if (details.isNotBlank()) {
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            // Filled star once the game is on the wishlist; a second tap would only add a duplicate.
            IconButton(onClick = onAdd, enabled = !onWishlist) {
                Icon(
                    imageVector = if (onWishlist) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = stringResource(
                        if (onWishlist) R.string.on_wishlist else R.string.add_to_wishlist
                    ),
                    tint = if (onWishlist) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** "All retro" plus one chip per platform in the app's platform list. */
@Composable
private fun PlatformChips(selected: String?, onSelect: (String?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.browse_all_platforms)) }
        )
        Platforms.browsable.forEach { platform ->
            FilterChip(
                selected = selected == platform,
                onClick = { onSelect(platform) },
                label = { Text(platform) }
            )
        }
    }
}

@Composable
private fun BrowseSortMenu(selected: BrowseSort, onSelect: (BrowseSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    IconButton(onClick = { expanded = true }) {
        Icon(imageVector = Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.sort_by))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        Text(
            text = stringResource(R.string.sort_by),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
        BrowseSort.entries.forEach { sort ->
            DropdownMenuItem(
                text = { Text(stringResource(sort.label)) },
                onClick = {
                    expanded = false
                    onSelect(sort)
                },
                trailingIcon = if (sort == selected) {
                    { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                } else null
            )
        }
    }
}

@Composable
private fun ProblemMessage(problem: LookupProblem, onRetry: () -> Unit) {
    val missingKey = problem == LookupProblem.MISSING_KEY
    MessageState(
        icon = Icons.Default.CloudOff,
        title = stringResource(R.string.browse_unavailable_title),
        body = stringResource(if (missingKey) R.string.lookup_missing_key else R.string.browse_unavailable_body),
        action = if (missingKey) null else {
            { Button(onClick = onRetry) { Text(stringResource(R.string.retry)) } }
        }
    )
}

/** Start loading the next page when this many games are left below the screen. */
private const val LOAD_MORE_THRESHOLD = 5
