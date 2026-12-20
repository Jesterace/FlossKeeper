package com.jesterace.flosskeeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jesterace.flosskeeper.ui.CollectionScreen
import com.jesterace.flosskeeper.ui.FlossKeeperTheme
import com.jesterace.flosskeeper.ui.FlossViewModel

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
    Scaffold(
        topBar = { TopAppBar(title = { Text("FlossKeeper") }) },
        bottomBar = {
            // More tabs (shopping list, pattern planner) get added here later.
            NavigationBar {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("Collection") },
                )
            }
        },
    ) { padding ->
        CollectionScreen(
            colors = viewModel.colors,
            stash = stash,
            search = search,
            onSearchChange = { viewModel.search.value = it },
            onBobbins = viewModel::adjustBobbins,
            onSkeins = viewModel::adjustSkeins,
            onNotes = viewModel::setNotes,
            modifier = Modifier.padding(padding),
        )
    }
}
