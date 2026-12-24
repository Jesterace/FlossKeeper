package com.jesterace.flosskeeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jesterace.flosskeeper.ui.BackupActions
import com.jesterace.flosskeeper.ui.BackupFeedback
import com.jesterace.flosskeeper.ui.BobbinMark
import com.jesterace.flosskeeper.ui.StitchLine
import com.jesterace.flosskeeper.ui.CollectionScreen
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import com.jesterace.flosskeeper.ui.FlossViewModel
import com.jesterace.flosskeeper.ui.PatternReviewDialog
import com.jesterace.flosskeeper.ui.PlannerScreen
import com.jesterace.flosskeeper.ui.ShoppingScreen
import com.jesterace.flosskeeper.ui.ThemeColor
import com.jesterace.flosskeeper.ui.ThemeMode
import com.jesterace.flosskeeper.ui.ThemePickerDialog
import com.jesterace.flosskeeper.ui.ThemePrefs
import com.jesterace.flosskeeper.ui.rememberBackupActions
import com.jesterace.flosskeeper.ui.rememberPatternPicker

class MainActivity : ComponentActivity() {
    private val viewModel: FlossViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = ThemePrefs(this)
        setContent {
            var mode by remember { mutableStateOf(prefs.mode) }
            var color by remember { mutableStateOf(prefs.color) }
            val dark = when (mode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // Keep status/navigation bar icons readable when the app's light/dark differs from the phone's.
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            FlossKeeperTheme(dark = dark, color = color) {
                FlossKeeperApp(
                    viewModel,
                    themeMode = mode,
                    themeColor = color,
                    onThemeMode = { mode = it; prefs.mode = it },
                    onThemeColor = { color = it; prefs.color = it },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlossKeeperApp(
    viewModel: FlossViewModel,
    themeMode: ThemeMode = ThemeMode.System,
    themeColor: ThemeColor = ThemeColor.Plum,
    onThemeMode: (ThemeMode) -> Unit = {},
    onThemeColor: (ThemeColor) -> Unit = {},
) {
    val stash by viewModel.stash.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val patternInput by viewModel.patternInput.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(AppTab.Collection) }
    var showTheme by rememberSaveable { mutableStateOf(false) }
    if (showTheme) {
        ThemePickerDialog(themeMode, themeColor, onThemeMode, onThemeColor, onDismiss = { showTheme = false })
    }
    val backup = rememberBackupActions(viewModel)
    val snackbar = remember { SnackbarHostState() }
    BackupFeedback(viewModel, snackbar)
    val pickPattern = rememberPatternPicker(viewModel)
    val readingPattern by viewModel.readingPattern.collectAsStateWithLifecycle()
    PatternReviewDialog(viewModel)
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { AppHeader(onTheme = { showTheme = true }, backup = backup) },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        when (tab) {
        AppTab.Collection -> CollectionScreen(
            colors = viewModel.colors,
            stash = stash,
            search = search,
            onSearchChange = { viewModel.search.value = it },
            onBobbins = viewModel::adjustBobbins,
            onSkeins = viewModel::adjustSkeins,
            onNotes = viewModel::setNotes,
            modifier = Modifier.padding(padding),
            filter = filter,
            onFilterChange = { viewModel.filter.value = it },
            onAmount = viewModel::setAmount,
        )
        AppTab.Missing -> ShoppingScreen(viewModel.colors, stash, Modifier.padding(padding))
        AppTab.Planner -> PlannerScreen(
            viewModel.colors, stash, patternInput,
            onInputChange = { viewModel.patternInput.value = it },
            modifier = Modifier.padding(padding),
            reading = readingPattern,
            onImport = pickPattern,
        )
        }
    }
}

/** Top bar: bobbin logo and app name, with a stitched line underneath. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppHeader(onTheme: () -> Unit, backup: BackupActions) {
    var menuOpen by remember { mutableStateOf(false) }
    fun pick(action: () -> Unit) { menuOpen = false; action() }
    Column {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BobbinMark(26.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("FlossKeeper", fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                }
            },
            actions = {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Theme") }, onClick = { pick(onTheme) })
                        DropdownMenuItem(text = { Text("Save backup") }, onClick = { pick(backup.save) })
                        DropdownMenuItem(text = { Text("Restore backup") }, onClick = { pick(backup.restore) })
                    }
                }
            },
        )
        StitchLine()
    }
}

enum class AppTab(val label: String, val icon: ImageVector) {
    Collection("Collection", Icons.Filled.Home),
    Missing("Missing", Icons.Filled.ShoppingCart),
    Planner("Planner", Icons.AutoMirrored.Filled.List),
}
