package com.example.retroshelf.ui.screens

// Reference: GenAI (Claude, Anthropic) helped write the retro arcade styling in this file. See Entry 2 in the AI log.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.retroshelf.R
import com.example.retroshelf.data.ItemEntity
import com.example.retroshelf.model.ItemViewModel
import com.example.retroshelf.ui.components.ItemCard
import com.example.retroshelf.ui.components.MessageState
import com.example.retroshelf.ui.components.SortMenu
import com.example.retroshelf.ui.components.SwipeToDelete
import com.example.retroshelf.util.SortOrder
import kotlinx.coroutines.launch

/** Items the collector is still hunting for. "Got it" moves one into the collection. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
    model: ItemViewModel,
    onAddWishlistItem: () -> Unit,
    onGotIt: (Long) -> Unit,
    onOpenItem: (Long) -> Unit
) {
    var sort by rememberSaveable { mutableStateOf(SortOrder.TITLE_ASC) }
    // Null until the first result arrives from Room.
    val found by remember(sort) { model.wishlist(sort) }.collectAsStateWithLifecycle(initialValue = null)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.item_deleted)
    val undoLabel = stringResource(R.string.undo)

    fun deleteWithUndo(item: ItemEntity) {
        model.delete(item)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) model.restore(item)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_wishlist)) },
                actions = { SortMenu(selected = sort, onSelect = { sort = it }) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddWishlistItem,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_to_wishlist)
                )
            }
        }
    ) { padding ->
        val list = found
        when {
            list == null -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            list.isEmpty() -> MessageState(
                icon = Icons.Default.StarBorder,
                title = stringResource(R.string.wishlist_empty_title),
                body = stringResource(R.string.wishlist_empty_body),
                modifier = Modifier.padding(padding),
                action = {
                    Button(onClick = onAddWishlistItem) {
                        Text(stringResource(R.string.add_to_wishlist))
                    }
                }
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = list, key = { it.itemId }) { item ->
                    SwipeToDelete(onDelete = { deleteWithUndo(item) }) {
                        ItemCard(
                            item = item,
                            onClick = { onOpenItem(item.itemId) },
                            trailing = {
                                FilledTonalButton(onClick = { onGotIt(item.itemId) }) {
                                    Text(stringResource(R.string.got_it))
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
