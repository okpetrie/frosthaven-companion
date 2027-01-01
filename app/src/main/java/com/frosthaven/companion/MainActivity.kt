package com.frosthaven.companion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.frosthaven.companion.ui.components.ContextualHelpSheet
import com.frosthaven.companion.ui.screens.CampaignScreen
import com.frosthaven.companion.ui.screens.DecksScreen
import com.frosthaven.companion.ui.screens.RulesScreen
import com.frosthaven.companion.ui.screens.TrackerScreen
import com.frosthaven.companion.ui.theme.FrostColors
import com.frosthaven.companion.ui.theme.FrosthavenCompanionTheme
import com.frosthaven.companion.viewmodel.FrosthavenViewModel

private enum class AppDestination(val label: String, val icon: ImageVector) {
    TRACKER("Tracker", Icons.Default.Shield),
    DECKS("Decks", Icons.Default.Style),
    RULES("Rules", Icons.AutoMirrored.Filled.MenuBook),
    CAMPAIGN("Outpost", Icons.Default.Castle),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FrosthavenCompanionTheme {
                FrosthavenApp()
            }
        }
    }
}

@Composable
private fun FrosthavenApp(viewModel: FrosthavenViewModel = viewModel()) {
    var currentDest by remember { mutableStateOf(AppDestination.TRACKER) }
    val helpTopicId by viewModel.contextualHelpId.collectAsState()
    val toastMsg by viewModel.toastMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearToast()
        }
    }

    Scaffold(
        containerColor = FrostColors.DeepNight,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = FrostColors.SlateSurface,
                contentColor = FrostColors.TextPrimary,
            ) {
                AppDestination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentDest == dest,
                        onClick = { currentDest = dest },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FrostColors.IceCyan,
                            selectedTextColor = FrostColors.IceCyan,
                            indicatorColor = FrostColors.IceCyan.copy(alpha = 0.16f),
                            unselectedIconColor = FrostColors.TextMuted,
                            unselectedTextColor = FrostColors.TextMuted,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (currentDest) {
                AppDestination.TRACKER -> TrackerScreen(
                    viewModel = viewModel,
                    onJumpToDecks = { currentDest = AppDestination.DECKS },
                )
                AppDestination.DECKS -> DecksScreen(viewModel = viewModel)
                AppDestination.RULES -> RulesScreen(viewModel = viewModel)
                AppDestination.CAMPAIGN -> CampaignScreen(
                    viewModel = viewModel,
                    onPlayScenarioInTracker = { currentDest = AppDestination.TRACKER },
                )
            }
        }
    }

    helpTopicId?.let { topic ->
        ContextualHelpSheet(
            topicId = topic,
            catalog = viewModel.catalog,
            onDismiss = { viewModel.closeHelp() },
            onSelectRelated = { rel -> viewModel.openHelp(rel) },
        )
    }
}
