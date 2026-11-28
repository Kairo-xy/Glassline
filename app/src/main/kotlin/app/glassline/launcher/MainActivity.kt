package app.glassline.launcher

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glassline.core.glass.GlassSprings
import app.glassline.core.glass.GlasslineTheme
import app.glassline.core.model.AppCategory
import app.glassline.core.model.GestureAction
import app.glassline.core.model.GestureBinding
import app.glassline.core.model.GlassWidgetKind
import app.glassline.launcher.system.ParallaxTilt
import kotlinx.coroutines.flow.StateFlow
import app.glassline.launcher.ui.LauncherOverlay
import app.glassline.launcher.ui.LauncherViewModel
import app.glassline.launcher.ui.drawer.AppDrawerSheet
import app.glassline.launcher.ui.games.GlassMarbleGame
import app.glassline.launcher.ui.home.HomeScreen
import app.glassline.launcher.ui.pairing.QrPairingScreen
import app.glassline.launcher.ui.search.UnifiedSearchOverlay
import app.glassline.launcher.ui.settings.SettingsScreen

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private var pendingWidgetId: Int = -1

    private val appWidgetPickLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val widgetHost = (application as GlasslineApplication).container.widgetHostController
        val data = result.data
        val widgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
        if (result.resultCode == RESULT_OK && widgetId != -1) {
            val info = widgetHost.getWidgetInfo(widgetId)
            if (info?.configure != null) {
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                pendingWidgetId = widgetId
                val launched = runCatching { appWidgetConfigureLauncher.launch(cfgIntent) }.isSuccess
                if (!launched) {
                    widgetHost.deleteWidgetId(widgetId)
                    pendingWidgetId = -1
                    viewModel.showStatus("Unable to open widget configuration")
                }
            } else {
                viewModel.addGlassWidget(GlassWidgetKind.ANDROID_APP_WIDGET, androidWidgetId = widgetId)
                pendingWidgetId = -1
            }
        } else {
            if (widgetId != -1) {
                widgetHost.deleteWidgetId(widgetId)
            }
            pendingWidgetId = -1
        }
    }

    private val appWidgetConfigureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val widgetHost = (application as GlasslineApplication).container.widgetHostController
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
        if (result.resultCode == RESULT_OK && widgetId != -1) {
            viewModel.addGlassWidget(GlassWidgetKind.ANDROID_APP_WIDGET, androidWidgetId = widgetId)
        } else if (widgetId != -1) {
            widgetHost.deleteWidgetId(widgetId)
        }
        pendingWidgetId = -1
    }

    private val deviceAdminLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.showStatus("Updated Device Admin lock permission")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as GlasslineApplication).container

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current
            var isForeground by remember {
                mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> isForeground = true
                        Lifecycle.Event.ON_STOP -> isForeground = false
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val needSensors = isForeground &&
                !state.settings.reducedMotion &&
                (state.settings.gyroParallaxEnabled ||
                    state.settings.shakeToShuffleEnabled ||
                    state.activeOverlay == LauncherOverlay.MARBLE_GAME)

            DisposableEffect(needSensors) {
                if (needSensors) {
                    container.motionSensors.start()
                } else {
                    container.motionSensors.stop()
                }
                onDispose { container.motionSensors.stop() }
            }

            LaunchedEffect(isForeground, state.settings.shakeToShuffleEnabled, state.activeOverlay) {
                container.motionSensors.shakeEvents.collect {
                    if (isForeground &&
                        state.settings.shakeToShuffleEnabled &&
                        state.activeOverlay == LauncherOverlay.NONE
                    ) {
                        viewModel.shakeShuffleLayout()
                    }
                }
            }

            LaunchedEffect(state.activeOverlay, state.settings.glassIntensity) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val blurPx = if (state.activeOverlay != LauncherOverlay.NONE) {
                        (28 + state.settings.glassIntensity * 44).toInt()
                    } else {
                        0
                    }
                    runCatching { window.setBackgroundBlurRadius(blurPx) }
                }
            }

            GlasslineTheme(
                settings = state.settings,
                wallpaperPrimaryArgb = state.wallpaperPalette.primaryArgb,
                wallpaperSecondaryArgb = state.wallpaperPalette.secondaryArgb,
                wallpaperTertiaryArgb = state.wallpaperPalette.tertiaryArgb,
                wallpaperSupportsDarkText = state.wallpaperPalette.supportsDarkText,
            ) {
                LauncherRoot(
                    state = state,
                    tiltFlow = container.motionSensors.tilt,
                    viewModel = viewModel,
                    container = container,
                    onPickSystemWidget = {
                        if (!container.widgetHostController.hasAvailableWidgets()) {
                            viewModel.showStatus("No system Android widgets available on this device")
                            return@LauncherRoot
                        }
                        val allocated = container.widgetHostController.allocateWidgetId()
                        if (allocated == AppWidgetManager.INVALID_APPWIDGET_ID) {
                            viewModel.showStatus("Widget host unavailable on this device")
                            return@LauncherRoot
                        }
                        pendingWidgetId = allocated
                        val launched = runCatching {
                            appWidgetPickLauncher.launch(container.widgetHostController.buildPickIntent(allocated))
                        }.isSuccess
                        if (!launched) {
                            container.widgetHostController.deleteWidgetId(allocated)
                            pendingWidgetId = -1
                            viewModel.showStatus("System widget picker is not available")
                        }
                    },
                    onRequestDeviceAdmin = {
                        runCatching {
                            deviceAdminLauncher.launch(container.systemActions.buildDeviceAdminActivationIntent())
                        }.onFailure {
                            viewModel.showStatus("Device Admin settings unavailable on this device")
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Pressing Home returns cleanly to the main desktop canvas
        viewModel.closeOverlays()
    }

    override fun onStart() {
        super.onStart()
        val container = (application as GlasslineApplication).container
        container.widgetHostController.startListening()
        container.wallpaperTintRepository.refresh()
        viewModel.refreshToggles()
        viewModel.refreshCalendarEvents()
    }

    override fun onStop() {
        val container = (application as GlasslineApplication).container
        container.motionSensors.stop()
        container.widgetHostController.stopListening()
        super.onStop()
    }
}

@Composable
private fun LauncherRoot(
    state: app.glassline.launcher.ui.LauncherUiState,
    tiltFlow: StateFlow<ParallaxTilt>,
    viewModel: LauncherViewModel,
    container: AppContainer,
    onPickSystemWidget: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var initialDrawerCategory by remember { mutableStateOf<AppCategory?>(null) }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    BackHandler(enabled = state.openedFolderId != null || state.activeOverlay != LauncherOverlay.NONE) {
        initialDrawerCategory = null
        viewModel.closeOverlays()
    }

    fun executeGesture(binding: GestureBinding) {
        when (binding.action) {
            GestureAction.NONE -> Unit
            GestureAction.LOCK_SCREEN -> {
                if (!container.systemActions.lockScreen()) {
                    viewModel.showStatus("Enable Glassline Gesture Service or Device Admin in Settings to lock")
                }
            }
            GestureAction.EXPAND_NOTIFICATIONS -> container.systemActions.expandNotificationShade()
            GestureAction.OPEN_SEARCH -> viewModel.openOverlay(LauncherOverlay.SEARCH)
            GestureAction.OPEN_DRAWER -> {
                initialDrawerCategory = null
                viewModel.openOverlay(LauncherOverlay.DRAWER)
            }
            GestureAction.OPEN_SETTINGS -> viewModel.openOverlay(LauncherOverlay.SETTINGS)
            GestureAction.TOGGLE_FOCUS_MODE -> viewModel.toggleFocusMode()
            GestureAction.TOGGLE_FLASHLIGHT -> {
                if (!container.quickToggles.toggleFlashlight()) {
                    viewModel.showStatus("Flashlight not available on this device")
                }
            }
            GestureAction.LAUNCH_APP -> {
                val target = state.allApps.find { it.key.id == binding.targetAppKeyId }
                if (target != null) {
                    viewModel.launchApp(target.key)
                } else {
                    viewModel.showStatus("Assigned gesture app not found")
                }
            }
        }
    }

    val overlayOpen = state.activeOverlay != LauncherOverlay.NONE
    val reducedMotion = state.settings.reducedMotion

    // Silky GPU-only depth recession when any overlay opens (zero full-screen blur lag!)
    val homeScale by animateFloatAsState(
        targetValue = if (overlayOpen && !reducedMotion) 0.92f else 1.0f,
        animationSpec = GlassSprings.drawer(reducedMotion),
        label = "homeDepthScale",
    )
    val homeAlpha by animateFloatAsState(
        targetValue = if (overlayOpen) 0.0f else 1.0f,
        animationSpec = GlassSprings.drawer(reducedMotion),
        label = "homeDepthAlpha",
    )

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            HomeScreen(
                state = state,
                tiltFlow = tiltFlow,
                widgetHostController = container.widgetHostController,
                quickToggles = container.quickToggles,
                onLaunchApp = viewModel::launchApp,
                onOpenAppInfo = viewModel::openAppInfo,
                onUninstallApp = viewModel::uninstallApp,
                onHideApp = viewModel::toggleHiddenApp,
                onMoveOrCombineItem = viewModel::moveOrCombineHomeItem,
                onRemoveHomeItem = viewModel::removeHomeItem,
                onRemoveDockSlot = viewModel::removeDockSlot,
                onOpenFolder = viewModel::openFolder,
                onRenameFolder = viewModel::renameFolder,
                onRemoveFromFolder = viewModel::removeChildFromFolder,
                onAddGlassWidget = { kind -> viewModel.addGlassWidget(kind) },
                onPickSystemWidget = onPickSystemWidget,
                onRemoveWidget = viewModel::removeWidget,
                onResizeWidget = viewModel::resizeWidget,
                onUpdateQuickNote = viewModel::updateQuickNote,
                onAddHomePage = viewModel::addHomePage,
                onRemoveEmptyHomePage = viewModel::removeEmptyHomePage,
                onOpenWallpaperPicker = container.systemActions::openWallpaperPicker,
                onToggleFocusMode = viewModel::toggleFocusMode,
                onUndoShuffle = viewModel::undoShuffleLayout,
                onCalendarPermissionGranted = viewModel::refreshCalendarEvents,
                onSelectMoodTheme = { pack, intensity ->
                    viewModel.updateThemePack(pack)
                    viewModel.updateGlassIntensity(intensity)
                    viewModel.showStatus("Applied ${pack.displayName} mood")
                },
                onOpenDrawerCategory = { category ->
                    initialDrawerCategory = category
                    viewModel.openOverlay(LauncherOverlay.DRAWER)
                },
                onTriggerGesture = ::executeGesture,
                onOpenOverlay = { overlay ->
                    if (overlay == LauncherOverlay.DRAWER) initialDrawerCategory = null
                    viewModel.openOverlay(overlay)
                },
                modifier = Modifier.graphicsLayer {
                    scaleX = homeScale
                    scaleY = homeScale
                    alpha = homeAlpha
                },
            )

            // Liquid App Drawer
            AnimatedVisibility(
                visible = state.activeOverlay == LauncherOverlay.DRAWER,
                enter = fadeIn(GlassSprings.drawer(reducedMotion)) +
                    scaleIn(GlassSprings.drawer(reducedMotion), initialScale = 0.94f) +
                    slideInVertically(GlassSprings.drawer(reducedMotion)) { it / 10 },
                exit = fadeOut(GlassSprings.drawer(reducedMotion)) +
                    scaleOut(GlassSprings.drawer(reducedMotion), targetScale = 0.95f) +
                    slideOutVertically(GlassSprings.drawer(reducedMotion)) { it / 10 },
            ) {
                AppDrawerSheet(
                    state = state,
                    initialCategory = initialDrawerCategory,
                    onClose = {
                        initialDrawerCategory = null
                        viewModel.closeOverlays()
                    },
                    onLaunchApp = {
                        viewModel.launchApp(it)
                        viewModel.closeOverlays()
                    },
                    onAddToHome = { viewModel.addAppToHome(it) },
                    onAddToDock = { viewModel.addAppToDock(it) },
                    onHideApp = viewModel::toggleHiddenApp,
                    onUnlockHiddenWithPin = viewModel::unlockHiddenAppsWithPin,
                    onSetCategory = viewModel::setAppCategory,
                    onCreateCustomCategory = viewModel::createCustomCategory,
                    onAssignCustomCategory = viewModel::assignAppToCustomCategory,
                    onSetAppOverride = viewModel::setAppOverride,
                    onToggleDistracting = viewModel::toggleDistractingApp,
                    onOpenAppInfo = viewModel::openAppInfo,
                    onUninstallApp = viewModel::uninstallApp,
                )
            }

            // Unified Smart Search Overlay
            AnimatedVisibility(
                visible = state.activeOverlay == LauncherOverlay.SEARCH,
                enter = fadeIn(GlassSprings.drawer(reducedMotion)) +
                    scaleIn(GlassSprings.drawer(reducedMotion), initialScale = 0.95f) +
                    slideInVertically(GlassSprings.drawer(reducedMotion)) { it / 12 },
                exit = fadeOut(GlassSprings.drawer(reducedMotion)) +
                    scaleOut(GlassSprings.drawer(reducedMotion), targetScale = 0.96f) +
                    slideOutVertically(GlassSprings.drawer(reducedMotion)) { it / 12 },
            ) {
                UnifiedSearchOverlay(
                    state = state,
                    quickToggles = container.quickToggles,
                    systemActions = container.systemActions,
                    onQueryChange = viewModel::updateSearchQuery,
                    onClose = viewModel::closeOverlays,
                    onLaunchApp = {
                        viewModel.launchApp(it)
                        viewModel.closeOverlays()
                    },
                    onToggleFocusMode = viewModel::toggleFocusMode,
                    onOpenOverlay = viewModel::openOverlay,
                    onShowMessage = viewModel::showStatus,
                )
            }

            // Settings with Live Glass Preview & Theme Packs Carousel
            AnimatedVisibility(
                visible = state.activeOverlay == LauncherOverlay.SETTINGS,
                enter = fadeIn(GlassSprings.drawer(reducedMotion)) +
                    scaleIn(GlassSprings.drawer(reducedMotion), initialScale = 0.95f),
                exit = fadeOut(GlassSprings.drawer(reducedMotion)) +
                    scaleOut(GlassSprings.drawer(reducedMotion), targetScale = 0.96f),
            ) {
                SettingsScreen(
                    state = state,
                    systemActions = container.systemActions,
                    onClose = viewModel::closeOverlays,
                    onOpenQrPairing = { viewModel.openOverlay(LauncherOverlay.PAIRING) },
                    onThemeModeChange = viewModel::updateThemeMode,
                    onThemePackChange = viewModel::updateThemePack,
                    onGlassIntensityPreview = viewModel::previewGlassIntensity,
                    onGlassIntensityCommit = { viewModel.commitGlassIntensity() },
                    onRefractionChange = viewModel::updateRefractionEnabled,
                    onGrainPreview = viewModel::previewGrainOpacity,
                    onGrainCommit = { viewModel.commitGrainOpacity() },
                    onWallpaperTintChange = viewModel::updateWallpaperTint,
                    onHapticsChange = viewModel::updateHaptics,
                    onReducedMotionChange = viewModel::updateReducedMotion,
                    onGyroParallaxChange = viewModel::updateGyroParallax,
                    onShakeToShuffleChange = viewModel::updateShakeToShuffle,
                    onFocusModeToggle = viewModel::toggleFocusMode,
                    onIconMaskChange = viewModel::updateIconMask,
                    onIconPackChange = viewModel::updateIconPack,
                    onGridSizeChange = viewModel::updateGridSize,
                    onShowDockChange = viewModel::updateShowDock,
                    onShowDockCategoryRowChange = viewModel::updateShowDockCategoryRow,
                    onShowLabelsChange = viewModel::updateShowLabels,
                    onShowDrawerCategoriesChange = viewModel::updateShowDrawerCategories,
                    onShowNotificationBadgesChange = viewModel::updateShowNotificationBadges,
                    onSetHiddenAppsPin = viewModel::setHiddenAppsPin,
                    onGestureBindingChange = viewModel::updateGestureBinding,
                    onUnhideApp = viewModel::toggleHiddenApp,
                    onRequestDeviceAdmin = onRequestDeviceAdmin,
                    onExportBackup = viewModel::exportBackupJson,
                    onImportBackup = viewModel::importBackupJson,
                    onShowMessage = viewModel::showStatus,
                )
            }

            // Encrypted QR Device Pairing
            AnimatedVisibility(
                visible = state.activeOverlay == LauncherOverlay.PAIRING,
                enter = fadeIn(GlassSprings.drawer(reducedMotion)) +
                    scaleIn(GlassSprings.drawer(reducedMotion), initialScale = 0.95f),
                exit = fadeOut(GlassSprings.drawer(reducedMotion)) +
                    scaleOut(GlassSprings.drawer(reducedMotion), targetScale = 0.96f),
            ) {
                QrPairingScreen(
                    onClose = { viewModel.openOverlay(LauncherOverlay.SETTINGS) },
                    onCreateEncryptedPayload = viewModel::createEncryptedPairingPayload,
                    onDecryptAndApply = viewModel::decryptAndApplyPairing,
                )
            }

            // Hidden Glass Marble Mini Game
            AnimatedVisibility(
                visible = state.activeOverlay == LauncherOverlay.MARBLE_GAME,
                enter = fadeIn(GlassSprings.morph(reducedMotion)) +
                    scaleIn(GlassSprings.morph(reducedMotion), initialScale = 0.92f),
                exit = fadeOut(GlassSprings.morph(reducedMotion)) +
                    scaleOut(GlassSprings.morph(reducedMotion), targetScale = 0.94f),
            ) {
                GlassMarbleGame(
                    tiltFlow = tiltFlow,
                    onClose = viewModel::closeOverlays,
                )
            }
        }
    }
}
