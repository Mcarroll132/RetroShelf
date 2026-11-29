package com.example.retroshelf

// Reference: GenAI (Claude, Anthropic) helped write the retro arcade styling in this file. See Entry 2 in the AI log.

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.retroshelf.data.AppDatabase
import com.example.retroshelf.model.GamesViewModel
import com.example.retroshelf.model.ItemViewModel
import com.example.retroshelf.ui.screens.AddEditItemScreen
import com.example.retroshelf.ui.screens.BrowseScreen
import com.example.retroshelf.ui.screens.CollectionScreen
import com.example.retroshelf.ui.screens.EditorRequest
import com.example.retroshelf.ui.screens.ItemDetailScreen
import com.example.retroshelf.ui.screens.StatsScreen
import com.example.retroshelf.ui.screens.WishlistScreen
import com.example.retroshelf.ui.theme.RetroShelfTheme
import com.example.retroshelf.ui.theme.TabLabelStyle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always dark, so the status and navigation bars always use light icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val database = AppDatabase.getInstance(applicationContext)
        setContent {
            RetroShelfTheme {
                // One shared ViewModel for the Room screens and one for IGDB, as in the Room labs.
                val model: ItemViewModel = viewModel(factory = ItemViewModel.Factory(database.itemDao()))
                val games: GamesViewModel = viewModel(factory = GamesViewModel.Factory(database.itemDao()))
                RetroShelfApp(model, games)
            }
        }
    }
}

/** The tabs in the navigation bar. */
private enum class Destination(@param:StringRes val label: Int, val icon: ImageVector) {
    COLLECTION(R.string.nav_collection, Icons.Default.SportsEsports),
    WISHLIST(R.string.nav_wishlist, Icons.Default.Star),
    BROWSE(R.string.nav_browse, Icons.Default.Explore),
    STATS(R.string.nav_stats, Icons.Default.BarChart)
}

/**
 * Navigation, the same way as the labs: an enum value picks the tab's screen. An item's details
 * and the Add/Edit form are shown over the tabs while openItemId / editor are set.
 * rememberSaveable keeps all three when the phone is rotated.
 */
@Composable
private fun RetroShelfApp(model: ItemViewModel, games: GamesViewModel) {
    var selected by rememberSaveable { mutableStateOf(Destination.COLLECTION) }
    val tabColors = arcadeTabColors()
    var openItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editor by rememberSaveable { mutableStateOf<EditorRequest?>(null) }

    // Database errors from the ViewModel are shown as a snackbar.
    val error by model.error.collectAsStateWithLifecycle()
    val errorText = error?.let { stringResource(it) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(errorText) {
        errorText?.let {
            snackbar.showSnackbar(it)
            model.clearError()
        }
    }

    // The phone's Back button closes the top screen first.
    BackHandler(enabled = editor != null) { editor = null }
    BackHandler(enabled = editor == null && openItemId != null) { openItemId = null }

    Box(modifier = Modifier.fillMaxSize()) {
        val request = editor
        val itemId = openItemId
        when {
            request != null -> AddEditItemScreen(
                model = model,
                games = games,
                request = request,
                onDone = { editor = null }
            )

            itemId != null -> ItemDetailScreen(
                model = model,
                itemId = itemId,
                onBack = { openItemId = null },
                onEdit = { id -> editor = EditorRequest(itemId = id) }
            )

            else -> NavigationSuiteScaffold(
                navigationSuiteItems = {
                    Destination.entries.forEach { destination ->
                        item(
                            selected = selected == destination,
                            onClick = { selected = destination },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = {
                                Text(
                                    text = stringResource(destination.label),
                                    style = TabLabelStyle,
                                    textAlign = TextAlign.Center,
                                    // Long labels (e.g. "Liosta mianta" in Irish) wrap onto a second line.
                                    maxLines = 2
                                )
                            },
                            colors = tabColors
                        )
                    }
                },
                // Arcade look: the tab bar (phones) or side rail (tablets) sits on a darker panel.
                navigationSuiteColors = NavigationSuiteDefaults.colors(
                    navigationBarContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    navigationRailContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            ) {
                when (selected) {
                    Destination.COLLECTION -> CollectionScreen(
                        model = model,
                        onAddItem = { editor = EditorRequest() },
                        onOpenItem = { id -> openItemId = id }
                    )

                    Destination.WISHLIST -> WishlistScreen(
                        model = model,
                        onAddWishlistItem = { editor = EditorRequest(wishlist = true) },
                        onGotIt = { id -> editor = EditorRequest(itemId = id, gotIt = true) },
                        onOpenItem = { id -> openItemId = id }
                    )

                    Destination.BROWSE -> BrowseScreen(
                        games = games,
                        onOpenGame = { game, platform ->
                            editor = EditorRequest(
                                wishlist = true,
                                prefillTitle = game.title,
                                prefillYear = game.releaseYear,
                                prefillCover = game.coverUrl,
                                prefillPlatform = platform
                            )
                        }
                    )

                    Destination.STATS -> StatsScreen(
                        model = model,
                        onOpenItem = { id -> openItemId = id }
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }
}

/** Selected tab: arcade-yellow icon and label on a dark yellow highlight; others in lavender. */
@Composable
private fun arcadeTabColors() = NavigationSuiteDefaults.itemColors(
    navigationBarItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.secondary,
        selectedTextColor = MaterialTheme.colorScheme.secondary,
        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    ),
    navigationRailItemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.secondary,
        selectedTextColor = MaterialTheme.colorScheme.secondary,
        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
)
