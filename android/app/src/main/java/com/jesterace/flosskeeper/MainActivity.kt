package com.jesterace.flosskeeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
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
import com.jesterace.flosskeeper.ui.CollectionScreen
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import com.jesterace.flosskeeper.ui.FlossViewModel
import com.jesterace.flosskeeper.ui.PlannerScreen
import com.jesterace.flosskeeper.ui.ShoppingScreen

class MainActivity : ComponentActivity() {
    private val viewModel: FlossViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FlossKeeperTheme { FlossKeeperApp(viewModel) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlossKeeperApp(viewModel: FlossViewModel) {
    val stash by viewModel.stash.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val patternInput by viewModel.patternInput.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(AppTab.Collection) }
    Scaffold(
        topBar = { TopAppBar(title = { Text("FlossKeeper") }) },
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
        )
        AppTab.Missing -> ShoppingScreen(viewModel.colors, stash, Modifier.padding(padding))
        AppTab.Planner -> PlannerScreen(
            viewModel.colors, stash, patternInput,
            onInputChange = { viewModel.patternInput.value = it },
            modifier = Modifier.padding(padding),
        )
        }
    }
}

enum class AppTab(val label: String, val icon: ImageVector) {
    Collection("Collection", Icons.Filled.Home),
    Missing("Missing", Icons.Filled.ShoppingCart),
    Planner("Planner", Icons.AutoMirrored.Filled.List),
}
