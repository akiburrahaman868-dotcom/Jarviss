package com.example

import android.Manifest
import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.AssistantStatus
import com.example.data.NavTab
import com.example.data.PhoneSubTab
import com.example.ui.components.FloatingDashboardOverlay
import com.example.ui.components.StatusPill
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PhoneScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HudBorder
import com.example.ui.theme.JarvisTheme
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintOnline
import com.example.ui.theme.ReactorCyan
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.JarvisUiState
import com.example.viewmodel.JarvisViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI or ViewModels.
        configureAppCheck(this, intent)

        // STEP 2: Enable dark edge-to-edge system bars matching our cyber-glass HUD.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        setContent {
            JarvisTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DeepSpace
                ) {
                    JarvisApp()
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: NavTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private enum class PendingMicAction {
    NONE,
    SINGLE_SPEAK,
    LIVE_TALK,
    TRANSLATOR
}

@Composable
private fun JarvisApp(
    viewModel: JarvisViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var pendingMicAction by remember { mutableStateOf(PendingMicAction.NONE) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingMicAction
        pendingMicAction = PendingMicAction.NONE
        viewModel.onMicPermissionResult(
            granted = granted,
            startLiveModeAfter = action == PendingMicAction.LIVE_TALK,
            forTranslator = action == PendingMicAction.TRANSLATOR
        )
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onContactsPermissionResult(granted)
    }

    // Apply in-app window brightness adjustments cleanly
    LaunchedEffect(state.windowBrightness) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val params = activity.window.attributes
        params.screenBrightness = state.windowBrightness
        activity.window.attributes = params
    }

    // Show transient toast messages in Snackbar
    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    // Back button behavior for custom state navigation & expanded floating HUD
    BackHandler(enabled = state.isFloatingHudExpanded || state.currentTab != NavTab.HOME) {
        if (state.isFloatingHudExpanded) {
            viewModel.toggleFloatingHudExpanded(false)
        } else {
            viewModel.selectTab(NavTab.HOME)
        }
    }

    val triggerSpeak: () -> Unit = {
        if (state.hasMicPermission) {
            viewModel.startSingleVoiceCapture()
        } else {
            pendingMicAction = PendingMicAction.SINGLE_SPEAK
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val triggerLiveTalkToggle: () -> Unit = {
        if (state.isLiveConversationActive) {
            viewModel.stopAllVoice()
        } else if (state.hasMicPermission) {
            viewModel.startLiveConversation()
        } else {
            pendingMicAction = PendingMicAction.LIVE_TALK
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val triggerTranslatorVoice: () -> Unit = {
        if (state.hasMicPermission) {
            viewModel.startTranslatorVoiceCapture()
        } else {
            pendingMicAction = PendingMicAction.TRANSLATOR
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val requestContacts: () -> Unit = {
        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
    }

    val destinations = remember {
        listOf(
            NavDestination(NavTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
            NavDestination(NavTab.CHAT, R.string.nav_chat, Icons.Filled.SmartToy, Icons.Outlined.SmartToy),
            NavDestination(NavTab.PHONE, R.string.nav_phone, Icons.Filled.PhoneAndroid, Icons.Outlined.PhoneAndroid),
            NavDestination(NavTab.TOOLS, R.string.nav_tools, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
            NavDestination(NavTab.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
        )
    }

    val backgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0E2C4A),
                MidnightNavy,
                DeepSpace,
                VoidBlack
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        val useNavRail = maxWidth >= 680.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    JarvisTopHeader(
                        state = state,
                        onToggleHud = {
                            if (!state.settings.showFloatingHud) {
                                viewModel.setShowFloatingHud(true)
                            }
                            viewModel.toggleFloatingHudExpanded()
                        }
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = VoidBlack.copy(alpha = 0.94f),
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            destinations.forEach { dest ->
                                val selected = state.currentTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ReactorCyan,
                                        selectedTextColor = ReactorCyan,
                                        indicatorColor = ReactorCyan.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = VoidBlack.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            destinations.forEach { dest ->
                                val selected = state.currentTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ReactorCyan,
                                        selectedTextColor = ReactorCyan,
                                        indicatorColor = ReactorCyan.copy(alpha = 0.18f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("rail_${dest.tab.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (state.currentTab) {
                            NavTab.HOME -> HomeScreen(
                                state = state,
                                onLiveTalkToggle = triggerLiveTalkToggle,
                                onSpeakClick = triggerSpeak,
                                onStopClick = viewModel::stopAllVoice,
                                onLanguageSelected = viewModel::setVoiceLanguage,
                                onNavigateTab = viewModel::selectTab,
                                onOpenTool = viewModel::selectToolsSubTab,
                                onOpenFloatingHud = {
                                    if (!state.settings.showFloatingHud) {
                                        viewModel.setShowFloatingHud(true)
                                    }
                                    viewModel.toggleFloatingHudExpanded(true)
                                },
                                onRefreshStatus = viewModel::refreshPermissionsAndTelemetry
                            )
                            NavTab.CHAT -> ChatScreen(
                                state = state,
                                onSendMessage = { viewModel.processUserMessage(it, fromVoice = false) },
                                onSpeakClick = triggerSpeak,
                                onLiveTalkToggle = triggerLiveTalkToggle,
                                onClearChat = viewModel::clearChat,
                                onSpeakMessageAloud = { viewModel.speakOut(it) }
                            )
                            NavTab.PHONE -> PhoneScreen(
                                state = state,
                                onSelectSubTab = viewModel::selectPhoneSubTab,
                                onToggleTorch = viewModel::toggleTorchDirect,
                                onSetVolume = viewModel::setVolumeDirect,
                                onSetBrightness = viewModel::setWindowBrightness,
                                onResetBrightness = viewModel::resetWindowBrightness,
                                onLaunchApp = viewModel::launchAppDirect,
                                onRefreshTelemetry = viewModel::refreshTelemetry,
                                onRequestContactsPermission = requestContacts,
                                onSearchContacts = viewModel::updateContactSearch,
                                onQuickDialChange = viewModel::updateQuickDialNumber,
                                onDial = viewModel::dialDirect,
                                onSms = viewModel::smsDirect,
                                onWhatsApp = viewModel::whatsappDirect
                            )
                            NavTab.TOOLS -> ToolsScreen(
                                state = state,
                                onSelectSubTab = viewModel::selectToolsSubTab,
                                onTranslatorInputChange = viewModel::updateTranslatorInput,
                                onSetTranslatorLangs = viewModel::setTranslatorLanguages,
                                onSwapTranslatorLangs = viewModel::swapTranslatorLanguages,
                                onSpeakToTranslate = triggerTranslatorVoice,
                                onTranslateNow = viewModel::translateNow,
                                onEmailTopicChange = viewModel::updateEmailTopic,
                                onEmailDetailsChange = viewModel::updateEmailDetails,
                                onEmailToneChange = viewModel::updateEmailTone,
                                onEmailLanguageChange = viewModel::updateEmailLanguage,
                                onGenerateEmail = viewModel::generateEmailNow,
                                onOpenInEmailApp = viewModel::openDraftInEmailApp,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onRunAiSearch = viewModel::runAiSmartSearch,
                                onOpenGoogleSearch = { viewModel.openGoogleSearchDirect() },
                                onCopyText = viewModel::copyText,
                                onSpeakText = viewModel::speakOut
                            )
                            NavTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onVoiceLanguageChange = viewModel::setVoiceLanguage,
                                onReplyLanguageChange = viewModel::setReplyLanguageCode,
                                onSpeechRateChange = viewModel::setSpeechRate,
                                onSpeechPitchChange = viewModel::setSpeechPitch,
                                onAutoSpeakChange = viewModel::setAutoSpeak,
                                onShowFloatingHudChange = viewModel::setShowFloatingHud,
                                onRequestMicPermission = {
                                    pendingMicAction = PendingMicAction.NONE
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onRequestContactsPermission = requestContacts,
                                onStopAllVoice = viewModel::stopAllVoice
                            )
                        }
                    }
                }
            }

            // Draggable Floating Command Dashboard Overlay across all screens
            FloatingDashboardOverlay(
                state = state,
                onToggleExpanded = { viewModel.toggleFloatingHudExpanded(it) },
                onLiveTalkToggle = triggerLiveTalkToggle,
                onSpeakClick = triggerSpeak,
                onStopClick = viewModel::stopAllVoice,
                onToggleTorch = viewModel::toggleTorchDirect,
                onOpenContacts = {
                    viewModel.selectTab(NavTab.PHONE)
                    viewModel.selectPhoneSubTab(PhoneSubTab.CONTACTS)
                },
                onOpenCamera = { viewModel.launchAppDirect("camera") },
                onSendCommand = { viewModel.processUserMessage(it, fromVoice = false) }
            )
        }
    }
}

@Composable
private fun JarvisTopHeader(
    state: JarvisUiState,
    onToggleHud: () -> Unit
) {
    val (statusText, statusColor) = when {
        state.status == AssistantStatus.LISTENING -> stringResource(R.string.status_listening) to MintOnline
        state.status == AssistantStatus.THINKING -> stringResource(R.string.status_thinking) to ElectricBlue
        state.status == AssistantStatus.SPEAKING -> stringResource(R.string.status_speaking) to ReactorCyan
        state.status == AssistantStatus.ERROR -> stringResource(R.string.status_error) to CoralAlert
        state.isLiveConversationActive -> stringResource(R.string.status_live_loop) to MintOnline
        else -> stringResource(R.string.status_ready) to MintOnline
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VoidBlack.copy(alpha = 0.86f))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.brand_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = ReactorCyan
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = statusText, dotColor = statusColor)
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onToggleHud,
                    modifier = Modifier.testTag("topbar_hud_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Dashboard,
                        contentDescription = stringResource(R.string.cd_floating_hud),
                        tint = if (state.isFloatingHudExpanded) MintOnline else ReactorCyan
                    )
                }
            }
        }
        HorizontalDivider(color = HudBorder.copy(alpha = 0.65f))
    }
}
