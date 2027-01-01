package com.frosthaven.companion

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.frosthaven.companion.ui.components.ContextualHelpSheet
import com.frosthaven.companion.ui.components.FrostLayoutInfo
import com.frosthaven.companion.ui.components.LocalFrostLayoutInfo
import com.frosthaven.companion.ui.components.classifyWindowWidth
import com.frosthaven.companion.ui.screens.CampaignScreen
import com.frosthaven.companion.ui.screens.DecksScreen
import com.frosthaven.companion.ui.screens.IntroGuideScreen
import com.frosthaven.companion.ui.screens.PartySetupScreen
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

private enum class SetupFlowStep { NONE, INTRO, PARTY_SETUP }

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
    val appState by viewModel.state.collectAsState()
    var currentDestName by rememberSaveable { mutableStateOf(AppDestination.TRACKER.name) }
    var setupStepName by rememberSaveable {
        mutableStateOf(
            if (appState.hasCompletedOnboarding) SetupFlowStep.NONE.name else SetupFlowStep.INTRO.name,
        )
    }
    var keepScreenAwake by rememberSaveable { mutableStateOf(false) }

    val currentDest = remember(currentDestName) {
        runCatching { AppDestination.valueOf(currentDestName) }.getOrDefault(AppDestination.TRACKER)
    }
    val setupStep = remember(setupStepName) {
        runCatching { SetupFlowStep.valueOf(setupStepName) }.getOrDefault(SetupFlowStep.NONE)
    }

    // Apply Keep Screen Awake flag for tabletop play on tablets & foldables
    val context = LocalContext.current
    DisposableEffect(keepScreenAwake) {
        val window = (context as? Activity)?.window
        if (keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Re-enter onboarding automatically when progress is reset
    LaunchedEffect(appState.hasCompletedOnboarding) {
        if (!appState.hasCompletedOnboarding && setupStep == SetupFlowStep.NONE) {
            setupStepName = SetupFlowStep.INTRO.name
        }
    }

    val helpTopicId by viewModel.contextualHelpId.collectAsState()
    val toastMsg by viewModel.toastMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearToast()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(FrostColors.DeepNight),
    ) {
        val layoutInfo = remember(maxWidth) {
            FrostLayoutInfo(
                widthDp = maxWidth,
                widthClass = classifyWindowWidth(maxWidth.value.toInt()),
            )
        }
        val useNavRail = layoutInfo.isMediumOrWider && setupStep == SetupFlowStep.NONE

        CompositionLocalProvider(LocalFrostLayoutInfo provides layoutInfo) {
            Scaffold(
                containerColor = FrostColors.DeepNight,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (setupStep == SetupFlowStep.NONE && !useNavRail) {
                        NavigationBar(
                            containerColor = FrostColors.SlateSurface,
                            contentColor = FrostColors.TextPrimary,
                        ) {
                            AppDestination.entries.forEach { dest ->
                                NavigationBarItem(
                                    selected = currentDest == dest,
                                    onClick = { currentDestName = dest.name },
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
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = FrostColors.SlateSurface,
                            contentColor = FrostColors.TextPrimary,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(Modifier.height(12.dp))
                            AppDestination.entries.forEach { dest ->
                                NavigationRailItem(
                                    selected = currentDest == dest,
                                    onClick = { currentDestName = dest.name },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label, fontSize = 11.sp) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = FrostColors.IceCyan,
                                        selectedTextColor = FrostColors.IceCyan,
                                        indicatorColor = FrostColors.IceCyan.copy(alpha = 0.16f),
                                        unselectedIconColor = FrostColors.TextMuted,
                                        unselectedTextColor = FrostColors.TextMuted,
                                    ),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            // Tabletop Keep-Screen-Awake toggle at bottom of rail
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(bottom = 12.dp),
                            ) {
                                IconButton(onClick = { keepScreenAwake = !keepScreenAwake }) {
                                    Icon(
                                        imageVector = if (keepScreenAwake) Icons.Default.BrightnessHigh else Icons.Default.BrightnessLow,
                                        contentDescription = if (keepScreenAwake) "Screen awake ON" else "Screen awake OFF",
                                        tint = if (keepScreenAwake) FrostColors.HearthGold else FrostColors.TextMuted,
                                    )
                                }
                                Text(
                                    text = if (keepScreenAwake) "Awake" else "Sleep",
                                    fontSize = 10.sp,
                                    color = if (keepScreenAwake) FrostColors.HearthGold else FrostColors.TextMuted,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(FrostColors.CardBorder),
                        )
                    }

                    // Provide inner content width (minus NavigationRail) to child screens
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        val contentLayout = remember(maxWidth) {
                            FrostLayoutInfo(
                                widthDp = maxWidth,
                                widthClass = classifyWindowWidth(maxWidth.value.toInt()),
                            )
                        }
                        CompositionLocalProvider(LocalFrostLayoutInfo provides contentLayout) {
                            when (setupStep) {
                                SetupFlowStep.INTRO -> IntroGuideScreen(
                                    isFirstTime = !appState.hasCompletedOnboarding,
                                    onContinueToPartySetup = { setupStepName = SetupFlowStep.PARTY_SETUP.name },
                                    onSkipOrClose = {
                                        if (!appState.hasCompletedOnboarding) {
                                            viewModel.completeOnboarding()
                                        }
                                        setupStepName = SetupFlowStep.NONE.name
                                    },
                                    onOpenQuickRule = { viewModel.openHelp(it) },
                                )
                                SetupFlowStep.PARTY_SETUP -> PartySetupScreen(
                                    catalog = viewModel.catalog,
                                    initialCampaignName = appState.campaign.campaignName,
                                    initialHeroes = appState.campaign.characters,
                                    initialScenarioIndex = appState.tracker.scenarioIndex,
                                    showSpoilersInitially = appState.campaign.showSpoilers,
                                    isFirstTime = !appState.hasCompletedOnboarding,
                                    onBack = {
                                        setupStepName = if (!appState.hasCompletedOnboarding) {
                                            SetupFlowStep.INTRO.name
                                        } else {
                                            SetupFlowStep.NONE.name
                                        }
                                    },
                                    onCompleteSetup = { name, heroes, scenarioIdx ->
                                        viewModel.applyPartySetup(name, heroes, scenarioIdx)
                                        currentDestName = AppDestination.TRACKER.name
                                        setupStepName = SetupFlowStep.NONE.name
                                    },
                                )
                                SetupFlowStep.NONE -> when (currentDest) {
                                    AppDestination.TRACKER -> TrackerScreen(
                                        viewModel = viewModel,
                                        keepScreenAwake = keepScreenAwake,
                                        onToggleKeepScreenAwake = { keepScreenAwake = !keepScreenAwake },
                                        onJumpToDecks = { currentDestName = AppDestination.DECKS.name },
                                    )
                                    AppDestination.DECKS -> DecksScreen(viewModel = viewModel)
                                    AppDestination.RULES -> RulesScreen(viewModel = viewModel)
                                    AppDestination.CAMPAIGN -> CampaignScreen(
                                        viewModel = viewModel,
                                        onPlayScenarioInTracker = { currentDestName = AppDestination.TRACKER.name },
                                        onOpenIntro = { setupStepName = SetupFlowStep.INTRO.name },
                                        onOpenPartySetup = { setupStepName = SetupFlowStep.PARTY_SETUP.name },
                                    )
                                }
                            }
                        }
                    }
                }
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
