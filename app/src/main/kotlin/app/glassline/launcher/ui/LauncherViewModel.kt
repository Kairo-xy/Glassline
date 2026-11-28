package app.glassline.launcher.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.glassline.core.data.IconPackInfo
import app.glassline.core.data.NotificationBadgeStore
import app.glassline.core.data.PairingCrypto
import app.glassline.core.data.PinHasher
import app.glassline.core.data.WallpaperTintPalette
import app.glassline.core.model.AppCategory
import app.glassline.core.model.AppEntry
import app.glassline.core.model.AppKey
import app.glassline.core.model.AppOverride
import app.glassline.core.model.CustomCategory
import app.glassline.core.model.DockSlot
import app.glassline.core.model.FolderChild
import app.glassline.core.model.GestureAction
import app.glassline.core.model.GestureBinding
import app.glassline.core.model.GlassThemeMode
import app.glassline.core.model.GlassWidgetKind
import app.glassline.core.model.HomeItem
import app.glassline.core.model.HomeLayoutConfig
import app.glassline.core.model.IconMaskShape
import app.glassline.core.model.LauncherSettings
import app.glassline.core.model.PairingBundle
import app.glassline.core.model.SearchResult
import app.glassline.core.model.ThemePack
import app.glassline.launcher.GlasslineApplication
import app.glassline.launcher.system.QuickTogglesState
import app.glassline.launcher.ui.components.AppIconMemoryCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class LauncherOverlay {
    NONE,
    DRAWER,
    SEARCH,
    SETTINGS,
    PAIRING,
    MARBLE_GAME,
}

data class LauncherUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val allApps: List<AppEntry> = emptyList(),
    val wallpaperPalette: WallpaperTintPalette = WallpaperTintPalette(),
    val activeOverlay: LauncherOverlay = LauncherOverlay.NONE,
    val openedFolderId: String? = null,
    val searchQuery: String = "",
    val searchResults: List<SearchResult> = emptyList(),
    val installedIconPacks: List<IconPackInfo> = emptyList(),
    val notificationCounts: Map<String, Int> = emptyMap(),
    val upcomingEvents: List<SearchResult.CalendarEventResult> = emptyList(),
    val togglesState: QuickTogglesState = QuickTogglesState(),
    val canUndoShuffle: Boolean = false,
    val hiddenAppsUnlocked: Boolean = false,
    val statusBanner: String? = null,
)

