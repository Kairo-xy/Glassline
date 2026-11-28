package app.glassline.launcher.ui.drawer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.glassline.core.glass.GlassCard
import app.glassline.core.glass.GlassHapticKind
import app.glassline.core.glass.GlassSprings
import app.glassline.core.glass.LocalGlassConfig
import app.glassline.core.glass.glassPressScale
import app.glassline.core.glass.performGlassHaptic
import app.glassline.core.model.AppCategory
import app.glassline.core.model.AppEntry
import app.glassline.core.model.AppKey
import app.glassline.launcher.ui.LauncherUiState
import app.glassline.launcher.ui.components.AppIconTile
import kotlinx.coroutines.launch

private sealed interface DrawerCategoryFilter {
    data object All : DrawerCategoryFilter
    data class BuiltIn(val category: AppCategory) : DrawerCategoryFilter
    data class Custom(val id: String, val name: String) : DrawerCategoryFilter
    data object HiddenVault : DrawerCategoryFilter
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerSheet(
    state: LauncherUiState,
    initialCategory: AppCategory? = null,
    onClose: () -> Unit,
    onLaunchApp: (AppKey) -> Unit,
    onAddToHome: (AppEntry) -> Unit,
    onAddToDock: (AppEntry) -> Unit,
    onHideApp: (String) -> Unit,
    onUnlockHiddenWithPin: (String) -> Boolean,
    onSetCategory: (String, AppCategory) -> Unit,
    onCreateCustomCategory: (String) -> Unit,
    onAssignCustomCategory: (String, String) -> Unit,
    onSetAppOverride: (String, String?, String?) -> Unit,
    onToggleDistracting: (String) -> Unit,
    onOpenAppInfo: (AppKey) -> Unit,
    onUninstallApp: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    val view = LocalView.current
    val settings = state.settings
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    var selectedFilter by remember(initialCategory) {
        mutableStateOf<DrawerCategoryFilter>(
            if (initialCategory != null) DrawerCategoryFilter.BuiltIn(initialCategory) else DrawerCategoryFilter.All,
        )
    }
    var filterQuery by remember { mutableStateOf("") }
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    var categoryPickerApp by remember { mutableStateOf<AppEntry?>(null) }
    var customizingApp by remember { mutableStateOf<AppEntry?>(null) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var showPinPromptForHidden by remember { mutableStateOf(false) }

    val visibleApps by remember(state.allApps, selectedFilter, filterQuery, state.hiddenAppsUnlocked) {
        derivedStateOf {
            state.allApps
                .asSequence()
                .filter { app ->
                    when (val f = selectedFilter) {
                        DrawerCategoryFilter.HiddenVault -> app.isHidden
                        DrawerCategoryFilter.All -> !app.isHidden
                        is DrawerCategoryFilter.BuiltIn ->
                            !app.isHidden && app.customCategoryId == null && app.category == f.category
                        is DrawerCategoryFilter.Custom ->
                            !app.isHidden && app.customCategoryId == f.id
                    }
                }
                .filter {
                    filterQuery.isBlank() ||
                        it.label.contains(filterQuery, ignoreCase = true) ||
                        it.key.packageName.contains(filterQuery, ignoreCase = true)
                }
                .sortedBy { it.label.lowercase() }
                .toList()
        }
    }

    val recentApps by remember(state.allApps, settings.recentAppKeys) {
        derivedStateOf {
            val byId = state.allApps.associateBy { it.key.id }
            settings.recentAppKeys.mapNotNull { byId[it] }.filterNot { it.isHidden }.take(6)
        }
    }

    val availableCategories = remember(state.allApps) {
        AppCategory.entries.filter { cat ->
            state.allApps.any { !it.isHidden && it.customCategoryId == null && it.category == cat }
        }
    }

    val alphabet = remember { ('A'..'Z').toList() + '#' }
    val letterIndices = remember(visibleApps) {
        buildMap {
            visibleApps.forEachIndexed { idx, app ->
                val ch = app.label.firstOrNull()?.uppercaseChar() ?: '#'
                val key = if (ch in 'A'..'Z') ch else '#'
                if (!containsKey(key)) put(key, idx)
            }
        }
    }

    val statusPadding = WindowInsets.statusBars.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    val headerTitle = when (val f = selectedFilter) {
        DrawerCategoryFilter.All -> "All Apps"
        is DrawerCategoryFilter.BuiltIn -> f.category.displayName
        is DrawerCategoryFilter.Custom -> f.name
        DrawerCategoryFilter.HiddenVault -> "Hidden Vault"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.scrimColor)
            // Scaffold already applies system-bar insets to this overlay's content.
            // Avoid adding a second status/navigation inset here, which creates a visible gap.
            .padding(top = 0.dp, bottom = 0.dp)
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.contentPrimary,
                    )
                    Text(
                        text = "${visibleApps.size} apps",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.contentSecondary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassCard(
                        cornerRadius = 18.dp,
                        onClick = {
                            if (selectedFilter == DrawerCategoryFilter.HiddenVault) {
                                selectedFilter = DrawerCategoryFilter.All
                            } else if (settings.hiddenAppsLockEnabled && !state.hiddenAppsUnlocked) {
                                showPinPromptForHidden = true
                            } else {
                                selectedFilter = DrawerCategoryFilter.HiddenVault
                            }
                        },
                        accessibilityLabel = "Toggle hidden apps vault",
                    ) {
                        Icon(
                            imageVector = if (settings.hiddenAppsLockEnabled) Icons.Rounded.Lock else Icons.Rounded.VisibilityOff,
                            contentDescription = "Hidden Apps",
                            tint = if (selectedFilter == DrawerCategoryFilter.HiddenVault) glass.accentColor else glass.contentPrimary,
                            modifier = Modifier.padding(9.dp).size(18.dp),
                        )
                    }
                    GlassCard(cornerRadius = 18.dp) {
                        IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Drawer",
                                tint = glass.contentPrimary,
                            )
                        }
                    }
                }
            }

            // Recent Apps Strip
            if (recentApps.isNotEmpty() && selectedFilter == DrawerCategoryFilter.All && filterQuery.isBlank()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(recentApps, key = { "recent_${it.key.id}" }) { app ->
                        val badge = if (settings.showNotificationBadges) {
                            state.notificationCounts[app.key.packageName] ?: 0
                        } else {
                            0
                        }
                        val overridePack = settings.appOverrides[app.key.id]?.customIconPackPackage
                            ?: settings.iconPackPackage
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    view.performGlassHaptic(GlassHapticKind.BOUNCE, glass.hapticsEnabled)
                                    onLaunchApp(app.key)
                                }
                                .padding(vertical = 2.dp),
                        ) {
                            AppIconTile(
                                packageName = app.key.packageName,
                                className = app.key.className,
                                label = app.label,
                                iconPackPackage = overridePack,
                                maskShape = settings.iconMaskShape,
                                size = 42.dp,
                                badgeCount = badge,
                            )
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.contentSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Auto-Categorized + Custom Category Chips
            if (settings.showDrawerCategories) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        DrawerCategoryChip(
                            label = "All",
                            selected = selectedFilter == DrawerCategoryFilter.All,
                            onClick = {
                                view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                                selectedFilter = DrawerCategoryFilter.All
                            },
                        )
                    }
                    items(settings.customCategories, key = { "custom_${it.id}" }) { custom ->
                        DrawerCategoryChip(
                            label = custom.name,
                            selected = selectedFilter == DrawerCategoryFilter.Custom(custom.id, custom.name),
                            onClick = {
                                view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                                val target = DrawerCategoryFilter.Custom(custom.id, custom.name)
                                selectedFilter = if (selectedFilter == target) DrawerCategoryFilter.All else target
                            },
                        )
                    }
                    items(availableCategories, key = { it.name }) { category ->
                        val target = DrawerCategoryFilter.BuiltIn(category)
                        DrawerCategoryChip(
                            label = category.displayName,
                            selected = selectedFilter == target,
                            onClick = {
                                view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                                selectedFilter = if (selectedFilter == target) DrawerCategoryFilter.All else target
                            },
                        )
                    }
                    item {
                        GlassCard(
                            cornerRadius = 18.dp,
                            elevated = false,
                            onClick = { showNewCategoryDialog = true },
                            accessibilityLabel = "Create custom category",
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = glass.accentColor, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Category", style = MaterialTheme.typography.labelMedium, color = glass.accentColor)
                            }
                        }
                    }
                }
            }

            // Grid + Right-edge Alphabet Scroller with fluid category transition
            AnimatedContent(
                targetState = selectedFilter,
                transitionSpec = {
                    (fadeIn(GlassSprings.drawer(settings.reducedMotion)) +
                        slideInVertically(GlassSprings.drawer(settings.reducedMotion)) { it / 28 }) togetherWith
                        (fadeOut(GlassSprings.drawer(settings.reducedMotion)) +
                            slideOutVertically(GlassSprings.drawer(settings.reducedMotion)) { -it / 36 })
                },
                label = "drawerCategorySwap",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { targetFilter ->
                // Build the grid from AnimatedContent's target state so each category
                // transition displays distinct content and animates correctly.
                val targetApps = remember(state.allApps, targetFilter, filterQuery) {
                    state.allApps
                        .asSequence()
                        .filter { app ->
                            when (targetFilter) {
                                DrawerCategoryFilter.HiddenVault -> app.isHidden
                                DrawerCategoryFilter.All -> !app.isHidden
                                is DrawerCategoryFilter.BuiltIn ->
                                    !app.isHidden && app.customCategoryId == null && app.category == targetFilter.category
                                is DrawerCategoryFilter.Custom ->
                                    !app.isHidden && app.customCategoryId == targetFilter.id
                            }
                        }
                        .filter {
                            filterQuery.isBlank() ||
                                it.label.contains(filterQuery, ignoreCase = true) ||
                                it.key.packageName.contains(filterQuery, ignoreCase = true)
                        }
                        .sortedBy { it.label.lowercase() }
                        .toList()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (targetApps.isEmpty()) {
                        val emptyMessage = when {
                            filterQuery.isNotBlank() -> "No apps matching \"$filterQuery\""
                            selectedFilter == DrawerCategoryFilter.HiddenVault -> "No hidden apps in your vault yet."
                            selectedFilter is DrawerCategoryFilter.Custom -> "No apps in this category yet. Long-press any app to move it here."
                            state.allApps.isEmpty() -> "Loading installed apps…"
                            else -> "No apps in this category."
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlassCard(cornerRadius = 22.dp, elevated = false) {
                                Text(
                                    text = emptyMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.contentSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(start = 14.dp, end = 34.dp, top = 8.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(targetApps, key = { it.key.id }) { app ->
                                var menuOpen by remember { mutableStateOf(false) }
                                val tileInteraction = remember { MutableInteractionSource() }
                                val badge = if (settings.showNotificationBadges) {
                                    state.notificationCounts[app.key.packageName] ?: 0
                                } else {
                                    0
                                }
                                val dimmed = settings.focusModeEnabled && app.key.id in settings.distractingAppKeys
                                val overridePack = settings.appOverrides[app.key.id]?.customIconPackPackage
                                    ?: settings.iconPackPackage

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .glassPressScale(tileInteraction, 0.89f, settings.reducedMotion)
                                            .clip(RoundedCornerShape(16.dp))
                                            .combinedClickable(
                                                interactionSource = tileInteraction,
                                                indication = null,
                                                onClick = {
                                                    view.performGlassHaptic(GlassHapticKind.BOUNCE, glass.hapticsEnabled)
                                                    onLaunchApp(app.key)
                                                },
                                                onLongClick = {
                                                    view.performGlassHaptic(GlassHapticKind.LONG_PRESS, glass.hapticsEnabled)
                                                    menuOpen = true
                                                },
                                            )
                                            .padding(4.dp),
                                    ) {
                                        AppIconTile(
                                            packageName = app.key.packageName,
                                            className = app.key.className,
                                            label = app.label,
                                            iconPackPackage = overridePack,
                                            maskShape = settings.iconMaskShape,
                                            size = 48.dp,
                                            badgeCount = badge,
                                            dimmedForFocus = dimmed,
                                        )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.contentPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Add to Home") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onAddToHome(app)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Pin to Quick Access Bar") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onAddToDock(app)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Customize Label & Icon") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        customizingApp = app
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Move Category") },
                                    leadingIcon = { Icon(Icons.Rounded.Category, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        categoryPickerApp = app
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(if (app.key.id in settings.distractingAppKeys) "Remove Focus Dim" else "Dim in Focus Mode")
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.DoNotDisturbOn, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onToggleDistracting(app.key.id)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (app.isHidden) "Unhide App" else "Hide App") },
                                    leadingIcon = {
                                        Icon(
                                            if (app.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onHideApp(app.key.id)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("App Info") },
                                    leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onOpenAppInfo(app.key)
                                    },
                                )
                                if (!app.isSystemApp) {
                                    DropdownMenuItem(
                                        text = { Text("Uninstall") },
                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            onUninstallApp(app.key.packageName)
                                        },
                                    )
                                        }
                                    }
                                }
                            }
                        }

                        // Alphabet Scroller Rail
                        AlphabetScrollerRail(
                            alphabet = alphabet,
                            activeLetter = activeLetter,
                            onLetterSelected = { letter ->
                                if (activeLetter != letter) {
                                    activeLetter = letter
                                    view.performGlassHaptic(GlassHapticKind.SNAP, glass.hapticsEnabled)
                                }
                                val targetIdx = letterIndices[letter]
                                if (targetIdx != null) {
                                    scope.launch { gridState.scrollToItem(targetIdx) }
                                }
                            },
                            onRelease = { activeLetter = null },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 6.dp),
                        )

                        activeLetter?.let { ch ->
                            GlassCard(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(74.dp),
                                cornerRadius = 24.dp,
                                elevated = true,
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ch.toString(),
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = glass.accentColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Ergonomic Drawer Filter Bar
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .height(50.dp),
                cornerRadius = 25.dp,
                elevated = true,
                accessibilityLabel = "Filter drawer apps",
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = glass.accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (filterQuery.isEmpty()) {
                            Text(
                                text = "Filter drawer apps…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.contentSecondary,
                            )
                        }
                        BasicTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = glass.contentPrimary),
                            cursorBrush = SolidColor(glass.accentColor),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (filterQuery.isNotEmpty()) {
                        IconButton(onClick = { filterQuery = "" }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = glass.contentSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    // Move App Category Dialog
    categoryPickerApp?.let { targetApp ->
        AlertDialog(
            onDismissRequest = { categoryPickerApp = null },
            title = { Text("Category for ${targetApp.label}") },
            text = {
                Column {
                    settings.customCategories.forEach { custom ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onAssignCustomCategory(targetApp.key.id, custom.id)
                                    categoryPickerApp = null
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("${custom.name} (Custom)")
                            if (targetApp.customCategoryId == custom.id) {
                                Text("Active", color = glass.accentColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    AppCategory.entries.forEach { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetCategory(targetApp.key.id, cat)
                                    categoryPickerApp = null
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(cat.displayName)
                            if (targetApp.customCategoryId == null && targetApp.category == cat) {
                                Text("Active", color = glass.accentColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { categoryPickerApp = null }) { Text("Close") }
            },
        )
    }

    // Per-App Label & Icon Pack Override Dialog
    customizingApp?.let { targetApp ->
        val existing = settings.appOverrides[targetApp.key.id]
        var customLabel by remember(targetApp.key.id) { mutableStateOf(existing?.customLabel ?: targetApp.label) }
        var selectedPack by remember(targetApp.key.id) { mutableStateOf(existing?.customIconPackPackage) }

        AlertDialog(
            onDismissRequest = { customizingApp = null },
            title = { Text("Customize App") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = { Text("Custom Label") },
                        singleLine = true,
                    )
                    Text("Icon Source", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedPack = null }
                            .padding(vertical = 6.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Use Global Pack")
                        if (selectedPack == null) Text("Selected", color = glass.accentColor)
                    }
                    state.installedIconPacks.forEach { pack ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedPack = pack.packageName }
                                .padding(vertical = 6.dp, horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(pack.label)
                            if (selectedPack == pack.packageName) Text("Selected", color = glass.accentColor)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetAppOverride(targetApp.key.id, customLabel, selectedPack)
                        customizingApp = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onSetAppOverride(targetApp.key.id, null, null)
                        customizingApp = null
                    },
                ) { Text("Reset") }
            },
        )
    }

    // Create Custom Category Dialog
    if (showNewCategoryDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("New Custom Category") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateCustomCategory(newName)
                        showNewCategoryDialog = false
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) { Text("Cancel") }
            },
        )
    }

    // Hidden Apps Vault PIN Prompt
    if (showPinPromptForHidden) {
        var pinDraft by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPinPromptForHidden = false },
            title = { Text("Unlock Hidden Vault") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = {
                            if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                                pinDraft = it
                                pinError = false
                            }
                        },
                        label = { Text("Enter Hidden Apps PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                    if (pinError) {
                        Text("Incorrect PIN", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (onUnlockHiddenWithPin(pinDraft)) {
                            showPinPromptForHidden = false
                            selectedFilter = DrawerCategoryFilter.HiddenVault
                        } else {
                            pinError = true
                        }
                    },
                ) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { showPinPromptForHidden = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun DrawerCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val glass = LocalGlassConfig.current
    GlassCard(
        cornerRadius = 18.dp,
        elevated = selected,
        borderWidth = if (selected) 1.4.dp else 0.8.dp,
        onClick = onClick,
        accessibilityLabel = "$label category",
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) glass.accentColor else glass.contentPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun AlphabetScrollerRail(
    alphabet: List<Char>,
    activeLetter: Char?,
    onLetterSelected: (Char) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    var railHeightPx by remember { mutableIntStateOf(1) }

    Column(
        modifier = modifier
            .fillMaxHeight(0.92f)
            .width(22.dp)
            .clip(CircleShape)
            .background(glass.surfaceBaseColor.copy(alpha = 0.55f))
            .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
            .pointerInput(alphabet) {
                detectVerticalDragGestures(
                    onDragEnd = { onRelease() },
                    onDragCancel = { onRelease() },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val fraction = (change.position.y / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                        val idx = (fraction * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
                        onLetterSelected(alphabet[idx])
                    },
                )
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        alphabet.forEach { letter ->
            val isSelected = activeLetter == letter
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable {
                        onLetterSelected(letter)
                        onRelease()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter.toString(),
                    style = TextStyle(
                        fontSize = if (isSelected) 10.sp else 8.5.sp,
                        lineHeight = 9.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = if (isSelected) glass.accentColor else glass.contentSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
