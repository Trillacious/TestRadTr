package com.trillai.trillestradio

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.trillai.trillestradio.alerts.TriggerAlertEngine
import com.trillai.trillestradio.audio.SplashSoundEffects
import com.trillai.trillestradio.data.model.AlertPresentation
import com.trillai.trillestradio.data.model.CloudUserProfile
import com.trillai.trillestradio.data.network.ForumRepository
import com.trillai.trillestradio.data.network.SafetyCloudRepository
import com.trillai.trillestradio.permissions.AppPermissions
import com.trillai.trillestradio.ui.components.AddCustomFeedDialog
import com.trillai.trillestradio.ui.components.BouncingCuffsBackground
import com.trillai.trillestradio.ui.components.EditAgencyStreamDialog
import com.trillai.trillestradio.ui.components.MiniTunerBar
import com.trillai.trillestradio.ui.components.TriggerAlertBanner
import com.trillai.trillestradio.ui.components.TrillSettingsSheet
import com.trillai.trillestradio.ui.components.signOutGoogle
import com.trillai.trillestradio.ui.motion.BouncingCuffsPhysics
import com.trillai.trillestradio.ui.screens.BannedLockoutScreen
import com.trillai.trillestradio.ui.screens.ChannelsScreen
import com.trillai.trillestradio.ui.screens.ClipsScreen
import com.trillai.trillestradio.ui.screens.GoogleSignInGateScreen
import com.trillai.trillestradio.ui.screens.IncidentMapScreen
import com.trillai.trillestradio.ui.screens.JailScreen
import com.trillai.trillestradio.ui.screens.MoreScreen
import com.trillai.trillestradio.ui.screens.ReceiverDeckOverlay
import com.trillai.trillestradio.ui.screens.SpeedometerScreen
import com.trillai.trillestradio.ui.screens.TrillWorkspaceScreen
import com.trillai.trillestradio.ui.screens.TrillestRadioSplashScreen
import com.trillai.trillestradio.ui.state.ScannerTab
import com.trillai.trillestradio.ui.state.ScannerViewModel
import com.trillai.trillestradio.ui.theme.AppThemeId
import com.trillai.trillestradio.ui.theme.LocalTrillPalette
import com.trillai.trillestradio.ui.theme.TrillestRadioTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: ScannerViewModel by viewModels {
        val container = (application as TrillestRadioApp).container
        ScannerViewModel.Factory(
            repository = container.repository,
            preferences = container.preferences,
            audioController = container.audioController,
            sttClient = container.sttClient,
            onnxModelManager = container.onnxModelManager,
            parakeetOnnxModelManager = container.parakeetOnnxModelManager,
            localWhisperEngine = container.localWhisperEngine,
            localParakeetEngine = container.localParakeetEngine,
            audioRecorder = container.audioRecorder,
            recordingPlayer = container.recordingPlayer,
            triggerAlertEngine = container.triggerAlertEngine,
            transcriptCastServer = container.transcriptCastServer,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF050505.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF0A0A0A.toInt()),
        )

        val container = (application as TrillestRadioApp).container
        handleAlertIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(state.settings.appTheme) {
                if (state.settings.appTheme.isLight) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(0xFFF4F6F0.toInt(), 0xFFF4F6F0.toInt()),
                        navigationBarStyle = SystemBarStyle.light(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt()),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(0xFF050505.toInt()),
                        navigationBarStyle = SystemBarStyle.dark(0xFF0A0A0A.toInt()),
                    )
                }
            }
            TrillestRadioTheme(themeId = state.settings.appTheme) {
                TrillestRadioRoot(
                    viewModel = viewModel,
                    forumRepository = container.forumRepository,
                    safetyCloudRepository = container.safetyCloudRepository,
                    soundEffects = container.splashSoundEffects,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAlertIntent(intent)
    }

    private fun handleAlertIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(TriggerAlertEngine.EXTRA_LISTEN_ACTION, false) == true) {
            val feedName = intent.getStringExtra(TriggerAlertEngine.EXTRA_ALERT_FEED_NAME).orEmpty()
            viewModel.handleListenAlert(feedName)
        }
    }
}

