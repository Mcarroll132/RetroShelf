package com.example.retroshelf.ui.screens

// Reference: GenAI (Claude, Anthropic) helped write the retro arcade styling in this file. See Entry 2 in the AI log.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.retroshelf.R
import com.example.retroshelf.data.ItemEntity
import com.example.retroshelf.model.ItemViewModel
import com.example.retroshelf.ui.components.ItemThumbnail
import com.example.retroshelf.ui.components.currentLocale
import com.example.retroshelf.util.Formatters
import com.example.retroshelf.util.ItemCategory
import com.example.retroshelf.util.ItemCondition

/** Everything stored for one item, with Edit and Delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(
    model: ItemViewModel,
    itemId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    // Observed as a Flow, so the screen updates by itself after the item is edited.
    val item by remember(itemId) { model.item(itemId) }.collectAsStateWithLifecycle(initialValue = null)
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    // Once the item has loaded, null means it was deleted here: go back to the list.
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(item) {
        if (item != null) loaded = true else if (loaded) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.item_detail)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        val shown = item
        if (shown == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
        } else {
            ItemDetails(
                item = shown,
                onEdit = { onEdit(shown.itemId) },
                onDelete = { showDeleteDialog = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_item_title)) },
            text = { Text(stringResource(R.string.delete_item_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    item?.let(model::delete)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun ItemDetails(
    item: ItemEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = currentLocale()
    val category = ItemCategory.fromKey(item.category)
    val notSet = stringResource(R.string.not_set)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        ItemThumbnail(category = category, coverUrl = item.coverUrl, size = 160.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
        if (item.isWishlist) {
            Text(
                text = stringResource(R.string.on_wishlist),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(12.dp))

        DetailRow(stringResource(R.string.category_label), stringResource(category.label))
        DetailRow(
            stringResource(R.string.platform_label),
            item.releaseYear?.let { stringResource(R.string.platform_with_year, item.platform, it) }
                ?: item.platform
        )
        DetailRow(
            stringResource(R.string.condition_label),
            stringResource(ItemCondition.fromKey(item.itemCondition).label)
        )
        DetailRow(
            stringResource(R.string.price_paid_label),
            item.pricePaid?.let { Formatters.euro(it, locale) } ?: notSet
        )
        DetailRow(
            stringResource(R.string.estimated_value_label),
            item.estimatedValue?.let { Formatters.euro(it, locale) } ?: notSet
        )
        DetailRow(
            stringResource(R.string.date_acquired_label),
            item.dateAcquired?.let { Formatters.date(it, locale) } ?: notSet
        )
        DetailRow(stringResource(R.string.notes_label), item.notes ?: notSet)

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onEdit, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(stringResource(R.string.edit), modifier = Modifier.padding(start = 8.dp))
            }
            OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(stringResource(R.string.delete), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(0.6f)
        )
    }
    HorizontalDivider()
}
