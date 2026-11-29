package com.example.retroshelf.ui.screens

// Reference: GenAI (Claude, Anthropic) helped write the retro arcade styling in this file. See Entry 2 in the AI log.

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.retroshelf.R
import com.example.retroshelf.data.ItemEntity
import com.example.retroshelf.model.ItemViewModel
import com.example.retroshelf.ui.components.ItemCard
import com.example.retroshelf.ui.components.LanguageMenu
import com.example.retroshelf.ui.components.MessageState
import com.example.retroshelf.ui.components.SortMenu
import com.example.retroshelf.ui.components.SwipeToDelete
import com.example.retroshelf.ui.components.currentLocale
import com.example.retroshelf.ui.theme.PriceStyle
import com.example.retroshelf.util.Formatters
import com.example.retroshelf.util.ItemCategory
import com.example.retroshelf.util.SortOrder
import kotlinx.coroutines.launch

/** Start screen: a searchable, scrollable list of every owned item (from Room). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
    model: ItemViewModel,
    onAddItem: () -> Unit,
    onOpenItem: (Long) -> Unit
) {
    // The search text, category filter and sort order are kept on the screen, like the text
    // input in the Room labs. rememberSaveable keeps them when the phone is rotated.
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<ItemCategory?>(null) }
    var sort by rememberSaveable { mutableStateOf(SortOrder.TITLE_ASC) }

    // Room runs the matching SELECT again whenever one of the three changes.
    // The list is null until the first result arrives, so a spinner can show meanwhile.
    val found by remember(query, category, sort) { model.collection(query, category, sort) }
        .collectAsStateWithLifecycle(initialValue = null)
    val isFiltering = query.isNotBlank() || category != null
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.item_deleted)
    val undoLabel = stringResource(R.string.undo)

    fun deleteWithUndo(item: ItemEntity) {
        model.delete(item)
        scope.launch {
            // Replace any snackbar still on screen so the newest delete is the one that can be undone.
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
                title = { Text(stringResource(R.string.app_name), color = MaterialTheme.colorScheme.secondary) },
                navigationIcon = {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    SortMenu(selected = sort, onSelect = { sort = it })
                    LanguageMenu()
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddItem,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_item)
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SearchAndFilter(
                query = query,
                category = category,
                onQueryChange = { query = it },
                onCategoryChange = { category = it }
            )
            val list = found
            when {
                list == null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                list.isEmpty() && isFiltering -> MessageState(
                    icon = Icons.Default.Search,
                    title = stringResource(R.string.no_matches_title),
                    body = stringResource(R.string.no_matches_body)
                )

                list.isEmpty() -> MessageState(
                    icon = Icons.Default.SportsEsports,
                    title = stringResource(R.string.collection_empty_title),
                    body = stringResource(R.string.collection_empty_body),
                    action = {
                        Button(onClick = model::addSampleItems) {
                            Text(stringResource(R.string.add_sample_items))
                        }
                    }
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // Extra bottom space so the last card is never hidden behind the + button.
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "header") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.item_count, list.size),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = stringResource(R.string.swipe_delete_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(items = list, key = { it.itemId }) { item ->
                        SwipeToDelete(onDelete = { deleteWithUndo(item) }) {
                            ItemCard(
                                item = item,
                                onClick = { onOpenItem(item.itemId) },
                                trailing = { ValueText(item.estimatedValue) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ValueText(value: Double?) {
    if (value == null) return
    Text(
        text = Formatters.euroWhole(value, currentLocale()),
        // Shown like an arcade score.
        style = PriceStyle,
        color = MaterialTheme.colorScheme.tertiary
    )
}

/** Search box plus one filter chip per category ("All" clears the filter). */
@Composable
private fun SearchAndFilter(
    query: String,
    category: ItemCategory?,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (ItemCategory?) -> Unit
) {
    Column(modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.search_collection)) },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = null)
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.clear_search)
                        )
                    }
                }
            } else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = category == null,
                onClick = { onCategoryChange(null) },
                label = { Text(stringResource(R.string.filter_all)) }
            )
            ItemCategory.entries.forEach { option ->
                FilterChip(
                    selected = category == option,
                    onClick = { onCategoryChange(option) },
                    label = { Text(stringResource(option.pluralLabel)) }
                )
            }
        }
    }
}
