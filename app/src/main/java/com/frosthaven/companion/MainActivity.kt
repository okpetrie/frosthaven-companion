package com.frosthaven.companion

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.frosthaven.companion.ui.components.DockedReferencePanel
import com.frosthaven.companion.ui.components.FloatingReferencePopover
import com.frosthaven.companion.ui.components.FoldableCreaseDivider
import com.frosthaven.companion.ui.components.FrostAmbientBackdrop
import com.frosthaven.companion.ui.components.FrostIcicleRuneTopBar
import com.frosthaven.companion.ui.components.FrostLayoutInfo
import com.frosthaven.companion.ui.components.LocalFrostLayoutInfo
import com.frosthaven.companion.ui.components.classifyWindowWidth
import com.frosthaven.companion.ui.screens.CampaignScreen
import com.frosthaven.companion.ui.screens.DecksScreen
import com.frosthaven.companion.ui.screens.IntroGuideScreen
import com.frosthaven.companion.ui.screens.PartySetupScreen
import com.frosthaven.companion.ui.screens.RulesScreen
import com.frosthaven.companion.ui.screens.SettingsScreen
import com.frosthaven.companion.ui.screens.TrackerScreen
import com.frosthaven.companion.ui.theme.FrostColors
import com.frosthaven.companion.ui.theme.FrostOrnamentLevel
import com.frosthaven.companion.ui.theme.FrostThemeMode
import com.frosthaven.companion.ui.theme.FrosthavenCompanionTheme
import com.frosthaven.companion.viewmodel.FrosthavenViewModel

private enum class AppDestination(val label: String, val icon: ImageVector) {
    TRACKER("Tracker", Icons.Default.Shield),
    DECKS("Decks", Icons.Default.Style),
    RULES("Rules", Icons.AutoMirrored.Filled.MenuBook),
    CAMPAIGN("Outpost", Icons.Default.Castle),
    SETTINGS("Settings", Icons.Default.Settings),
}

private enum class SetupFlowStep { NONE, INTRO, PARTY_SETUP }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FrosthavenApp()
        }
    }
}

@Composable
private fun FrosthavenApp(viewModel: FrosthavenViewModel = viewModel()) {
    val appState by viewModel.state.collectAsState()
    val themeMode = remember(appState.themeMode) { FrostThemeMode.fromId(appState.themeMode) }
    val ornamentLevel = remember(appState.frostOrnamentLevel) {
        FrostOrnamentLevel.fromId(appState.frostOrnamentLevel)
    }

    FrosthavenCompanionTheme(
        themeMode = themeMode,
        ornamentLevel = ornamentLevel,
    ) {
        FrosthavenAppShell(
            viewModel = viewModel,
            themeMode = themeMode,
        )
    }
}

