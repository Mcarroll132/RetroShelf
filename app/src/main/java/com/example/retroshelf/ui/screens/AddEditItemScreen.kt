package com.example.retroshelf.ui.screens

// Reference: GenAI (Claude, Anthropic) helped write the IGDB "Look up" part of this file.

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.retroshelf.R
import com.example.retroshelf.data.ItemEntity
import com.example.retroshelf.model.GamesViewModel
import com.example.retroshelf.model.ItemViewModel
import com.example.retroshelf.model.LookupProblem
import com.example.retroshelf.network.GameLookupResult
import com.example.retroshelf.ui.components.ItemThumbnail
import com.example.retroshelf.ui.components.currentLocale
import com.example.retroshelf.util.Formatters
import com.example.retroshelf.util.ItemCategory
import com.example.retroshelf.util.ItemCondition
import com.example.retroshelf.util.Platforms
import java.io.Serializable
import kotlinx.coroutines.flow.flowOf

/**
 * What the Add/Edit screen opens with: a new item (itemId 0), an item to edit, or a wishlist
 * item to move into the collection ("Got it"). Serializable so rememberSaveable can keep it.
 */
data class EditorRequest(
    val itemId: Long = NEW_ITEM,
    val wishlist: Boolean = false,
    val gotIt: Boolean = false,
    // Filled in when a game is opened from the Browse tab.
    val prefillTitle: String? = null,
    val prefillYear: Int? = null,
    val prefillCover: String? = null,
    val prefillPlatform: String? = null
) : Serializable {
    companion object {
        const val NEW_ITEM = 0L
    }
}

