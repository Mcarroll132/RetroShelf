package com.example.retroshelf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.retroshelf.data.AppDatabase
import com.example.retroshelf.model.ItemViewModel
import com.example.retroshelf.ui.screens.AddEditItemScreen
import com.example.retroshelf.ui.screens.CollectionScreen
import com.example.retroshelf.ui.screens.EditorRequest
import com.example.retroshelf.ui.theme.RetroShelfTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val database = AppDatabase.getInstance(applicationContext)
        setContent {
            RetroShelfTheme {
                // One ViewModel shared by every screen, as in the Room labs.
                val model: ItemViewModel = viewModel(factory = ItemViewModel.Factory(database.itemDao()))
                RetroShelfApp(model)
            }
        }
    }
}

/** The tabs in the navigation bar. */
private enum class Destination(@param:StringRes val label: Int, val icon: ImageVector) {
    COLLECTION(R.string.nav_collection, Icons.Default.SportsEsports)
}

/**
 * Navigation, the same way as the labs: an enum value picks the tab's screen. The Add/Edit form
 * is shown over the tabs while editor is set. rememberSaveable keeps both when the phone is rotated.
 */
@Composable
private fun RetroShelfApp(model: ItemViewModel) {
    var selected by rememberSaveable { mutableStateOf(Destination.COLLECTION) }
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

    // The phone's Back button closes the form.
    BackHandler(enabled = editor != null) { editor = null }

    Box(modifier = Modifier.fillMaxSize()) {
        val request = editor
        when {
            request != null -> AddEditItemScreen(
                model = model,
                request = request,
                onDone = { editor = null }
            )

            else -> NavigationSuiteScaffold(
                navigationSuiteItems = {
                    Destination.entries.forEach { destination ->
                        item(
                            selected = selected == destination,
                            onClick = { selected = destination },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(stringResource(destination.label)) }
                        )
                    }
                }
            ) {
                when (selected) {
                    Destination.COLLECTION -> CollectionScreen(
                        model = model,
                        onAddItem = { editor = EditorRequest() },
                        onOpenItem = { /* The details screen comes next. */ }
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }
}
