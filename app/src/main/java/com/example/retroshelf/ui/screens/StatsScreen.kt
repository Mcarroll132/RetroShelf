package com.example.retroshelf.ui.screens

// Reference: GenAI (Claude, Anthropic) helped write the retro arcade styling in this file. See Entry 2 in the AI log.

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.retroshelf.R
import com.example.retroshelf.data.CollectionTotals
import com.example.retroshelf.data.ItemEntity
import com.example.retroshelf.data.PlatformCount
import com.example.retroshelf.model.ItemViewModel
import com.example.retroshelf.sensors.RegisterSensors
import com.example.retroshelf.ui.components.ChartBar
import com.example.retroshelf.ui.components.ItemThumbnail
import com.example.retroshelf.ui.components.MessageState
import com.example.retroshelf.ui.components.PlatformBarChart
import com.example.retroshelf.ui.components.currentLocale
import com.example.retroshelf.ui.theme.ScoreStyle
import com.example.retroshelf.util.Formatters
import com.example.retroshelf.util.ItemCategory
import com.example.retroshelf.util.Platforms
import kotlin.math.sqrt

/** Totals, a chart of items per platform, and "shake to pick a random game". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    model: ItemViewModel,
    onOpenItem: (Long) -> Unit
) {
    // Null until the first result arrives from Room.
    val totals by model.totals.collectAsStateWithLifecycle(initialValue = null)
    val platformCounts by model.platformCounts.collectAsStateWithLifecycle(initialValue = emptyList())
    val suggestedGame by model.suggestedGame.collectAsStateWithLifecycle()
    val noGamesToPick by model.noGamesToPick.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val noGamesText = stringResource(R.string.no_games_to_pick)

    // ---- Sensor feature: shake the phone to pick a random game (same pattern as the sensors lab) ----
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val accelerometer = remember(manager) { manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    // Phones without an accelerometer only get the button.
    val shakeAvailable = accelerometer != null
    val listener = remember(manager) {
        object : SensorEventListener {
            private var lastShakeAt = 0L

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                // 1.0 means the phone is still (gravity only); a shake pushes it well above that.
                val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                val now = SystemClock.elapsedRealtime()
                if (gForce > SHAKE_THRESHOLD_G && now - lastShakeAt > MIN_SHAKE_GAP_MS) {
                    lastShakeAt = now
                    model.pickRandomGame()
                }
            }
        }
    }
    val sensors = remember(accelerometer) { listOf(accelerometer) }
    RegisterSensors(manager, sensors, listener)
    // ---- End of sensor feature ----

    LaunchedEffect(noGamesToPick) {
        if (noGamesToPick) {
            snackbarHostState.showSnackbar(noGamesText)
            model.noGamesMessageShown()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.statistics)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when {
            totals == null -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            totals?.itemCount == 0 -> MessageState(
                icon = Icons.Default.BarChart,
                title = stringResource(R.string.stats_empty_title),
                body = stringResource(R.string.stats_empty_body),
                modifier = Modifier.padding(padding)
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TotalsRow(totals ?: CollectionTotals())
                PlatformChartCard(platformCounts)
                ShakeCard(shakeAvailable = shakeAvailable, onPick = model::pickRandomGame)
            }
        }
    }

    suggestedGame?.let { game ->
        SuggestedGameDialog(
            game = game,
            shakeAvailable = shakeAvailable,
            onView = {
                model.dismissSuggestion()
                onOpenItem(game.itemId)
            },
            onAnother = model::pickRandomGame,
            onDismiss = model::dismissSuggestion
        )
    }
}

@Composable
private fun TotalsRow(totals: CollectionTotals) {
    val locale = currentLocale()
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(
            value = totals.itemCount.toString(),
            label = stringResource(R.string.stat_items),
            modifier = Modifier.weight(1f)
        )
        StatTile(
            value = Formatters.euroWhole(totals.totalSpent, locale),
            label = stringResource(R.string.stat_spent),
            modifier = Modifier.weight(1f)
        )
        StatTile(
            value = Formatters.euroWhole(totals.totalValue, locale),
            label = stringResource(R.string.stat_value),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    // Arcade "score" tile: dark panel, neon outline, big pixel-font number.
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = ScoreStyle,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1
            )
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** The custom Canvas bar chart. Tapping a bar shows its platform and count as text. */
@Composable
private fun PlatformChartCard(counts: List<PlatformCount>) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val selected = counts.getOrNull(selectedIndex) ?: counts.firstOrNull() ?: return
    val bars = counts.map { ChartBar(label = Platforms.shortName(it.platform), value = it.count.toDouble()) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.items_per_platform),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.platform_count, selected.platform, selected.count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            PlatformBarChart(
                bars = bars,
                selectedIndex = counts.indexOf(selected),
                onSelect = { selectedIndex = it },
                description = stringResource(R.string.chart_description)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.chart_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ShakeCard(shakeAvailable: Boolean, onPick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Vibration, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.shake_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    if (shakeAvailable) R.string.shake_body else R.string.shake_body_no_sensor
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(10.dp))
            // Same result as shaking: for phones with no accelerometer and for accessibility.
            Button(onClick = onPick, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.pick_random_game))
            }
        }
    }
}

@Composable
private fun SuggestedGameDialog(
    game: ItemEntity,
    shakeAvailable: Boolean,
    onView: () -> Unit,
    onAnother: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.play_this_tonight)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ItemThumbnail(
                    category = ItemCategory.fromKey(game.category),
                    coverUrl = game.coverUrl,
                    size = 120.dp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = game.platform,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (shakeAvailable) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.shake_again_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onView) { Text(stringResource(R.string.view)) }
        },
        dismissButton = {
            TextButton(onClick = onAnother) { Text(stringResource(R.string.another)) }
        }
    )
}

/** How hard the phone must be shaken, in g (1 g = gravity alone). */
private const val SHAKE_THRESHOLD_G = 2.5f

/** At most one pick per second, so one shake does not pick several games. */
private const val MIN_SHAKE_GAP_MS = 1000L