/**
 * Input screen, used to add a new item, edit one, or move a wishlist item into the
 * collection. Typing is kept low: category, platform, condition and date are all picked.
 * The form fields live on this screen in rememberSaveable state, like the input in the Room labs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditItemScreen(
    model: ItemViewModel,
    games: GamesViewModel,
    request: EditorRequest,
    onDone: () -> Unit
) {
    val isEditing = request.itemId != EditorRequest.NEW_ITEM
    // The item being edited (null while it loads, and always null for a new item).
    val existing by remember(request.itemId) {
        if (isEditing) model.item(request.itemId) else flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = null)

    var category by rememberSaveable { mutableStateOf(ItemCategory.GAME) }
    var title by rememberSaveable { mutableStateOf(request.prefillTitle.orEmpty()) }
    var platform by rememberSaveable {
        mutableStateOf(request.prefillPlatform?.takeIf { it in Platforms.all } ?: Platforms.all.first())
    }
    var condition by rememberSaveable { mutableStateOf(ItemCondition.LOOSE) }
    var pricePaid by rememberSaveable { mutableStateOf("") }
    var estimatedValue by rememberSaveable { mutableStateOf("") }
    var dateMillis by rememberSaveable { mutableStateOf(Formatters.todayMillis()) }
    var isWishlist by rememberSaveable { mutableStateOf(request.wishlist) }
    var notes by rememberSaveable { mutableStateOf("") }
    var releaseYear by rememberSaveable { mutableStateOf(request.prefillYear) }
    var coverUrl by rememberSaveable { mutableStateOf(request.prefillCover) }
    // Set after the first Save or Look up attempt so an empty title is only flagged then.
    var showTitleError by rememberSaveable { mutableStateOf(false) }

    // Editing: copy the stored item into the fields once, when it has loaded.
    var filledIn by rememberSaveable { mutableStateOf(!isEditing) }
    LaunchedEffect(existing) {
        val item = existing
        if (item == null || filledIn) return@LaunchedEffect
        category = ItemCategory.fromKey(item.category)
        title = item.title
        platform = item.platform
        condition = ItemCondition.fromKey(item.itemCondition)
        pricePaid = Formatters.priceInput(item.pricePaid)
        estimatedValue = Formatters.priceInput(item.estimatedValue)
        // "Got it": the item was bought today, so the switch is off and the date is today.
        dateMillis = if (request.gotIt) Formatters.todayMillis() else item.dateAcquired ?: Formatters.todayMillis()
        isWishlist = if (request.gotIt) false else item.isWishlist
        notes = item.notes.orEmpty()
        releaseYear = item.releaseYear
        coverUrl = item.coverUrl
        filledIn = true
    }

    // Validation: a price may be blank (unknown); otherwise it must be a number that is not negative.
    val pricePaidValue = priceOrNull(pricePaid)
    val estimatedValueValue = priceOrNull(estimatedValue)
    val pricePaidError = pricePaid.isNotBlank() && pricePaidValue == null
    val estimatedValueError = estimatedValue.isNotBlank() && estimatedValueValue == null
    val titleError = showTitleError && title.isBlank()

    // ---- Network feature: Look up (IGDB) ----
    val lookupResults by games.lookupResults.collectAsStateWithLifecycle()
    val lookupLoading by games.lookupLoading.collectAsStateWithLifecycle()
    val lookupProblem by games.lookupProblem.collectAsStateWithLifecycle()
    // Leaving the form clears its lookup results and message, so the next form starts clean.
    DisposableEffect(Unit) {
        onDispose {
            games.clearLookupResults()
            games.clearLookupProblem()
        }
    }
    // ---- End of Look up ----

    /** Validates the form, then INSERTs a new item or UPDATEs the existing one. */
    fun save() {
        if (title.isBlank() || pricePaidError || estimatedValueError) {
            showTitleError = true
            return
        }
        val base = existing ?: ItemEntity(title = "", category = "", platform = "", itemCondition = "")
        model.save(
            base.copy(
                title = title.trim(),
                category = category.key,
                platform = platform,
                itemCondition = condition.key,
                pricePaid = pricePaidValue,
                estimatedValue = estimatedValueValue,
                // Wishlist items have not been bought yet, so they have no date.
                dateAcquired = if (isWishlist) null else dateMillis,
                releaseYear = releaseYear,
                coverUrl = coverUrl,
                isWishlist = isWishlist,
                notes = notes.trim().ifBlank { null }
            )
        )
        onDone()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            when {
                                request.gotIt -> R.string.move_to_collection
                                isEditing -> R.string.edit_item
                                else -> R.string.add_item
                            }
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (!filledIn) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Category: a four-option toggle instead of typing.
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = ItemCategory.entries
                options.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = category == option,
                        onClick = { category = option },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        // No tick icon, so four labels fit on a narrow phone.
                        icon = {}
                    ) {
                        Text(
                            // "Accessory" is too long for a quarter of a narrow screen.
                            text = stringResource(
                                if (option == ItemCategory.ACCESSORY) R.string.category_accessory_short
                                else option.label
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }

            TitleAndLookup(
                title = title,
                onTitleChange = {
                    title = it
                    // Typing a new title clears a lookup message that belonged to the old one.
                    games.clearLookupProblem()
                },
                titleError = titleError,
                // The online lookup only knows about games.
                canLookUp = category == ItemCategory.GAME,
                lookupLoading = lookupLoading,
                lookupProblem = lookupProblem,
                onLookUp = {
                    if (title.isBlank()) showTitleError = true else games.lookUp(title)
                },
                category = category,
                coverUrl = coverUrl,
                releaseYear = releaseYear
            )

            DropdownField(
                label = stringResource(R.string.platform_label),
                valueText = platform,
                options = Platforms.all,
                optionText = { it },
                onSelect = { platform = it }
            )

            DropdownField(
                label = stringResource(R.string.condition_label),
                valueText = stringResource(condition.label),
                options = ItemCondition.entries,
                optionText = { stringResource(it.label) },
                onSelect = { condition = it }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PriceField(
                    value = pricePaid,
                    onValueChange = { pricePaid = it },
                    label = stringResource(R.string.price_paid_label),
                    isError = pricePaidError,
                    modifier = Modifier.weight(1f)
                )
                PriceField(
                    value = estimatedValue,
                    onValueChange = { estimatedValue = it },
                    label = stringResource(R.string.estimated_value_label),
                    isError = estimatedValueError,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.wishlist_switch),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(R.string.wishlist_switch_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = isWishlist, onCheckedChange = { isWishlist = it })
            }

            // A wishlist item has not been bought yet, so it has no date.
            if (!isWishlist) {
                DateField(dateMillis = dateMillis, onDateChange = { dateMillis = it })
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.notes_label)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = ::save,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(stringResource(if (isEditing) R.string.save_changes else R.string.save_item))
            }
        }
    }

    if (lookupResults.isNotEmpty()) {
        LookupResultsDialog(
            results = lookupResults,
            onPick = { game ->
                // Fills the form from the game the user picked.
                title = game.title
                releaseYear = game.releaseYear
                coverUrl = game.coverUrl
                platform = Platforms.firstKnown(game.platforms) ?: platform
                games.clearLookupResults()
            },
            onDismiss = games::clearLookupResults
        )
    }
}