@Composable
private fun TrillestRadioRoot(
    viewModel: ScannerViewModel,
    forumRepository: ForumRepository,
    safetyCloudRepository: SafetyCloudRepository,
    soundEffects: SplashSoundEffects,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalTrillPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Single root-level physics instance so cuffs NEVER reset across splash, lockout, or tabs.
    val cuffsPhysics = remember { BouncingCuffsPhysics() }

    var firebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var currentProfile by remember { mutableStateOf<CloudUserProfile?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
            if (auth.currentUser == null) currentProfile = null
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val activeUid = firebaseUser?.uid
    LaunchedEffect(activeUid) {
        if (!activeUid.isNullOrBlank()) {
            safetyCloudRepository.ensureProfileAndBootstrapAdmin()
            launch {
                safetyCloudRepository.observeCurrentUserProfile(activeUid).collect { profile ->
                    currentProfile = profile
                }
            }
            launch {
                safetyCloudRepository.observeRadioSources().collect { sources ->
                    viewModel.syncCloudRadioSources(sources)
                }
            }
        }
    }

    // Automatically refresh the 12-month Just Busted archive once signed in and onboarding completes
    val isLoading = !state.settingsLoaded
    val isSplash = state.settingsLoaded && !state.settings.termsAccepted
    val needsSignIn = state.settingsLoaded && state.settings.termsAccepted && firebaseUser == null
    val isBanned = firebaseUser != null && currentProfile?.isBanned == true
    val cuffsAlpha = if (isLoading || isSplash || needsSignIn || isBanned) 1f else 0.14f
    val playBounceSound = isSplash || needsSignIn || isBanned

    LaunchedEffect(state.settingsLoaded, state.settings.termsAccepted, activeUid, isBanned) {
        if (state.settingsLoaded && state.settings.termsAccepted && !activeUid.isNullOrBlank() && !isBanned) {
            viewModel.syncJailArchive12Months { dk, url, recs ->
                if (Firebase.auth.currentUser != null) {
                    safetyCloudRepository.syncJailRecordsToCloud(dk, url, recs)
                }
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var moreInitialSection by remember { mutableIntStateOf(0) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val screenBackground = state.activeAlertBanner?.let { banner ->
        val visual = AlertPresentation.styleFor(banner.division)
        Color(android.graphics.Color.parseColor(visual.screenTintHex))
    } ?: palette.bg

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Audio playback & in-app alerts run regardless */ }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    fun requestNotifAndTune(feed: com.trillai.trillestradio.data.model.ScannerFeed) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !AppPermissions.hasPostNotifications(context)) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.tuneFeed(feed)
    }

    if (state.currentTab != ScannerTab.CONSOLE && !state.isPlayerExpanded) {
        BackHandler {
            viewModel.selectTab(ScannerTab.CONSOLE)
        }
    }

    val navItems = listOf(
        NavEntry(ScannerTab.CONSOLE, stringResource(R.string.nav_console), Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
        NavEntry(ScannerTab.CHANNELS, stringResource(R.string.nav_channels), Icons.Filled.Radio, Icons.Outlined.Radio),
        NavEntry(ScannerTab.MAP, stringResource(R.string.nav_map), Icons.Filled.Map, Icons.Outlined.Map),
        NavEntry(ScannerTab.SPEED, stringResource(R.string.nav_speed), Icons.Filled.Speed, Icons.Outlined.Speed),
        NavEntry(ScannerTab.CLIPS, stringResource(R.string.nav_clips), Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
        NavEntry(ScannerTab.JAIL, stringResource(R.string.nav_jail), Icons.Filled.List, Icons.Filled.List),
        NavEntry(ScannerTab.MORE, stringResource(R.string.nav_more), Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz),
    )

    val rootBaseBg = if (isLoading || isSplash || needsSignIn || isBanned) palette.bg else screenBackground

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBaseBg),
    ) {
        // Mounted once at the root so bouncing cuffs keep moving & changing color seamlessly across ALL screens.
        BouncingCuffsBackground(
            physics = cuffsPhysics,
            alpha = cuffsAlpha,
            playBounceSound = playBounceSound,
            onBounce = { soundEffects.playCuffBounce() },
            modifier = Modifier.fillMaxSize(),
        )

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize())
        } else if (isSplash) {
            TrillestRadioSplashScreen(
                onAcceptTerms = viewModel::acceptTerms,
                soundEffects = soundEffects,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (needsSignIn) {
            GoogleSignInGateScreen(
                onSignedIn = { firebaseUser = Firebase.auth.currentUser },
                soundEffects = soundEffects,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (isBanned) {
            BannedLockoutScreen(
                banReason = currentProfile?.banReason.orEmpty(),
                userEmail = firebaseUser?.email,
                soundEffects = soundEffects,
                onSignOut = {
                    signOutGoogle(credentialManager, scope) {
                        firebaseUser = null
                        currentProfile = null
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent),
            ) {
                val useRail = maxWidth >= 840.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = palette.bg2.copy(alpha = 0.90f),
                            contentColor = palette.txt,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            navItems.forEach { entry ->
                                val selected = state.currentTab == entry.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(entry.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                            contentDescription = entry.label,
                                        )
                                    },
                                    label = { Text(entry.label, maxLines = 1, fontSize = 10.sp) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = palette.accent,
                                        selectedTextColor = palette.accent,
                                        indicatorColor = palette.accent.copy(alpha = 0.16f),
                                        unselectedIconColor = palette.dim2,
                                        unselectedTextColor = palette.dim2,
                                    ),
                                    modifier = Modifier.testTag("nav_rail_${entry.tab.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        containerColor = screenBackground.copy(alpha = 0.85f),
                        contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = palette.card,
                            contentColor = palette.txt,
                        )
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(
                            visible = state.currentTab != ScannerTab.CONSOLE &&
                                state.playerState.activeFeed != null &&
                                !state.isPlayerExpanded,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                        ) {
                            MiniTunerBar(
                                playerState = state.playerState,
                                onExpand = { viewModel.setPlayerExpanded(true) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onRetry = viewModel::retryStream,
                                onNext = viewModel::tuneNext,
                            )
                        }

                        if (!useRail) {
                            NavigationBar(
                                containerColor = palette.bg2.copy(alpha = 0.90f),
                                contentColor = palette.txt,
                            ) {
                                navItems.forEach { entry ->
                                    val selected = state.currentTab == entry.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(entry.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                                contentDescription = entry.label,
                                            )
                                        },
                                        label = { Text(entry.label, maxLines = 1, fontSize = 10.sp) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = palette.accent,
                                            selectedTextColor = palette.accent,
                                            indicatorColor = palette.accent.copy(alpha = 0.16f),
                                            unselectedIconColor = palette.dim2,
                                            unselectedTextColor = palette.dim2,
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${entry.tab.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(Color.Transparent),
                ) {
                    when (state.currentTab) {
                        ScannerTab.CONSOLE -> TrillWorkspaceScreen(
                            state = state,
                            forumRepository = forumRepository,
                            safetyCloudRepository = safetyCloudRepository,
                            onStatusMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            onOpenSettings = { showSettingsSheet = true },
                            onOpenAddStream = { viewModel.setShowAddCustomDialog(true) },
                            onOpenChannels = { viewModel.selectTab(ScannerTab.CHANNELS) },
                            onOpenFullMap = { viewModel.selectTab(ScannerTab.MAP) },
                            onToggleThemeQuick = {
                                val next = if (state.settings.appTheme == AppThemeId.DAYLIGHT) {
                                    AppThemeId.TRILL_DARK
                                } else {
                                    AppThemeId.DAYLIGHT
                                }
                                viewModel.setAppTheme(next)
                            },
                            onToggleCast = viewModel::toggleTranscriptCast,
                            onTuneFeed = ::requestNotifAndTune,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onStopStream = viewModel::stopStream,
                            onChangeGain = viewModel::setGain,
                            onToggleListenOnly = viewModel::setListenOnly,
                            onToggleRecording = viewModel::toggleRecording,
                            onSaveLastClip = viewModel::saveLastClip,
                            onSetRecordFormat = viewModel::setRecordFormat,
                            onCaptureTranscribe = viewModel::triggerBurstCapture,
                            onImportAudioFile = { uri -> viewModel.transcribeAudioFile(uri, context.contentResolver) },
                            onRetryModelDownload = { viewModel.ensureLocalOnnxModel(false) },
                            onClearTranscripts = viewModel::clearTranscripts,
                            onCorrectTranscript = viewModel::correctTranscriptText,
                            onJumpToMarker = viewModel::focusMarkerOnMap,
                            onPlayTranscriptAudio = viewModel::playTranscriptAudio,
                            onShareTranscriptAudio = viewModel::shareTranscriptAudio,
                            onRemoveCorrection = viewModel::removeCorrectionRule,
                            onClearCorrections = viewModel::clearCorrectionRules,
                            onBulkAddTriggers = viewModel::bulkAddTriggerRules,
                            onAddAll10Codes = viewModel::addAll10CodesAsTriggers,
                            onRemoveAll10Codes = viewModel::removeAll10CodesTriggers,
                            onToggleTriggerRule = viewModel::toggleTriggerRule,
                            onDeleteTriggerRule = viewModel::deleteTriggerRule,
                            onToggleKeywordCase = viewModel::setKeywordCaseSensitive,
                            onToggleKeywordWord = viewModel::setKeywordWholeWord,
                            onTestAlert = viewModel::testTriggerAlert,
                            onManualAddMapPlace = { query -> viewModel.manualAddMapPlace(query) },
                            onTogglePublicPlaces = viewModel::setShowPublicPlaces,
                            onToggleTranscriptMarkers = viewModel::setShowTranscriptMarkers,
                            onToggleGpsMarker = viewModel::setShowGpsMarker,
                            onClearAutoPins = viewModel::clearAutoPinnedMarkers,
                            onFocusPublicPlace = viewModel::focusPublicPlaceOnMap,
                            onFocusBradleyCounty = {
                                viewModel.selectTab(ScannerTab.MAP)
                                viewModel.focusBradleyCounty()
                            },
                        )

                        ScannerTab.CHANNELS -> ChannelsScreen(
                            state = state,
                            onSelectCategory = viewModel::selectCategory,
                            onSearchChange = viewModel::updateSearchQuery,
                            onRefresh = { viewModel.refreshFeeds() },
                            onTuneFeed = ::requestNotifAndTune,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onEditAgencyUrl = viewModel::openEditAgencyUrl,
                            onDeleteCustom = viewModel::deleteCustomFeed,
                            onOpenAddCustom = { viewModel.setShowAddCustomDialog(true) },
                            onOpenPlayer = { viewModel.setPlayerExpanded(true) },
                            onToggleScan = viewModel::toggleScanMode,
                            onOpenMap = { viewModel.selectTab(ScannerTab.MAP) },
                        )

                        ScannerTab.MAP -> IncidentMapScreen(
                            state = state,
                            onRefreshIncidents = viewModel::refreshMapIncidents,
                            onToggleFeedsLayer = viewModel::toggleFeedsLayer,
                            onToggleNwsLayer = viewModel::toggleNwsLayer,
                            onToggleCustomLayer = viewModel::toggleCustomLayer,
                            onToggleUserMarkersLayer = viewModel::toggleUserMarkersLayer,
                            onToggleDropMarkerMode = viewModel::toggleDropMarkerMode,
                            onStartAddMarkerAt = viewModel::startAddMarkerAt,
                            onStartEditMarker = viewModel::startEditMarker,
                            onDismissMarkerComposer = viewModel::dismissMarkerComposer,
                            onSaveCustomMarker = viewModel::saveCustomMarker,
                            onDeleteCustomMarker = viewModel::deleteCustomMarker,
                            onSelectMarker = viewModel::selectMarker,
                            onSelectIncident = viewModel::selectIncident,
                            onSelectFeed = viewModel::selectMapFeed,
                            onTuneFeed = ::requestNotifAndTune,
                            onEditAgencyUrl = viewModel::openEditAgencyUrl,
                            onFocusBradleyCounty = viewModel::focusBradleyCounty,
                            onClearCameraFocus = viewModel::clearCameraFocus,
                            onToggleAutoPin = viewModel::toggleAutoPinLocations,
                            onTogglePublicPlaces = viewModel::setShowPublicPlaces,
                            onToggleRadarLayer = viewModel::toggleRadarLayer,
                            onToggleRadarPlay = viewModel::toggleRadarPlay,
                            onScrubRadarFrame = viewModel::scrubRadarFrame,
                            onCycleRadarOpacity = viewModel::cycleRadarOpacity,
                            onRefreshRadar = viewModel::refreshRadar,
                            safetyCloudRepository = safetyCloudRepository,
                            onStatusMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                        )

                        ScannerTab.SPEED -> SpeedometerScreen()

                        ScannerTab.CLIPS -> ClipsScreen(
                            state = state,
                            onTogglePlayRecording = viewModel::togglePlayRecording,
                            onSeekRecording = viewModel::seekRecording,
                            onShareRecording = viewModel::shareRecording,
                            onRenameRecording = viewModel::renameRecording,
                            onDeleteRecording = viewModel::deleteRecording,
                            onClearAlerts = viewModel::clearTriggerAlerts,
                        )

                        ScannerTab.JAIL -> JailScreen(
                            state = state.jailReport,
                            onRefresh = {
                                val jr = state.jailReport
                                if (!jr.isToday && jr.selectedYear != null && jr.selectedMonth != null && jr.selectedDay != null) {
                                    viewModel.refreshJailReport(jr.selectedYear, jr.selectedMonth, jr.selectedDay)
                                } else {
                                    viewModel.refreshJailReport()
                                }
                            },
                            onPreviousDay = { viewModel.stepJailReportDate(-1) },
                            onNextDay = { viewModel.stepJailReportDate(1) },
                            onToday = viewModel::resetJailReportToToday,
                            onSyncArchive = {
                                viewModel.syncJailArchive12Months { dk, url, recs ->
                                    if (Firebase.auth.currentUser != null) {
                                        safetyCloudRepository.syncJailRecordsToCloud(dk, url, recs)
                                    }
                                }
                            },
                        )

                        ScannerTab.MORE -> MoreScreen(
                            state = state,
                            initialSection = moreInitialSection,
                            onAddTriggerRule = viewModel::addTriggerRule,
                            onToggleTriggerRule = viewModel::toggleTriggerRule,
                            onDeleteTriggerRule = viewModel::deleteTriggerRule,
                            onSetAlertIntensity = viewModel::setAlertIntensity,
                            onSetAlertTone = viewModel::setAlertTone,
                            onToggleAutoClip = viewModel::setAutoClipOnTrigger,
                            onToggleAutoPin = viewModel::toggleAutoPinLocations,
                            onClearAutoPins = viewModel::clearAutoPinnedMarkers,
                            onTestAlert = viewModel::testTriggerAlert,
                            onDownloadOrRetryModel = { provider -> viewModel.ensureLocalOnnxModel(provider, false) },
                            onDeleteModel = { provider -> viewModel.deleteLocalModel(provider) },
                            onCodeSearchChange = viewModel::updateCodeSearchQuery,
                            onSelectCodeGroup = viewModel::selectCodeGroup,
                            onSaveCustomGeoJsonUrl = viewModel::saveCustomGeoJsonUrl,
                            onSelectSttProvider = viewModel::setSttProvider,
                            onSaveCustomWhisperUrl = viewModel::saveCustomWhisperUrl,
                            onToggleAutoReconnect = viewModel::setAutoReconnect,
                            onToggleShowOnlineOnly = viewModel::setShowOnlineOnly,
                            onSetScanInterval = viewModel::setScanIntervalSeconds,
                            onClearCache = viewModel::clearCache,
                            onClearTranscripts = viewModel::clearTranscripts,
                            onToggleTranscriptCast = viewModel::toggleTranscriptCast,
                            onOpenSpeed = { viewModel.selectTab(ScannerTab.SPEED) },
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.activeAlertBanner != null,
                        enter = slideInVertically { -it } + fadeIn(),
                        exit = slideOutVertically { -it } + fadeOut(),
                        modifier = Modifier.align(Alignment.TopCenter),
                    ) {
                        state.activeAlertBanner?.let { banner ->
                            TriggerAlertBanner(
                                banner = banner,
                                onJumpToConsole = {
                                    viewModel.selectTab(ScannerTab.CONSOLE)
                                    viewModel.dismissAlertBanner()
                                },
                                onDismiss = viewModel::dismissAlertBanner,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.isPlayerExpanded && state.playerState.activeFeed != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            ReceiverDeckOverlay(
                state = state,
                onCollapse = { viewModel.setPlayerExpanded(false) },
                onTogglePlayPause = viewModel::togglePlayPause,
                onRetry = viewModel::retryStream,
                onPrevious = viewModel::tunePrevious,
                onNext = viewModel::tuneNext,
                onStop = viewModel::stopStream,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleScan = viewModel::toggleScanMode,
                onSetSleepTimer = viewModel::setSleepTimer,
                onToggleBandpass = viewModel::setBandpassEnabled,
                onToggleCompressor = viewModel::setCompressorEnabled,
                onChangeGain = viewModel::setGain,
                onChangeSquelch = viewModel::setSquelchThreshold,
                onToggleAutoSquelch = viewModel::setAutoSquelchTranscribe,
                onSelectSttProvider = viewModel::setSttProvider,
                onTriggerBurstCapture = viewModel::triggerBurstCapture,
                onDismissSttNotice = viewModel::dismissSttNotice,
            )
        }

        if (showSettingsSheet) {
            TrillSettingsSheet(
                state = state,
                onDismiss = { showSettingsSheet = false },
                onSelectTheme = viewModel::setAppTheme,
                onSelectTextSize = viewModel::setTextSize,
                onSelectDensity = viewModel::setDensity,
                onToggleDistanceMode = viewModel::setDistanceMode,
                onToggleAutoPin = viewModel::toggleAutoPinLocations,
                onTogglePublicPlaces = viewModel::setShowPublicPlaces,
                onToggleTranscriptMarkers = viewModel::setShowTranscriptMarkers,
                onToggleGpsMarker = viewModel::setShowGpsMarker,
                onOpenAddStream = { viewModel.setShowAddCustomDialog(true) },
                onTuneFeed = ::requestNotifAndTune,
                onSelectSttProvider = viewModel::setSttProvider,
                onSaveCustomWhisperUrl = viewModel::saveCustomWhisperUrl,
                onToggleAutoScroll = viewModel::setAutoScroll,
                onToggleAutoScrollAlways = viewModel::setAutoScrollAlways,
                onToggleAudioCleanup = viewModel::setAudioCleanup,
                onToggleRetryUncertain = viewModel::setRetryUncertain,
                onToggleKeywordCaseSensitive = viewModel::setKeywordCaseSensitive,
                onToggleKeywordWholeWord = viewModel::setKeywordWholeWord,
                onSetHistoryLimit = viewModel::setHistoryLimit,
                onSetMaxChunkSeconds = viewModel::setMaxChunkSeconds,
                onSetHangoverMs = viewModel::setHangoverMs,
                onSetPreRollMs = viewModel::setPreRollMs,
                onSetMicSensitivity = viewModel::setMicSensitivity,
                onExportCorrections = viewModel::exportCorrectionsJson,
                onClearCorrections = viewModel::clearCorrectionRules,
            )
        }

        if (state.showAddCustomDialog) {
            AddCustomFeedDialog(
                onDismiss = { viewModel.setShowAddCustomDialog(false) },
                onAdd = { name, url, category, location ->
                    viewModel.addCustomFeed(name, url, category, location, playImmediately = true)
                },
            )
        }

        state.editingAgencyFeed?.let { agency ->
            EditAgencyStreamDialog(
                feed = agency,
                onDismiss = viewModel::dismissEditAgencyUrl,
                onSave = { name, streamUrl, playImmediately ->
                    viewModel.saveAgencyStreamUrl(agency.id, name, streamUrl, playImmediately)
                },
            )
        }
            }
        }
    }
}

private data class NavEntry(
    val tab: ScannerTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)