@Composable
private fun FrosthavenAppShell(
    viewModel: FrosthavenViewModel,
    themeMode: FrostThemeMode,
) {
    val appState by viewModel.state.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val undoCount by viewModel.undoCount.collectAsState()

    var currentDestName by rememberSaveable { mutableStateOf(AppDestination.TRACKER.name) }
    var setupStepName by rememberSaveable {
        mutableStateOf(
            if (appState.hasCompletedOnboarding) SetupFlowStep.NONE.name else SetupFlowStep.INTRO.name,
        )
    }
    val keepScreenAwake = appState.keepScreenAwake

    val currentDest = remember(currentDestName) {
        runCatching { AppDestination.valueOf(currentDestName) }.getOrDefault(AppDestination.TRACKER)
    }
    val setupStep = remember(setupStepName) {
        runCatching { SetupFlowStep.valueOf(setupStepName) }.getOrDefault(SetupFlowStep.NONE)
    }

    // Apply persisted Keep Screen Awake flag for tabletop play on phones, foldables & tablets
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
        val showDockedHelp = when (appState.referenceHelpStyle.uppercase()) {
            "POPOVER" -> false
            "DOCKED" -> layoutInfo.isMediumOrWider && helpTopicId != null && setupStep == SetupFlowStep.NONE
            else -> layoutInfo.isMasterDetail && helpTopicId != null && setupStep == SetupFlowStep.NONE
        }

        CompositionLocalProvider(LocalFrostLayoutInfo provides layoutInfo) {
            Scaffold(
                containerColor = FrostColors.DeepNight,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    // Global Material 3 Floating Undo Button accessible on EVERY page
                    AnimatedVisibility(
                        visible = setupStep == SetupFlowStep.NONE && canUndo && appState.showFloatingUndoButton,
                        enter = scaleIn() + fadeIn(),
                        exit = scaleOut() + fadeOut(),
                    ) {
                        if (layoutInfo.isMediumOrWider) {
                            ExtendedFloatingActionButton(
                                onClick = { viewModel.undo() },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = CircleShape,
                                icon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = "Undo last action",
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (undoCount > 1) "Undo ($undoCount)" else "Undo",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    )
                                },
                            )
                        } else {
                            BadgedBox(
                                badge = {
                                    if (undoCount > 1) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ) {
                                            Text("$undoCount", fontSize = 10.sp)
                                        }
                                    }
                                },
                            ) {
                                FloatingActionButton(
                                    onClick = { viewModel.undo() },
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = "Undo last action",
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (setupStep == SetupFlowStep.NONE && !useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = FrostColors.TextPrimary,
                            tonalElevation = 3.dp,
                        ) {
                            AppDestination.entries.forEach { dest ->
                                NavigationBarItem(
                                    selected = currentDest == dest,
                                    onClick = { currentDestName = dest.name },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = {
                                        Text(
                                            dest.label,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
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
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = FrostColors.TextPrimary,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(Modifier.height(10.dp))
                            AppDestination.entries.forEach { dest ->
                                NavigationRailItem(
                                    selected = currentDest == dest,
                                    onClick = { currentDestName = dest.name },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label, fontSize = 11.sp, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = FrostColors.TextMuted,
                                        unselectedTextColor = FrostColors.TextMuted,
                                    ),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            // Quick Theme Cycle button on NavigationRail
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(bottom = 8.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        val all = FrostThemeMode.entries
                                        val next = all[(all.indexOf(themeMode) + 1) % all.size]
                                        viewModel.setThemeMode(next.id)
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.Palette,
                                        contentDescription = "Cycle theme",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = if (themeMode.isLight) "Light" else "Dark",
                                    fontSize = 10.sp,
                                    color = FrostColors.TextMuted,
                                )
                            }
                            // Tabletop Keep-Screen-Awake toggle at bottom of rail
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(bottom = 12.dp),
                            ) {
                                IconButton(onClick = { viewModel.setKeepScreenAwake(!keepScreenAwake) }) {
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

                    // Provide inner content width (minus NavigationRail and docked reference panel) to child screens
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(if (showDockedHelp) 0.68f else 1f)
                            .fillMaxHeight(),
                    ) {
                        val contentLayout = remember(maxWidth) {
                            FrostLayoutInfo(
                                widthDp = maxWidth,
                                widthClass = classifyWindowWidth(maxWidth.value.toInt()),
                            )
                        }
                        CompositionLocalProvider(LocalFrostLayoutInfo provides contentLayout) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                FrostIcicleRuneTopBar()
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                                                onToggleKeepScreenAwake = { viewModel.setKeepScreenAwake(!keepScreenAwake) },
                                                onJumpToDecks = { currentDestName = AppDestination.DECKS.name },
                                            )
                                            AppDestination.DECKS -> DecksScreen(viewModel = viewModel)
                                            AppDestination.RULES -> RulesScreen(viewModel = viewModel)
                                            AppDestination.CAMPAIGN -> CampaignScreen(
                                                viewModel = viewModel,
                                                onPlayScenarioInTracker = { currentDestName = AppDestination.TRACKER.name },
                                                onOpenIntro = { setupStepName = SetupFlowStep.INTRO.name },
                                                onOpenPartySetup = { setupStepName = SetupFlowStep.PARTY_SETUP.name },
                                                onOpenSettings = { currentDestName = AppDestination.SETTINGS.name },
                                            )
                                            AppDestination.SETTINGS -> SettingsScreen(
                                                viewModel = viewModel,
                                                onOpenIntro = { setupStepName = SetupFlowStep.INTRO.name },
                                                onOpenPartySetup = { setupStepName = SetupFlowStep.PARTY_SETUP.name },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Non-blocking Docked Right-Hand Reference Panel on Tablets & Foldables
                    if (showDockedHelp && helpTopicId != null) {
                        FoldableCreaseDivider(gap = 12.dp)
                        DockedReferencePanel(
                            topicId = helpTopicId!!,
                            catalog = viewModel.catalog,
                            onDismiss = { viewModel.closeHelp() },
                            onSelectRelated = { rel -> viewModel.openHelp(rel) },
                            modifier = Modifier.weight(0.32f),
                        )
                    }
                }
            }
        }

        // Non-interactive ambient frost corner mist & gentle drifting snowfall (in Full Fantasy mode)
        FrostAmbientBackdrop(modifier = Modifier.fillMaxSize())

        // Compact Floating Popover Card on Phones (replaces pull-up bottom sheet!)
        if (!showDockedHelp && helpTopicId != null) {
            FloatingReferencePopover(
                topicId = helpTopicId!!,
                catalog = viewModel.catalog,
                onDismiss = { viewModel.closeHelp() },
                onSelectRelated = { rel -> viewModel.openHelp(rel) },
            )
        }
    }
}