/** Blank or invalid text gives null; prices must be 0 or more (and not absurdly large). */
private fun priceOrNull(text: String): Double? =
    Formatters.parseDecimal(text)?.takeIf { it >= 0 && it <= MAX_PRICE }

private const val MAX_PRICE = 1_000_000.0

/** Title field with the "Look up" button (network feature) and its result or error message. */
@Composable
private fun TitleAndLookup(
    title: String,
    onTitleChange: (String) -> Unit,
    titleError: Boolean,
    canLookUp: Boolean,
    lookupLoading: Boolean,
    lookupProblem: LookupProblem?,
    onLookUp: () -> Unit,
    category: ItemCategory,
    coverUrl: String?,
    releaseYear: Int?
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text(stringResource(R.string.title_label)) },
                isError = titleError,
                supportingText = if (titleError) {
                    { Text(stringResource(R.string.error_title)) }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.weight(1f)
            )
            if (canLookUp) {
                FilledTonalButton(
                    onClick = onLookUp,
                    enabled = !lookupLoading,
                    // Lines the button up with the text field box (below its floating label).
                    modifier = Modifier.padding(top = 8.dp).heightIn(min = 56.dp)
                ) {
                    if (lookupLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(stringResource(R.string.look_up), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }

        lookupProblem?.let { problem ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        when (problem) {
                            LookupProblem.NO_RESULTS -> R.string.lookup_no_results
                            LookupProblem.UNAVAILABLE -> R.string.lookup_unavailable
                            LookupProblem.MISSING_KEY -> R.string.lookup_missing_key
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // Shows what the lookup filled in, so the user can see it worked.
        if (coverUrl != null || releaseYear != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemThumbnail(category = category, coverUrl = coverUrl, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = releaseYear?.let { stringResource(R.string.lookup_filled_year, it) }
                        ?: stringResource(R.string.lookup_filled),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PriceField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        prefix = { Text("€") },
        isError = isError,
        supportingText = if (isError) {
            { Text(stringResource(R.string.error_price)) }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next
        ),
        modifier = modifier
    )
}

/** Read-only field that opens a menu of fixed options, so nothing has to be typed. */
@Composable
private fun <T> DropdownField(
    label: String,
    valueText: String,
    options: List<T>,
    optionText: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedTextField(
            value = valueText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        // Transparent layer on top of the field so a tap anywhere on it opens the menu.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClickLabel = label, role = Role.DropdownList) { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionText(option)) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

/** Read-only date field that opens the Material date picker. Defaults to today. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(dateMillis: Long, onDateChange: (Long) -> Unit) {
    val locale = currentLocale()
    var showPicker by remember { mutableStateOf(false) }

    Box {
        OutlinedTextField(
            value = Formatters.date(dateMillis, locale),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.date_acquired_label)) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(
                    onClickLabel = stringResource(R.string.pick_date),
                    role = Role.Button
                ) { showPicker = true }
        )
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = Formatters.toPickerMillis(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onDateChange(Formatters.fromPickerMillis(it)) }
                    showPicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** Games found by the online lookup. Picking one fills in the form. */
@Composable
private fun LookupResultsDialog(
    results: List<GameLookupResult>,
    onPick: (GameLookupResult) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lookup_pick_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                results.forEach { game ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onPick(game) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ItemThumbnail(
                            category = ItemCategory.GAME,
                            coverUrl = game.coverUrl,
                            size = 48.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = game.title, style = MaterialTheme.typography.bodyLarge)
                            val details = listOfNotNull(
                                game.releaseYear?.toString(),
                                game.platforms.take(3).joinToString(", ").ifBlank { null }
                            ).joinToString(" · ")
                            if (details.isNotBlank()) {
                                Text(
                                    text = details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                }
                // Credit the source of the game data wherever it is shown.
                Text(
                    text = stringResource(R.string.igdb_credit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
