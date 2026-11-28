package app.glassline.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.glassline.core.glass.GlassCard
import app.glassline.core.glass.GlassHapticKind
import app.glassline.core.glass.GlassSprings
import app.glassline.core.glass.LocalGlassConfig
import app.glassline.core.glass.glassPressScale
import app.glassline.core.glass.performGlassHaptic
import app.glassline.core.model.AppCategory
import app.glassline.core.model.AppEntry
import app.glassline.core.model.AppKey
import app.glassline.core.model.DockSlot
import app.glassline.core.model.FolderChild
import app.glassline.core.model.GestureBinding
import app.glassline.core.model.GlassWidgetKind
import app.glassline.core.model.HomeItem
import app.glassline.core.model.ThemePack
import app.glassline.launcher.system.ParallaxTilt
import app.glassline.launcher.system.QuickTogglesController
import app.glassline.launcher.system.WidgetHostController
import app.glassline.launcher.ui.LauncherOverlay
import app.glassline.launcher.ui.LauncherUiState
import app.glassline.launcher.ui.components.AppIconTile
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

@Composable
fun HomeScreen(
    state: LauncherUiState,
    tiltFlow: StateFlow<ParallaxTilt>,
    widgetHostController: WidgetHostController,
    quickToggles: QuickTogglesController,
    onLaunchApp: (AppKey) -> Unit,
    onOpenAppInfo: (AppKey) -> Unit,
    onUninstallApp: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onMoveOrCombineItem: (draggedId: String, targetPage: Int, targetRow: Int, targetCol: Int) -> Unit,
    onRemoveHomeItem: (String) -> Unit,
    onRemoveDockSlot: (Int) -> Unit,
    onOpenFolder: (String?) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onRemoveFromFolder: (String, FolderChild) -> Unit,
    onAddGlassWidget: (GlassWidgetKind) -> Unit,
    onPickSystemWidget: () -> Unit,
    onRemoveWidget: (String) -> Unit,
    onResizeWidget: (String, Int) -> Unit,
    onUpdateQuickNote: (String, String) -> Unit,
    onAddHomePage: () -> Unit,
    onRemoveEmptyHomePage: (Int) -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onUndoShuffle: () -> Unit,
    onCalendarPermissionGranted: () -> Unit,
    onSelectMoodTheme: (ThemePack, Float) -> Unit,
    onOpenDrawerCategory: (AppCategory) -> Unit,
    onTriggerGesture: (GestureBinding) -> Unit,
    onOpenOverlay: (LauncherOverlay) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    val view = LocalView.current
    val settings = state.settings
    val totalPages = 1 + settings.homeLayout.pageCount
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPages })

    var widgetEditMode by remember { mutableStateOf(false) }
    var showAddWidgetDialog by remember { mutableStateOf(false) }
    var showHomeSpaceMenu by remember { mutableStateOf(false) }
    var showQuickMoodDialog by remember { mutableStateOf(false) }
    var searchBarTapCounter by remember { mutableIntStateOf(0) }

    val appMap = remember(state.allApps) {
        state.allApps.associateBy { "${it.key.packageName}/${it.key.className}#${it.key.userSerial}" }
    }
    fun findApp(pkg: String, cls: String, serial: Long): AppEntry? =
        appMap["$pkg/$cls#$serial"] ?: state.allApps.find { it.key.packageName == pkg && it.key.className == cls }

    val statusPadding = WindowInsets.statusBars.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    var swipeDeltaY by remember { mutableFloatStateOf(0f) }

    val doubleTapBinding = settings.bindingFor("double_tap", settings.doubleTapGesture)
    val swipeDownBinding = settings.bindingFor("swipe_down", settings.swipeDownGesture)
    val swipeUpBinding = settings.bindingFor("swipe_up", settings.swipeUpGesture)
    val twoFingerBinding = settings.bindingFor("two_finger_tap", settings.twoFingerTapGesture)

    val homeCanvasScale by animateFloatAsState(
        targetValue = if (showHomeSpaceMenu && !settings.reducedMotion) 0.94f else 1.0f,
        animationSpec = GlassSprings.sheet(settings.reducedMotion),
        label = "homeSpaceZoom",
    )

    val currentPageNumber = pagerState.currentPage
    val currentPageCanBeDeleted = currentPageNumber >= 1 &&
        settings.homeLayout.pageCount > 1 &&
        settings.homeLayout.items.none { it.page == currentPageNumber }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(doubleTapBinding) {
                detectTapGestures(
                    onDoubleTap = {
                        view.performGlassHaptic(GlassHapticKind.SNAP, glass.hapticsEnabled)
                        onTriggerGesture(doubleTapBinding)
                    },
                )
            }
            .pointerInput(twoFingerBinding) {
                awaitEachGesture {
                    val first = awaitPointerEvent()
                    if (first.changes.size >= 2 && first.changes.all { it.pressed }) {
                        val next = awaitPointerEvent()
                        if (next.changes.none { it.pressed }) {
                            view.performGlassHaptic(GlassHapticKind.SNAP, glass.hapticsEnabled)
                            onTriggerGesture(twoFingerBinding)
                        }
                    }
                }
            }
            .pointerInput(swipeDownBinding, swipeUpBinding) {
                detectVerticalDragGestures(
                    onDragStart = { swipeDeltaY = 0f },
                    onVerticalDrag = { _, dragAmount -> swipeDeltaY += dragAmount },
                    onDragEnd = {
                        if (swipeDeltaY > 95f) {
                            view.performGlassHaptic(GlassHapticKind.SNAP, glass.hapticsEnabled)
                            onTriggerGesture(swipeDownBinding)
                        } else if (swipeDeltaY < -95f) {
                            view.performGlassHaptic(GlassHapticKind.SNAP, glass.hapticsEnabled)
                            onTriggerGesture(swipeUpBinding)
                        }
                        swipeDeltaY = 0f
                    },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = homeCanvasScale
                    scaleY = homeCanvasScale
                }
                .padding(top = statusPadding.calculateTopPadding() + 6.dp)
                .padding(bottom = navPadding.calculateBottomPadding() + 8.dp),
        ) {
            // Top controls + page dots + Focus/Undo pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(totalPages) { index ->
                        val active = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 18.dp else 6.dp,
                            animationSpec = GlassSprings.snap(settings.reducedMotion),
                            label = "pageDotWidth",
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) glass.accentColor else glass.contentSecondary.copy(alpha = 0.45f),
                                ),
                        )
                    }
                    if (settings.focusModeEnabled) {
                        Spacer(Modifier.width(6.dp))
                        GlassCard(
                            cornerRadius = 14.dp,
                            onClick = onToggleFocusMode,
                            accessibilityLabel = "Focus mode active, tap to disable",
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DoNotDisturbOn,
                                    contentDescription = null,
                                    tint = glass.accentColor,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Focus",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.contentPrimary,
                                )
                            }
                        }
                    }
                    if (state.canUndoShuffle) {
                        Spacer(Modifier.width(4.dp))
                        GlassCard(
                            cornerRadius = 14.dp,
                            onClick = onUndoShuffle,
                            accessibilityLabel = "Undo layout shuffle",
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = null,
                                    tint = glass.accentColor,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Undo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.contentPrimary,
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (pagerState.currentPage == 0) {
                        GlassCard(
                            cornerRadius = 16.dp,
                            onClick = { widgetEditMode = !widgetEditMode },
                            accessibilityLabel = if (widgetEditMode) "Finish editing widgets" else "Edit widgets",
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (widgetEditMode) Icons.Rounded.Done else Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = glass.contentPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (widgetEditMode) "Done" else "Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.contentPrimary,
                                )
                            }
                        }
                        GlassCard(cornerRadius = 16.dp) {
                            IconButton(
                                onClick = { showAddWidgetDialog = true },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add widget",
                                    tint = glass.contentPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        GlassCard(cornerRadius = 16.dp) {
                            IconButton(
                                onClick = onAddHomePage,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add home page",
                                    tint = glass.contentPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    GlassCard(cornerRadius = 16.dp) {
                        IconButton(
                            onClick = { onOpenOverlay(LauncherOverlay.SETTINGS) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Glassline Settings",
                                tint = glass.contentPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Main Pager: Page 0 = Ambient Smart Home Page, Pages 1..N = Home Grid
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIndex ->
                val pageModifier = Modifier.graphicsLayer {
                    if (!settings.reducedMotion) {
                        val offset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                            .coerceIn(-1f, 1f)
                        val absOffset = abs(offset)
                        val pageScale = 1f - absOffset * 0.06f
                        scaleX = pageScale
                        scaleY = pageScale
                        alpha = 1f - absOffset * 0.28f
                    }
                }
                if (pageIndex == 0) {
                    AmbientPage(
                        state = state,
                        widgetEditMode = widgetEditMode,
                        widgetHostController = widgetHostController,
                        quickToggles = quickToggles,
                        onLaunchApp = onLaunchApp,
                        onToggleFocusMode = onToggleFocusMode,
                        onRemoveWidget = onRemoveWidget,
                        onResizeWidget = onResizeWidget,
                        onUpdateQuickNote = onUpdateQuickNote,
                        onOpenSearch = { onOpenOverlay(LauncherOverlay.SEARCH) },
                        onCalendarPermissionGranted = onCalendarPermissionGranted,
                        onSelectMoodTheme = onSelectMoodTheme,
                        onLongPressFreeSpace = { showHomeSpaceMenu = true },
                        modifier = pageModifier,
                    )
                } else {
                    HomeGridPage(
                        pageNumber = pageIndex,
                        columns = settings.gridColumns,
                        rows = settings.gridRows,
                        items = settings.homeLayout.items.filter { it.page == pageIndex },
                        tiltFlow = tiltFlow,
                        gyroEnabled = settings.gyroParallaxEnabled && !settings.reducedMotion,
                        focusModeEnabled = settings.focusModeEnabled,
                        distractingAppKeys = settings.distractingAppKeys,
                        showNotificationBadges = settings.showNotificationBadges,
                        notificationCounts = state.notificationCounts,
                        appOverrides = settings.appOverrides,
                        showLabels = settings.showHomeLabels,
                        iconPackPackage = settings.iconPackPackage,
                        maskShape = settings.iconMaskShape,
                        hapticsEnabled = settings.hapticsEnabled,
                        reducedMotion = settings.reducedMotion,
                        findApp = ::findApp,
                        onLaunchApp = onLaunchApp,
                        onOpenFolder = { onOpenFolder(it) },
                        onOpenAppInfo = onOpenAppInfo,
                        onHideApp = onHideApp,
                        onUninstallApp = onUninstallApp,
                        onRemoveItem = onRemoveHomeItem,
                        onMoveOrCombine = onMoveOrCombineItem,
                        onLongPressFreeSpace = { showHomeSpaceMenu = true },
                        modifier = pageModifier,
                    )
                }
            }

            // Swipeable Quick Access Bar (Multi-Page Dock + Optional Category Shortcut Row + Search Pill)
            if (settings.showDock) {
                QuickAccessDock(
                    dockSlots = settings.homeLayout.dock,
                    dockPageCount = settings.homeLayout.dockPageCount,
                    showCategoryRow = settings.showDockCategoryRow,
                    iconPackPackage = settings.iconPackPackage,
                    maskShape = settings.iconMaskShape,
                    showBadges = settings.showNotificationBadges,
                    notificationCounts = state.notificationCounts,
                    focusModeEnabled = settings.focusModeEnabled,
                    distractingAppKeys = settings.distractingAppKeys,
                    appOverrides = settings.appOverrides,
                    findApp = ::findApp,
                    onLaunchApp = onLaunchApp,
                    onRemoveSlot = onRemoveDockSlot,
                    onOpenCategory = onOpenDrawerCategory,
                    onOpenSearch = { onOpenOverlay(LauncherOverlay.SEARCH) },
                    onSecretSearchIconTap = {
                        searchBarTapCounter++
                        if (searchBarTapCounter >= 5) {
                            searchBarTapCounter = 0
                            view.performGlassHaptic(GlassHapticKind.CONFIRM, glass.hapticsEnabled)
                            onOpenOverlay(LauncherOverlay.MARBLE_GAME)
                        } else {
                            onOpenOverlay(LauncherOverlay.SEARCH)
                        }
                    },
                    onOpenDrawer = { onOpenOverlay(LauncherOverlay.DRAWER) },
                )
            }
        }

        // Jelly-Morph Folder Overlay
        val openedFolder = settings.homeLayout.items
            .filterIsInstance<HomeItem.FolderItem>()
            .find { it.id == state.openedFolderId }

        AnimatedVisibility(
            visible = openedFolder != null,
            enter = fadeIn(GlassSprings.jellyMorph(settings.reducedMotion)) +
                scaleIn(GlassSprings.jellyMorph(settings.reducedMotion), initialScale = 0.72f),
            exit = fadeOut(GlassSprings.morph(settings.reducedMotion)) +
                scaleOut(GlassSprings.morph(settings.reducedMotion), targetScale = 0.80f),
        ) {
            if (openedFolder != null) {
                MorphingFolderModal(
                    folder = openedFolder,
                    iconPackPackage = settings.iconPackPackage,
                    maskShape = settings.iconMaskShape,
                    findApp = ::findApp,
                    onDismiss = { onOpenFolder(null) },
                    onLaunchApp = {
                        onOpenFolder(null)
                        onLaunchApp(it)
                    },
                    onRename = { newTitle -> onRenameFolder(openedFolder.id, newTitle) },
                    onRemoveChild = { child -> onRemoveFromFolder(openedFolder.id, child) },
                )
            }
        }
        // Long-Press Free Home Space Liquid Glass Menu
        AnimatedVisibility(
            visible = showHomeSpaceMenu,
            enter = fadeIn(GlassSprings.sheet(settings.reducedMotion)),
            exit = fadeOut(GlassSprings.sheet(settings.reducedMotion)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showHomeSpaceMenu = false },
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                HomeSpaceActionSheet(
                    focusModeEnabled = settings.focusModeEnabled,
                    canRemoveCurrentPage = currentPageCanBeDeleted,
                    bottomInset = navPadding.calculateBottomPadding(),
                    modifier = Modifier.animateEnterExit(
                        enter = slideInVertically(GlassSprings.sheet(settings.reducedMotion)) { it / 2 } +
                            scaleIn(GlassSprings.sheet(settings.reducedMotion), initialScale = 0.94f),
                        exit = slideOutVertically(GlassSprings.sheet(settings.reducedMotion)) { it / 2 } +
                            scaleOut(GlassSprings.sheet(settings.reducedMotion), targetScale = 0.96f),
                    ),
                    onDismiss = { showHomeSpaceMenu = false },
                    onWallpaper = {
                        showHomeSpaceMenu = false
                        onOpenWallpaperPicker()
                    },
                    onAddWidget = {
                        showHomeSpaceMenu = false
                        showAddWidgetDialog = true
                    },
                    onOpenSettings = {
                        showHomeSpaceMenu = false
                        onOpenOverlay(LauncherOverlay.SETTINGS)
                    },
                    onOpenMoods = {
                        showHomeSpaceMenu = false
                        showQuickMoodDialog = true
                    },
                    onAddPage = {
                        showHomeSpaceMenu = false
                        onAddHomePage()
                    },
                    onRemoveCurrentPage = {
                        showHomeSpaceMenu = false
                        onRemoveEmptyHomePage(currentPageNumber)
                    },
                    onToggleFocus = {
                        showHomeSpaceMenu = false
                        onToggleFocusMode()
                    },
                )
            }
        }
    }

    if (showAddWidgetDialog) {
        AddWidgetDialog(
            onDismiss = { showAddWidgetDialog = false },
            onSelectBuiltIn = { kind ->
                showAddWidgetDialog = false
                onAddGlassWidget(kind)
            },
            onPickSystemWidget = {
                showAddWidgetDialog = false
                onPickSystemWidget()
            },
        )
    }

    if (showQuickMoodDialog) {
        HomeQuickMoodDialog(
            onDismiss = { showQuickMoodDialog = false },
            onSelectMood = { pack, intensity ->
                onSelectMoodTheme(pack, intensity)
                showQuickMoodDialog = false
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeGridPage(
    pageNumber: Int,
    columns: Int,
    rows: Int,
    items: List<HomeItem>,
    tiltFlow: StateFlow<ParallaxTilt>,
    gyroEnabled: Boolean,
    focusModeEnabled: Boolean,
    distractingAppKeys: Set<String>,
    showNotificationBadges: Boolean,
    notificationCounts: Map<String, Int>,
    appOverrides: Map<String, app.glassline.core.model.AppOverride>,
    showLabels: Boolean,
    iconPackPackage: String?,
    maskShape: app.glassline.core.model.IconMaskShape,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    findApp: (String, String, Long) -> AppEntry?,
    onLaunchApp: (AppKey) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenAppInfo: (AppKey) -> Unit,
    onHideApp: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onMoveOrCombine: (draggedId: String, targetPage: Int, targetRow: Int, targetCol: Int) -> Unit,
    onLongPressFreeSpace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    val view = LocalView.current
    val density = LocalDensity.current
    // Read exclusively inside graphicsLayer{} so sensor updates NEVER trigger recomposition!
    val tiltState = tiltFlow.collectAsStateWithLifecycle()

    var draggingItem by remember { mutableStateOf<HomeItem?>(null) }
    var dragFingerOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var menuItem by remember { mutableStateOf<HomeItem?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        val safeColumns = columns.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val cellWidthPx = with(density) { (maxWidth / safeColumns).toPx() }.coerceAtLeast(1f)
        val cellHeightPx = with(density) { (maxHeight / safeRows).toPx() }.coerceAtLeast(1f)
        val cellWidthDp = maxWidth / safeColumns
        val cellHeightDp = maxHeight / safeRows
        // Responsive icon sizing so every device & grid density fits cleanly without clipping
        val adaptiveIconSize = minOf(cellWidthDp * 0.56f, cellHeightDp * 0.48f, 52.dp).coerceAtLeast(38.dp)
        val folderMiniIconSize = (adaptiveIconSize * 0.34f).coerceIn(14.dp, 19.dp)

        // Pure crisp white + strong dark shadow guarantees legibility over both bright sky and dark wallpaper areas
        val homeLabelShadow = remember {
            Shadow(
                color = Color.Black.copy(alpha = 0.84f),
                offset = Offset(0f, 1.5f),
                blurRadius = 6f,
            )
        }

        // Dedicated free-space long-press backdrop behind all icons so it NEVER conflicts with icon drag/menus
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(hapticsEnabled) {
                    detectTapGestures(
                        onLongPress = {
                            view.performGlassHaptic(GlassHapticKind.LONG_PRESS, hapticsEnabled)
                            onLongPressFreeSpace()
                        },
                    )
                },
        )

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                GlassCard(
                    cornerRadius = 22.dp,
                    elevated = false,
                    onLongClick = {
                        view.performGlassHaptic(GlassHapticKind.LONG_PRESS, hapticsEnabled)
                        onLongPressFreeSpace()
                    },
                ) {
                    Text(
                        text = "Long-press anywhere to customize • Swipe up for apps",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
            }
        }

        val activeHover = hoveredCell
        if (draggingItem != null && activeHover != null) {
            val (r, c) = activeHover
            Box(
                modifier = Modifier
                    .offset(x = cellWidthDp * c, y = cellHeightDp * r)
                    .size(width = cellWidthDp, height = cellHeightDp)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(glass.accentColor.copy(alpha = 0.18f))
                    .border(1.5.dp, glass.accentColor.copy(alpha = 0.75f), RoundedCornerShape(22.dp)),
            )
        }

        for (item in items) {
            key(item.id) {
                val safeCol = item.col.coerceIn(0, safeColumns - 1)
                val safeRow = item.row.coerceIn(0, safeRows - 1)
                val isDraggingThis = draggingItem?.id == item.id
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val pressScale by animateFloatAsState(
                    targetValue = when {
                        isDraggingThis -> 1.10f
                        isPressed && !reducedMotion -> 0.88f
                        else -> 1.0f
                    },
                    animationSpec = GlassSprings.snap(reducedMotion),
                    label = "itemScale",
                )

                // Neighbor push-away physics when another item is dragged adjacent to this cell
                val pushOffset = remember(activeHover, draggingItem?.id, safeRow, safeCol, reducedMotion) {
                    if (reducedMotion || activeHover == null || isDraggingThis) {
                        IntOffset.Zero
                    } else {
                        val dr = safeRow - activeHover.first
                        val dc = safeCol - activeHover.second
                        if (abs(dr) <= 1 && abs(dc) <= 1 && (dr != 0 || dc != 0)) {
                            IntOffset(x = dc.sign * 18, y = dr.sign * 18)
                        } else {
                            IntOffset.Zero
                        }
                    }
                }
                val animatedPush by animateIntOffsetAsState(
                    targetValue = pushOffset,
                    animationSpec = GlassSprings.snap(reducedMotion),
                    label = "neighborPush",
                )

                val itemOffsetX = if (isDraggingThis) {
                    dragFingerOffset.x - cellWidthPx / 2f
                } else {
                    cellWidthPx * safeCol + animatedPush.x
                }
                val itemOffsetY = if (isDraggingThis) {
                    dragFingerOffset.y - cellHeightPx / 2f
                } else {
                    cellHeightPx * safeRow + animatedPush.y
                }

                Box(
                    modifier = Modifier
                        .zIndex(if (isDraggingThis) 10f else 0f)
                        .offset {
                            IntOffset(itemOffsetX.roundToInt(), itemOffsetY.roundToInt())
                        }
                        .size(width = cellWidthDp, height = cellHeightDp)
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                            if (gyroEnabled && !isDraggingThis) {
                                val t = tiltState.value
                                translationX = t.x * 7f * (1f + safeRow * 0.10f)
                                translationY = t.y * 7f * (1f + safeCol * 0.08f)
                            }
                        }
                        .pointerInput(item.id, safeRow, safeCol, safeColumns, safeRows) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { localOffset ->
                                    view.performGlassHaptic(GlassHapticKind.LONG_PRESS, hapticsEnabled)
                                    draggingItem = item
                                    val baseX = cellWidthPx * safeCol + localOffset.x
                                    val baseY = cellHeightPx * safeRow + localOffset.y
                                    dragFingerOffset = Offset(baseX, baseY)
                                    hoveredCell = safeRow to safeCol
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragFingerOffset += dragAmount
                                    val targetCol = (dragFingerOffset.x / cellWidthPx)
                                        .toInt()
                                        .coerceIn(0, safeColumns - 1)
                                    val targetRow = (dragFingerOffset.y / cellHeightPx)
                                        .toInt()
                                        .coerceIn(0, safeRows - 1)
                                    val nextCell = targetRow to targetCol
                                    if (nextCell != hoveredCell) {
                                        view.performGlassHaptic(GlassHapticKind.SNAP, hapticsEnabled)
                                        hoveredCell = nextCell
                                    }
                                },
                                onDragEnd = {
                                    val target = hoveredCell
                                    if (target != null && (target.first != safeRow || target.second != safeCol)) {
                                        onMoveOrCombine(item.id, pageNumber, target.first, target.second)
                                        view.performGlassHaptic(GlassHapticKind.CONFIRM, hapticsEnabled)
                                    } else {
                                        menuItem = item
                                    }
                                    draggingItem = null
                                    hoveredCell = null
                                },
                                onDragCancel = {
                                    draggingItem = null
                                    hoveredCell = null
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                when (item) {
                    is HomeItem.AppShortcut -> {
                        val key = AppKey(item.packageName, item.className, item.userSerial)
                        val app = findApp(item.packageName, item.className, item.userSerial)
                        val label = item.customLabel ?: app?.label ?: item.packageName.substringAfterLast('.')
                        val badge = if (showNotificationBadges) notificationCounts[item.packageName] ?: 0 else 0
                        val dimmed = focusModeEnabled && key.id in distractingAppKeys
                        val overridePack = appOverrides[key.id]?.customIconPackPackage ?: iconPackPackage

                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        view.performGlassHaptic(GlassHapticKind.BOUNCE, hapticsEnabled)
                                        onLaunchApp(key)
                                    },
                                    onLongClick = { menuItem = item },
                                )
                                .padding(horizontal = 3.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AppIconTile(
                                packageName = item.packageName,
                                className = item.className,
                                label = label,
                                iconPackPackage = overridePack,
                                maskShape = maskShape,
                                size = adaptiveIconSize,
                                badgeCount = badge,
                                dimmedForFocus = dimmed,
                            )
                            if (showLabels) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        shadow = homeLabelShadow,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    is HomeItem.FolderItem -> {
                        val folderCorner by animateDpAsState(
                            targetValue = if (isPressed) 24.dp else 18.dp,
                            animationSpec = GlassSprings.jellyMorph(reducedMotion),
                            label = "jellyFolder",
                        )
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        view.performGlassHaptic(GlassHapticKind.TAP, hapticsEnabled)
                                        onOpenFolder(item.id)
                                    },
                                    onLongClick = { menuItem = item },
                                )
                                .padding(horizontal = 3.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            GlassCard(
                                modifier = Modifier
                                    .size(adaptiveIconSize + 2.dp)
                                    .semantics { contentDescription = "${item.title} folder" },
                                cornerRadius = folderCorner,
                                elevated = true,
                            ) {
                                val preview = item.children.take(4)
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    for (r in 0..1) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            for (c in 0..1) {
                                                val idx = r * 2 + c
                                                val child = preview.getOrNull(idx)
                                                if (child != null) {
                                                    val childApp = findApp(child.packageName, child.className, child.userSerial)
                                                    AppIconTile(
                                                        packageName = child.packageName,
                                                        className = child.className,
                                                        label = childApp?.label ?: child.packageName,
                                                        iconPackPackage = iconPackPackage,
                                                        maskShape = maskShape,
                                                        size = folderMiniIconSize,
                                                    )
                                                } else {
                                                    Spacer(Modifier.size(folderMiniIconSize))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (showLabels) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        shadow = homeLabelShadow,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    is HomeItem.GlassWidgetItem -> Unit
                }

                DropdownMenu(
                    expanded = menuItem?.id == item.id,
                    onDismissRequest = { menuItem = null },
                ) {
                    if (item is HomeItem.AppShortcut) {
                        val key = AppKey(item.packageName, item.className, item.userSerial)
                        DropdownMenuItem(
                            text = { Text("App Info") },
                            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                            onClick = {
                                menuItem = null
                                onOpenAppInfo(key)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Hide App") },
                            leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
                            onClick = {
                                menuItem = null
                                onHideApp(key.id)
                                onRemoveItem(item.id)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Uninstall") },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                            onClick = {
                                menuItem = null
                                onUninstallApp(item.packageName)
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Remove from Home") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                        onClick = {
                            menuItem = null
                            onRemoveItem(item.id)
                        },
                    )
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickAccessDock(
    dockSlots: List<DockSlot>,
    dockPageCount: Int,
    showCategoryRow: Boolean,
    iconPackPackage: String?,
    maskShape: app.glassline.core.model.IconMaskShape,
    showBadges: Boolean,
    notificationCounts: Map<String, Int>,
    focusModeEnabled: Boolean,
    distractingAppKeys: Set<String>,
    appOverrides: Map<String, app.glassline.core.model.AppOverride>,
    findApp: (String, String, Long) -> AppEntry?,
    onLaunchApp: (AppKey) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onOpenCategory: (AppCategory) -> Unit,
    onOpenSearch: () -> Unit,
    onSecretSearchIconTap: () -> Unit,
    onOpenDrawer: () -> Unit,
) {
    val glass = LocalGlassConfig.current
    val view = LocalView.current
    val dockPagerState = rememberPagerState(pageCount = { dockPageCount.coerceIn(1, 3) })

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (showCategoryRow) {
            val quickCats = remember {
                listOf(
                    AppCategory.COMMUNICATION to "Chat",
                    AppCategory.INTERNET to "Web",
                    AppCategory.MEDIA to "Media",
                    AppCategory.GAMES to "Games",
                    AppCategory.TOOLS to "Tools",
                    AppCategory.WORK to "Work",
                )
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(quickCats, key = { it.first.name }) { (cat, shortLabel) ->
                    GlassCard(
                        cornerRadius = 14.dp,
                        elevated = false,
                        onClick = {
                            view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                            onOpenCategory(cat)
                        },
                        accessibilityLabel = "Open ${cat.displayName} apps",
                    ) {
                        Text(
                            text = shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = glass.contentPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // Ergonomic bottom unified search & drawer trigger pill
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(46.dp),
            cornerRadius = 23.dp,
            elevated = true,
            onClick = onOpenSearch,
            accessibilityLabel = "Open unified search",
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onSecretSearchIconTap,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = glass.accentColor,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Search apps, calendar, web, math…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.contentSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = "All Apps",
                        tint = glass.contentPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        // Swipeable Multi-Page Frosted Glass Dock
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(72.dp),
            cornerRadius = 26.dp,
            elevated = true,
            accessibilityLabel = "Quick Access Dock",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 6.dp, bottom = 4.dp),
            ) {
                HorizontalPager(
                    state = dockPagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { page ->
                    val start = page * 5
                    val end = start + 4
                    val pageSlots = dockSlots.filter { it.position in start..end }.sortedBy { it.position }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        pageSlots.forEach { slot ->
                            val key = AppKey(slot.packageName, slot.className, slot.userSerial)
                            val app = findApp(slot.packageName, slot.className, slot.userSerial)
                            val label = app?.label ?: slot.packageName.substringAfterLast('.')
                            val badge = if (showBadges) notificationCounts[slot.packageName] ?: 0 else 0
                            val dimmed = focusModeEnabled && key.id in distractingAppKeys
                            val overridePack = appOverrides[key.id]?.customIconPackPackage ?: iconPackPackage
                            var showMenu by remember { mutableStateOf(false) }
                            val dockItemInteraction = remember { MutableInteractionSource() }

                            Box {
                                AppIconTile(
                                    packageName = slot.packageName,
                                    className = slot.className,
                                    label = label,
                                    iconPackPackage = overridePack,
                                    maskShape = maskShape,
                                    size = 44.dp,
                                    badgeCount = badge,
                                    dimmedForFocus = dimmed,
                                    modifier = Modifier
                                        .glassPressScale(dockItemInteraction, 0.86f, glass.reducedMotion)
                                        .combinedClickable(
                                            interactionSource = dockItemInteraction,
                                            indication = null,
                                            onClick = {
                                                view.performGlassHaptic(GlassHapticKind.BOUNCE, glass.hapticsEnabled)
                                                onLaunchApp(key)
                                            },
                                            onLongClick = { showMenu = true },
                                        ),
                                )
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Unpin from Dock") },
                                        onClick = {
                                            showMenu = false
                                            onRemoveSlot(slot.position)
                                        },
                                    )
                                }
                            }
                        }

                        if (pageSlots.isEmpty()) {
                            Text(
                                text = "Dock Page ${page + 1} • Long-press apps to pin",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.contentSecondary,
                            )
                        }
                    }
                }

                if (dockPagerState.pageCount > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(dockPagerState.pageCount) { i ->
                            val isSelected = dockPagerState.currentPage == i
                            val dotW by animateDpAsState(
                                targetValue = if (isSelected) 12.dp else 4.dp,
                                animationSpec = GlassSprings.snap(glass.reducedMotion),
                                label = "dockDotW",
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .height(4.dp)
                                    .width(dotW)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) glass.accentColor else glass.contentSecondary.copy(alpha = 0.42f),
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MorphingFolderModal(
    folder: HomeItem.FolderItem,
    iconPackPackage: String?,
    maskShape: app.glassline.core.model.IconMaskShape,
    findApp: (String, String, Long) -> AppEntry?,
    onDismiss: () -> Unit,
    onLaunchApp: (AppKey) -> Unit,
    onRename: (String) -> Unit,
    onRemoveChild: (FolderChild) -> Unit,
) {
    val glass = LocalGlassConfig.current
    var renaming by remember { mutableStateOf(false) }
    var draftTitle by remember(folder.title) { mutableStateOf(folder.title) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clickable(enabled = false) {},
            cornerRadius = 32.dp,
            elevated = true,
            accessibilityLabel = "${folder.title} folder contents",
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = folder.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.contentPrimary,
                        modifier = Modifier.clickable { renaming = true },
                    )
                    IconButton(onClick = { renaming = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename folder",
                            tint = glass.contentSecondary,
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.height(230.dp),
                ) {
                    items(folder.children, key = { "${it.packageName}/${it.className}#${it.userSerial}" }) { child ->
                        val app = findApp(child.packageName, child.className, child.userSerial)
                        val label = app?.label ?: child.packageName.substringAfterLast('.')
                        var menuOpen by remember { mutableStateOf(false) }
                        Box(contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.combinedClickable(
                                    onClick = {
                                        onLaunchApp(AppKey(child.packageName, child.className, child.userSerial))
                                    },
                                    onLongClick = { menuOpen = true },
                                ),
                            ) {
                                AppIconTile(
                                    packageName = child.packageName,
                                    className = child.className,
                                    label = label,
                                    iconPackPackage = iconPackPackage,
                                    maskShape = maskShape,
                                    size = 52.dp,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.contentPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Remove from Folder") },
                                    onClick = {
                                        menuOpen = false
                                        onRemoveChild(child)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (renaming) {
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Rename Folder") },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    singleLine = true,
                    label = { Text("Folder Name") },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(draftTitle)
                        renaming = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renaming = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun AddWidgetDialog(
    onDismiss: () -> Unit,
    onSelectBuiltIn: (GlassWidgetKind) -> Unit,
    onPickSystemWidget: () -> Unit,
) {
    val builtIns = GlassWidgetKind.entries.filter { it != GlassWidgetKind.ANDROID_APP_WIDGET }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Glass Widget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                builtIns.forEach { kind ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectBuiltIn(kind) }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Text(kind.displayName, fontWeight = FontWeight.Medium)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPickSystemWidget)
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Text("System Android Widget…", fontWeight = FontWeight.Medium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun HomeSpaceActionSheet(
    focusModeEnabled: Boolean,
    canRemoveCurrentPage: Boolean,
    bottomInset: Dp,
    onDismiss: () -> Unit,
    onWallpaper: () -> Unit,
    onAddWidget: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMoods: () -> Unit,
    onAddPage: () -> Unit,
    onRemoveCurrentPage: () -> Unit,
    onToggleFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    val view = LocalView.current

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomInset + 16.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        cornerRadius = 30.dp,
        elevated = true,
        accessibilityLabel = "Home screen customization menu",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Customize Home",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = glass.contentPrimary,
                    )
                    Text(
                        text = "Liquid Glass workspace tools",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.contentSecondary,
                    )
                }
                GlassCard(
                    cornerRadius = 18.dp,
                    elevated = false,
                    onClick = {
                        view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                        onDismiss()
                    },
                    accessibilityLabel = "Close customization menu",
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Done,
                            contentDescription = null,
                            tint = glass.accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.contentPrimary,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HomeSpaceActionTile(
                    icon = Icons.Rounded.Wallpaper,
                    label = "Wallpaper",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                        onWallpaper()
                    },
                )
                HomeSpaceActionTile(
                    icon = Icons.Rounded.Widgets,
                    label = "Widgets",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                        onAddWidget()
                    },
                )
                HomeSpaceActionTile(
                    icon = Icons.Rounded.Palette,
                    label = "Glass Studio",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                        onOpenSettings()
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HomeSpaceActionTile(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Moods",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                        onOpenMoods()
                    },
                )
                HomeSpaceActionTile(
                    icon = Icons.Rounded.PostAdd,
                    label = "Add Page",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                        onAddPage()
                    },
                )
                HomeSpaceActionTile(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    label = if (focusModeEnabled) "Focus On" else "Focus",
                    highlighted = focusModeEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                        onToggleFocus()
                    },
                )
            }

            if (canRemoveCurrentPage) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    elevated = false,
                    onClick = {
                        view.performGlassHaptic(GlassHapticKind.CONFIRM, glass.hapticsEnabled)
                        onRemoveCurrentPage()
                    },
                    accessibilityLabel = "Remove empty page",
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = glass.contentPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Remove Empty Page",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = glass.contentPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSpaceActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val glass = LocalGlassConfig.current
    GlassCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        elevated = false,
        onClick = onClick,
        accessibilityLabel = label,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) glass.accentColor else glass.contentPrimary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = if (highlighted) glass.accentColor else glass.contentPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HomeQuickMoodDialog(
    onDismiss: () -> Unit,
    onSelectMood: (ThemePack, Float) -> Unit,
) {
    val moods = listOf(
        Triple("Calm & Minimal", ThemePack.FROSTED_ICE, 0.58f),
        Triple("Deep Focus", ThemePack.MIDNIGHT_INK, 0.82f),
        Triple("Northern Lights", ThemePack.AURORA, 0.70f),
        Triple("Golden Hour", ThemePack.SUNSET_GEL, 0.66f),
        Triple("Electric Prism", ThemePack.NEON_CRYSTAL, 0.74f),
        Triple("Soft Morning", ThemePack.SOFT_PEARL, 0.54f),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Liquid Glass Moods") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pick a mood to instantly retune your Liquid Glass theme and frost depth:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                moods.forEach { (moodLabel, pack, intensity) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectMood(pack, intensity) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(moodLabel, fontWeight = FontWeight.Medium)
                        Text(pack.displayName)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