@OptIn(FlowPreview::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as GlasslineApplication).container
    private val settingsRepo = container.settingsRepository
    private val appRepo = container.appRepository
    private val iconPackManager = container.iconPackManager
    private val searchEngine = container.searchEngine
    private val calendarRepo = container.calendarRepository
    private val wallpaperRepo = container.wallpaperTintRepository
    private val quickToggles = container.quickToggles

    private val activeOverlay = MutableStateFlow(LauncherOverlay.NONE)
    private val openedFolderId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val searchResults = MutableStateFlow<List<SearchResult>>(emptyList())
    private val iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    private val upcomingEvents = MutableStateFlow<List<SearchResult.CalendarEventResult>>(emptyList())
    private val previousLayoutForUndo = MutableStateFlow<HomeLayoutConfig?>(null)
    private val hiddenAppsUnlocked = MutableStateFlow(false)
    private val statusBanner = MutableStateFlow<String?>(null)
    private val liveGlassIntensity = MutableStateFlow<Float?>(null)
    private val liveGrainOpacity = MutableStateFlow<Float?>(null)

    private var seededOnce = false

    private val effectiveSettings = combine(
        settingsRepo.settings,
        liveGlassIntensity,
        liveGrainOpacity,
    ) { persisted, liveIntensity, liveGrain ->
        var resolved = persisted
        if (liveIntensity != null) resolved = resolved.copy(glassIntensity = liveIntensity)
        if (liveGrain != null) resolved = resolved.copy(grainOpacity = liveGrain)
        resolved
    }

    private val baseState = combine(
        effectiveSettings,
        appRepo.apps,
        wallpaperRepo.palette,
        activeOverlay,
        openedFolderId,
    ) { settings, apps, palette, overlay, folderId ->
        LauncherUiState(
            settings = settings,
            allApps = apps,
            wallpaperPalette = palette,
            activeOverlay = overlay,
            openedFolderId = folderId,
        )
    }

    private val extraDataState = combine(
        NotificationBadgeStore.countsByPackage,
        upcomingEvents,
        quickToggles.state,
        previousLayoutForUndo,
        hiddenAppsUnlocked,
    ) { badges, events, toggles, undoLayout, unlocked ->
        ExtraSlice(badges, events, toggles, undoLayout != null, unlocked)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        baseState,
        searchQuery,
        searchResults,
        iconPacks,
        extraDataState,
        statusBanner,
    ) { values ->
        val base = values[0] as LauncherUiState
        val query = values[1] as String
        @Suppress("UNCHECKED_CAST")
        val results = values[2] as List<SearchResult>
        @Suppress("UNCHECKED_CAST")
        val packs = values[3] as List<IconPackInfo>
        val extra = values[4] as ExtraSlice
        val banner = values[5] as String?
        base.copy(
            searchQuery = query,
            searchResults = results,
            installedIconPacks = packs,
            notificationCounts = extra.badges,
            upcomingEvents = extra.events,
            togglesState = extra.toggles,
            canUndoShuffle = extra.canUndoShuffle,
            hiddenAppsUnlocked = extra.unlocked,
            statusBanner = banner,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(),
    )

    private data class ExtraSlice(
        val badges: Map<String, Int>,
        val events: List<SearchResult.CalendarEventResult>,
        val toggles: QuickTogglesState,
        val canUndoShuffle: Boolean,
        val unlocked: Boolean,
    )

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { settings ->
                appRepo.updateFilters(
                    hiddenKeys = settings.hiddenAppKeys,
                    overrides = settings.categoryOverrides,
                    customCategoryAssignments = settings.customCategoryAssignments,
                    appOverrides = settings.appOverrides,
                )
            }
        }

        viewModelScope.launch {
            combine(settingsRepo.settings, appRepo.apps) { s, a -> s to a }.collect { (s, apps) ->
                if (!seededOnce && apps.isNotEmpty() && s.homeLayout.items.isEmpty() && s.homeLayout.dock.isEmpty()) {
                    seededOnce = true
                    seedDefaultLayout(apps)
                }
            }
        }

        viewModelScope.launch {
            combine(
                searchQuery.debounce(70).distinctUntilChanged(),
                appRepo.apps,
            ) { q, apps -> q to apps }.collect { (q, apps) ->
                searchResults.value = searchEngine.search(q, apps)
            }
        }

        // Clean up home grid, folders, dock, recents, and icon cache if an app is uninstalled mid-session
        viewModelScope.launch {
            appRepo.removedPackages.collect { removedPkg ->
                AppIconMemoryCache.evictPackage(removedPkg)
                pruneUninstalledPackage(removedPkg)
                refreshIconPacks()
            }
        }

        // Evict cached icons and refresh icon packs whenever a package is installed or updated
        viewModelScope.launch {
            appRepo.changedPackages.collect { changedPkg ->
                AppIconMemoryCache.evictPackage(changedPkg)
                refreshIconPacks()
            }
        }

        refreshIconPacks()
        refreshCalendarEvents()
    }

    fun refreshIconPacks() {
        viewModelScope.launch(Dispatchers.IO) {
            iconPacks.value = iconPackManager.getInstalledIconPacks()
        }
    }

    fun refreshCalendarEvents() {
        viewModelScope.launch {
            upcomingEvents.value = calendarRepo.getUpcomingEvents(limit = 4)
        }
    }

    fun refreshToggles() = quickToggles.refresh()

    fun openOverlay(overlay: LauncherOverlay) {
        openedFolderId.value = null
        activeOverlay.value = overlay
        if (overlay != LauncherOverlay.SEARCH) {
            searchQuery.value = ""
        }
        if (overlay == LauncherOverlay.NONE) {
            hiddenAppsUnlocked.value = false
        }
    }

    fun closeOverlays() {
        when {
            openedFolderId.value != null -> openedFolderId.value = null
            activeOverlay.value != LauncherOverlay.NONE -> {
                activeOverlay.value = LauncherOverlay.NONE
                searchQuery.value = ""
                hiddenAppsUnlocked.value = false
            }
        }
    }

    fun openFolder(folderId: String?) {
        openedFolderId.value = folderId
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun clearStatusBanner() {
        statusBanner.value = null
    }

    fun showStatus(message: String) {
        statusBanner.value = message
    }

    fun launchApp(key: AppKey) {
        val launched = appRepo.launchApp(key)
        if (launched) {
            viewModelScope.launch {
                settingsRepo.update { current ->
                    val updatedRecents = (listOf(key.id) + current.recentAppKeys.filterNot { it == key.id }).take(8)
                    current.copy(recentAppKeys = updatedRecents)
                }
            }
        } else {
            statusBanner.value = "Unable to open app — it may have been uninstalled or disabled"
        }
    }

    private fun pruneUninstalledPackage(packageName: String) {
        viewModelScope.launch {
            var closedFolder = false
            settingsRepo.update { current ->
                val layout = current.homeLayout
                val updatedItems = layout.items.mapNotNull { item ->
                    when (item) {
                        is HomeItem.AppShortcut -> if (item.packageName == packageName) null else item
                        is HomeItem.FolderItem -> {
                            val remaining = item.children.filterNot { it.packageName == packageName }
                            when {
                                remaining.isEmpty() -> {
                                    if (openedFolderId.value == item.id) closedFolder = true
                                    null
                                }
                                remaining.size == 1 && remaining.size != item.children.size -> {
                                    if (openedFolderId.value == item.id) closedFolder = true
                                    val only = remaining.first()
                                    HomeItem.AppShortcut(
                                        id = "sc_${UUID.randomUUID()}",
                                        page = item.page,
                                        row = item.row,
                                        col = item.col,
                                        packageName = only.packageName,
                                        className = only.className,
                                        userSerial = only.userSerial,
                                    )
                                }
                                else -> item.copy(children = remaining)
                            }
                        }
                        is HomeItem.GlassWidgetItem -> item
                    }
                }
                val updatedDock = layout.dock.filterNot { it.packageName == packageName }
                val updatedRecents = current.recentAppKeys.filterNot { it.startsWith("$packageName/") }
                val updatedIconPack = if (current.iconPackPackage == packageName) null else current.iconPackPackage
                current.copy(
                    iconPackPackage = updatedIconPack,
                    recentAppKeys = updatedRecents,
                    homeLayout = layout.copy(items = updatedItems, dock = updatedDock),
                )
            }
            if (closedFolder) openedFolderId.value = null
        }
    }

    fun openAppInfo(key: AppKey) {
        appRepo.openAppInfo(key)
    }

    fun uninstallApp(packageName: String) {
        appRepo.requestUninstall(packageName)
    }

    private fun seedDefaultLayout(apps: List<AppEntry>) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                if (current.homeLayout.items.isNotEmpty() || current.homeLayout.dock.isNotEmpty()) {
                    return@update current
                }
                val visible = apps.filterNot { it.isHidden }
                val dockApps = visible.take(8).mapIndexed { index, app ->
                    DockSlot(
                        position = index,
                        packageName = app.key.packageName,
                        className = app.key.className,
                        userSerial = app.key.userSerial,
                    )
                }
                val remaining = visible.drop(8).take(8)
                val gridItems = remaining.mapIndexed { idx, app ->
                    HomeItem.AppShortcut(
                        id = "seed_${idx}_${app.key.packageName}",
                        page = 1,
                        row = idx / current.gridColumns,
                        col = idx % current.gridColumns,
                        packageName = app.key.packageName,
                        className = app.key.className,
                        userSerial = app.key.userSerial,
                    )
                }
                current.copy(
                    homeLayout = current.homeLayout.copy(
                        pageCount = 2,
                        dockPageCount = 2,
                        columns = current.gridColumns,
                        rows = current.gridRows,
                        items = gridItems,
                        dock = dockApps,
                    ),
                )
            }
        }
    }

    fun addAppToHome(app: AppEntry, targetPage: Int = 1) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val layout = current.homeLayout
                val occupied = layout.items.filter { it.page == targetPage }.map { it.row to it.col }.toSet()
                var freeSlot: Pair<Int, Int>? = null
                outer@ for (r in 0 until current.gridRows) {
                    for (c in 0 until current.gridColumns) {
                        if ((r to c) !in occupied) {
                            freeSlot = r to c
                            break@outer
                        }
                    }
                }
                val (page, slot) = if (freeSlot != null) {
                    targetPage to freeSlot
                } else {
                    (layout.pageCount) to (0 to 0)
                }
                val newItem = HomeItem.AppShortcut(
                    id = "sc_${UUID.randomUUID()}",
                    page = page,
                    row = slot.first,
                    col = slot.second,
                    packageName = app.key.packageName,
                    className = app.key.className,
                    userSerial = app.key.userSerial,
                )
                current.copy(
                    homeLayout = layout.copy(
                        pageCount = maxOf(layout.pageCount, page + 1),
                        items = layout.items + newItem,
                    ),
                )
            }
            statusBanner.value = "Added ${app.label} to Home"
        }
    }

    fun addAppToDock(app: AppEntry, dockPage: Int = 0) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val dock = current.homeLayout.dock.toMutableList()
                val alreadyExists = dock.any {
                    it.packageName == app.key.packageName && it.className == app.key.className
                }
                if (alreadyExists) return@update current
                val pageStart = dockPage * 5
                val pageEnd = pageStart + 4
                val usedInPage = dock.filter { it.position in pageStart..pageEnd }.map { it.position }.toSet()
                val freePos = (pageStart..pageEnd).firstOrNull { it !in usedInPage }
                val targetPos = freePos ?: (dock.maxOfOrNull { it.position }?.plus(1) ?: 0)
                    .coerceAtMost(current.homeLayout.dockPageCount * 5 - 1)
                dock.removeAll { it.position == targetPos }
                dock += DockSlot(
                    position = targetPos,
                    packageName = app.key.packageName,
                    className = app.key.className,
                    userSerial = app.key.userSerial,
                )
                current.copy(homeLayout = current.homeLayout.copy(dock = dock.sortedBy { it.position }))
            }
            statusBanner.value = "Pinned ${app.label} to Quick Access Bar"
        }
    }

    fun removeDockSlot(position: Int) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val updated = current.homeLayout.dock.filterNot { it.position == position }
                current.copy(homeLayout = current.homeLayout.copy(dock = updated))
            }
        }
    }

    fun moveOrCombineHomeItem(
        draggedId: String,
        targetPage: Int,
        targetRow: Int,
        targetCol: Int,
    ) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val layout = current.homeLayout
                val dragged = layout.items.find { it.id == draggedId } ?: return@update current
                val occupant = layout.items.find {
                    it.id != draggedId && it.page == targetPage && it.row == targetRow && it.col == targetCol
                }

                val updatedItems = when {
                    occupant == null -> {
                        layout.items.map { item ->
                            if (item.id == draggedId) relocate(item, targetPage, targetRow, targetCol) else item
                        }
                    }
                    dragged is HomeItem.AppShortcut && occupant is HomeItem.AppShortcut -> {
                        val folder = HomeItem.FolderItem(
                            id = "fld_${UUID.randomUUID()}",
                            page = targetPage,
                            row = targetRow,
                            col = targetCol,
                            title = "Folder",
                            children = listOf(
                                FolderChild(occupant.packageName, occupant.className, occupant.userSerial),
                                FolderChild(dragged.packageName, dragged.className, dragged.userSerial),
                            ),
                        )
                        layout.items.filterNot { it.id == draggedId || it.id == occupant.id } + folder
                    }
                    dragged is HomeItem.AppShortcut && occupant is HomeItem.FolderItem -> {
                        val newChild = FolderChild(dragged.packageName, dragged.className, dragged.userSerial)
                        val updatedFolder = occupant.copy(children = (occupant.children + newChild).distinct())
                        layout.items.filterNot { it.id == draggedId }.map {
                            if (it.id == occupant.id) updatedFolder else it
                        }
                    }
                    else -> {
                        layout.items.map { item ->
                            when (item.id) {
                                draggedId -> relocate(item, targetPage, targetRow, targetCol)
                                occupant.id -> relocate(item, dragged.page, dragged.row, dragged.col)
                                else -> item
                            }
                        }
                    }
                }
                current.copy(homeLayout = layout.copy(items = updatedItems))
            }
        }
    }

    private fun relocate(item: HomeItem, page: Int, row: Int, col: Int): HomeItem = when (item) {
        is HomeItem.AppShortcut -> item.copy(page = page, row = row, col = col)
        is HomeItem.FolderItem -> item.copy(page = page, row = row, col = col)
        is HomeItem.GlassWidgetItem -> item.copy(page = page, row = row, col = col)
    }

    fun shakeShuffleLayout() {
        val settings = uiState.value.settings
        if (!settings.shakeToShuffleEnabled || settings.homeLayout.items.size < 2) return
        viewModelScope.launch {
            settingsRepo.update { current ->
                previousLayoutForUndo.value = current.homeLayout
                val items = current.homeLayout.items
                val slots = items.map { Triple(it.page, it.row, it.col) }.shuffled()
                val shuffled = items.mapIndexed { idx, item ->
                    val (p, r, c) = slots[idx]
                    relocate(item, p, r, c)
                }
                current.copy(homeLayout = current.homeLayout.copy(items = shuffled))
            }
            statusBanner.value = "Shuffled home layout — tap Undo to revert"
        }
    }

    fun undoShuffleLayout() {
        val snapshot = previousLayoutForUndo.value ?: return
        viewModelScope.launch {
            settingsRepo.update { it.copy(homeLayout = snapshot) }
            previousLayoutForUndo.value = null
            statusBanner.value = "Restored previous home layout"
        }
    }

    fun removeHomeItem(itemId: String) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                current.copy(
                    homeLayout = current.homeLayout.copy(
                        items = current.homeLayout.items.filterNot { it.id == itemId },
                    ),
                )
            }
            if (openedFolderId.value == itemId) openedFolderId.value = null
        }
    }

    fun renameFolder(folderId: String, title: String) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val updated = current.homeLayout.items.map { item ->
                    if (item is HomeItem.FolderItem && item.id == folderId) {
                        item.copy(title = title.ifBlank { "Folder" })
                    } else {
                        item
                    }
                }
                current.copy(homeLayout = current.homeLayout.copy(items = updated))
            }
        }
    }

    fun removeChildFromFolder(folderId: String, child: FolderChild) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val updated = current.homeLayout.items.mapNotNull { item ->
                    if (item is HomeItem.FolderItem && item.id == folderId) {
                        val remaining = item.children.filterNot { it == child }
                        when {
                            remaining.isEmpty() -> null
                            remaining.size == 1 -> {
                                val only = remaining.first()
                                HomeItem.AppShortcut(
                                    id = "sc_${UUID.randomUUID()}",
                                    page = item.page,
                                    row = item.row,
                                    col = item.col,
                                    packageName = only.packageName,
                                    className = only.className,
                                    userSerial = only.userSerial,
                                )
                            }
                            else -> item.copy(children = remaining)
                        }
                    } else {
                        item
                    }
                }
                current.copy(homeLayout = current.homeLayout.copy(items = updated))
            }
        }
    }

    fun addHomePage() {
        viewModelScope.launch {
            settingsRepo.update { current ->
                current.copy(
                    homeLayout = current.homeLayout.copy(
                        pageCount = (current.homeLayout.pageCount + 1).coerceAtMost(6),
                    ),
                )
            }
        }
    }

    fun removeEmptyHomePage(pageNumber: Int) {
        viewModelScope.launch {
            var removed = false
            settingsRepo.update { current ->
                val layout = current.homeLayout
                if (layout.pageCount <= 1 || pageNumber < 1 || pageNumber > layout.pageCount) {
                    return@update current
                }
                val hasItems = layout.items.any { it.page == pageNumber }
                if (hasItems) return@update current
                removed = true
                val shifted = layout.items.map { item ->
                    if (item.page > pageNumber) relocate(item, item.page - 1, item.row, item.col) else item
                }
                current.copy(
                    homeLayout = layout.copy(
                        pageCount = (layout.pageCount - 1).coerceAtLeast(1),
                        items = shifted,
                    ),
                )
            }
            if (removed) {
                statusBanner.value = "Removed empty home page"
            } else {
                statusBanner.value = "Move or remove icons on this page before deleting it"
            }
        }
    }

    fun addGlassWidget(kind: GlassWidgetKind, androidWidgetId: Int? = null) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val widget = HomeItem.GlassWidgetItem(
                    id = "w_${UUID.randomUUID()}",
                    page = -1,
                    row = current.homeLayout.widgetPageWidgets.size,
                    col = 0,
                    spanCols = kind.defaultSpanCols,
                    spanRows = kind.defaultSpanRows,
                    kind = kind,
                    androidWidgetId = androidWidgetId,
                    noteText = if (kind == GlassWidgetKind.QUICK_NOTES) "Tap to edit note" else "",
                )
                current.copy(
                    homeLayout = current.homeLayout.copy(
                        widgetPageWidgets = current.homeLayout.widgetPageWidgets + widget,
                    ),
                )
            }
        }
    }

    fun resizeWidget(widgetId: String, deltaRows: Int) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val updated = current.homeLayout.widgetPageWidgets.map { w ->
                    if (w.id == widgetId) {
                        w.copy(spanRows = (w.spanRows + deltaRows).coerceIn(1, 4))
                    } else {
                        w
                    }
                }
                current.copy(homeLayout = current.homeLayout.copy(widgetPageWidgets = updated))
            }
        }
    }

    fun removeWidget(widgetId: String) {
        viewModelScope.launch {
            val existing = uiState.value.settings.homeLayout.widgetPageWidgets.find { it.id == widgetId }
            existing?.androidWidgetId?.let { container.widgetHostController.deleteWidgetId(it) }
            settingsRepo.update { current ->
                current.copy(
                    homeLayout = current.homeLayout.copy(
                        widgetPageWidgets = current.homeLayout.widgetPageWidgets.filterNot { it.id == widgetId },
                    ),
                )
            }
        }
    }

    fun updateQuickNote(widgetId: String, text: String) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val updated = current.homeLayout.widgetPageWidgets.map { w ->
                    if (w.id == widgetId) w.copy(noteText = text) else w
                }
                current.copy(homeLayout = current.homeLayout.copy(widgetPageWidgets = updated))
            }
        }
    }

    fun toggleHiddenApp(appKeyId: String) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val hidden = current.hiddenAppKeys.toMutableSet()
                if (!hidden.add(appKeyId)) hidden.remove(appKeyId)
                current.copy(hiddenAppKeys = hidden)
            }
        }
    }

    fun setHiddenAppsPin(pin: String?) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                if (pin.isNullOrBlank()) {
                    current.copy(hiddenAppsLockEnabled = false, hiddenAppsPinHash = null)
                } else {
                    current.copy(hiddenAppsLockEnabled = true, hiddenAppsPinHash = PinHasher.hashPin(pin))
                }
            }
            hiddenAppsUnlocked.value = true
        }
    }

    fun unlockHiddenAppsWithPin(pin: String): Boolean {
        val ok = PinHasher.verifyPin(pin, uiState.value.settings.hiddenAppsPinHash)
        if (ok) hiddenAppsUnlocked.value = true
        return ok
    }

    fun setAppCategory(appKeyId: String, category: AppCategory) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                current.copy(
                    categoryOverrides = current.categoryOverrides + (appKeyId to category),
                    customCategoryAssignments = current.customCategoryAssignments - appKeyId,
                )
            }
        }
    }

    fun createCustomCategory(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            settingsRepo.update { current ->
                val cat = CustomCategory(id = "cc_${UUID.randomUUID().toString().take(8)}", name = clean)
                current.copy(customCategories = current.customCategories + cat)
            }
        }
    }

    fun deleteCustomCategory(categoryId: String) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                current.copy(
                    customCategories = current.customCategories.filterNot { it.id == categoryId },
                    customCategoryAssignments = current.customCategoryAssignments.filterValues { it != categoryId },
                )
            }
        }
    }

    fun assignAppToCustomCategory(appKeyId: String, customCategoryId: String) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                current.copy(
                    customCategoryAssignments = current.customCategoryAssignments + (appKeyId to customCategoryId),
                )
            }
        }
    }

    fun setAppOverride(appKeyId: String, customLabel: String?, customIconPackPackage: String?) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val cleanLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() }
                val updatedMap = if (cleanLabel == null && customIconPackPackage == null) {
                    current.appOverrides - appKeyId
                } else {
                    current.appOverrides + (
                        appKeyId to AppOverride(
                            customLabel = cleanLabel,
                            customIconPackPackage = customIconPackPackage,
                        )
                    )
                }
                current.copy(appOverrides = updatedMap)
            }
        }
    }

    fun toggleFocusMode() {
        viewModelScope.launch {
            var nextFocus = false
            settingsRepo.update { current ->
                nextFocus = !current.focusModeEnabled
                current.copy(focusModeEnabled = nextFocus)
            }
            statusBanner.value = if (nextFocus) "Focus Mode enabled" else "Focus Mode turned off"
        }
    }

    fun toggleDistractingApp(appKeyId: String) {
        viewModelScope.launch {
            settingsRepo.update { current ->
                val next = current.distractingAppKeys.toMutableSet()
                if (!next.add(appKeyId)) next.remove(appKeyId)
                current.copy(distractingAppKeys = next)
            }
        }
    }

    fun updateThemeMode(mode: GlassThemeMode) = updatePref { it.copy(themeMode = mode) }
    fun updateThemePack(pack: ThemePack) = updatePref { it.copy(themePack = pack) }
    fun previewGlassIntensity(intensity: Float) {
        liveGlassIntensity.value = intensity.coerceIn(0.15f, 1.0f)
    }

    fun commitGlassIntensity(intensity: Float? = null) {
        val target = (intensity ?: liveGlassIntensity.value ?: uiState.value.settings.glassIntensity)
            .coerceIn(0.15f, 1.0f)
        viewModelScope.launch {
            settingsRepo.update { it.copy(glassIntensity = target) }
            liveGlassIntensity.value = null
        }
    }

    fun updateGlassIntensity(intensity: Float) {
        liveGlassIntensity.value = null
        updatePref { it.copy(glassIntensity = intensity.coerceIn(0.15f, 1.0f)) }
    }

    fun updateRefractionEnabled(enabled: Boolean) = updatePref { it.copy(refractionEnabled = enabled) }

    fun previewGrainOpacity(opacity: Float) {
        liveGrainOpacity.value = opacity.coerceIn(0.0f, 0.14f)
    }

    fun commitGrainOpacity(opacity: Float? = null) {
        val target = (opacity ?: liveGrainOpacity.value ?: uiState.value.settings.grainOpacity)
            .coerceIn(0.0f, 0.14f)
        viewModelScope.launch {
            settingsRepo.update { it.copy(grainOpacity = target) }
            liveGrainOpacity.value = null
        }
    }

    fun updateGrainOpacity(opacity: Float) {
        liveGrainOpacity.value = null
        updatePref { it.copy(grainOpacity = opacity.coerceIn(0.0f, 0.14f)) }
    }
    fun updateWallpaperTint(enabled: Boolean) = updatePref { it.copy(wallpaperTintEnabled = enabled) }
    fun updateHaptics(enabled: Boolean) = updatePref { it.copy(hapticsEnabled = enabled) }
    fun updateReducedMotion(enabled: Boolean) = updatePref { it.copy(reducedMotion = enabled) }
    fun updateGyroParallax(enabled: Boolean) = updatePref { it.copy(gyroParallaxEnabled = enabled) }
    fun updateShakeToShuffle(enabled: Boolean) = updatePref { it.copy(shakeToShuffleEnabled = enabled) }
    fun updateIconMask(shape: IconMaskShape) = updatePref { it.copy(iconMaskShape = shape) }
    fun updateIconPack(packageName: String?) = updatePref { it.copy(iconPackPackage = packageName) }
    fun updateGridSize(cols: Int, rows: Int) = updatePref { current ->
        val safeCols = cols.coerceIn(3, 6)
        val safeRows = rows.coerceIn(4, 7)
        val clampedItems = current.homeLayout.items.map { item ->
            val clampedRow = item.row.coerceIn(0, safeRows - 1)
            val clampedCol = item.col.coerceIn(0, safeCols - 1)
            if (clampedRow != item.row || clampedCol != item.col) {
                relocate(item, item.page, clampedRow, clampedCol)
            } else {
                item
            }
        }
        current.copy(
            gridColumns = safeCols,
            gridRows = safeRows,
            homeLayout = current.homeLayout.copy(
                columns = safeCols,
                rows = safeRows,
                items = clampedItems,
            ),
        )
    }
    fun updateShowDock(show: Boolean) = updatePref { it.copy(showDock = show) }
    fun updateShowDockCategoryRow(show: Boolean) = updatePref { it.copy(showDockCategoryRow = show) }
    fun updateShowLabels(show: Boolean) = updatePref { it.copy(showHomeLabels = show) }
    fun updateShowDrawerCategories(show: Boolean) = updatePref { it.copy(showDrawerCategories = show) }
    fun updateShowNotificationBadges(show: Boolean) = updatePref { it.copy(showNotificationBadges = show) }

    fun updateDoubleTapGesture(action: GestureAction) = updatePref { it.copy(doubleTapGesture = action) }
    fun updateSwipeDownGesture(action: GestureAction) = updatePref { it.copy(swipeDownGesture = action) }
    fun updateSwipeUpGesture(action: GestureAction) = updatePref { it.copy(swipeUpGesture = action) }
    fun updateTwoFingerTapGesture(action: GestureAction) = updatePref { it.copy(twoFingerTapGesture = action) }
    fun updateGestureBinding(slot: String, binding: GestureBinding) = updatePref {
        it.copy(gestureBindings = it.gestureBindings + (slot to binding))
    }

    private fun updatePref(block: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { settingsRepo.update(block) }
    }

    suspend fun createEncryptedPairingPayload(pin: String): String = withContext(Dispatchers.Default) {
        val bundle = PairingBundle(
            exportedAtEpochMs = System.currentTimeMillis(),
            deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            settings = uiState.value.settings,
        )
        PairingCrypto.encryptBundle(bundle, pin)
    }

    suspend fun decryptAndApplyPairing(qrPayload: String, pin: String): Result<PairingBundle> =
        withContext(Dispatchers.Default) {
            runCatching {
                val bundle = PairingCrypto.decryptBundle(qrPayload, pin)
                settingsRepo.replaceAll(bundle.settings)
                statusBanner.value = "Applied layout & theme from ${bundle.deviceName}"
                bundle
            }
        }

    suspend fun exportBackupJson(): String =
        settingsRepo.exportBackupJson("${Build.MANUFACTURER} ${Build.MODEL}".trim())

    suspend fun importBackupJson(rawJson: String): Result<PairingBundle> =
        settingsRepo.importBackupJson(rawJson).onSuccess {
            statusBanner.value = "Restored backup from ${it.deviceName}"
        }
}
