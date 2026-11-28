package app.glassline.launcher.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.glassline.core.glass.GlassCard
import app.glassline.core.glass.GlassHapticKind
import app.glassline.core.glass.LocalGlassConfig
import app.glassline.core.glass.glassPressScale
import app.glassline.core.glass.performGlassHaptic
import app.glassline.core.model.AppEntry
import app.glassline.core.model.AppKey
import app.glassline.core.model.ThemePack
import app.glassline.launcher.system.QuickTogglesController
import app.glassline.launcher.system.WidgetHostController
import app.glassline.launcher.ui.LauncherUiState
import app.glassline.launcher.ui.components.AppIconTile
import app.glassline.launcher.ui.widgets.GlassWidgetCard

@Composable
fun AmbientPage(
    state: LauncherUiState,
    widgetEditMode: Boolean,
    widgetHostController: WidgetHostController,
    quickToggles: QuickTogglesController,
    onLaunchApp: (AppKey) -> Unit,
    onToggleFocusMode: () -> Unit,
    onRemoveWidget: (String) -> Unit,
    onResizeWidget: (String, Int) -> Unit,
    onUpdateQuickNote: (String, String) -> Unit,
    onOpenSearch: () -> Unit,
    onCalendarPermissionGranted: () -> Unit,
    onSelectMoodTheme: (ThemePack, Float) -> Unit,
    onLongPressFreeSpace: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    val view = LocalView.current
    val settings = state.settings
    var showMoodPicker by remember { mutableStateOf(false) }

    val recentAndSuggested by remember(state.allApps, settings.recentAppKeys) {
        derivedStateOf {
            val byId = state.allApps.associateBy { it.key.id }
            val recents = settings.recentAppKeys.mapNotNull { byId[it] }.filterNot { it.isHidden }
            val suggested = state.allApps.filterNot { it.isHidden || it in recents }.take(8 - recents.size)
            (recents + suggested).take(8)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Quick Toggles Row (Wi-Fi, Bluetooth, Flashlight, Focus Mode)
        item(key = "quick_toggles") {
            GlassCard(
                cornerRadius = 24.dp,
                elevated = true,
                accessibilityLabel = "Quick Toggles",
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    QuickToggleChip(
                        icon = Icons.Rounded.Wifi,
                        label = "Wi-Fi",
                        active = state.togglesState.wifiEnabled,
                        onClick = {
                            view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                            quickToggles.toggleOrOpenWifi()
                        },
                    )
                    QuickToggleChip(
                        icon = Icons.Rounded.Bluetooth,
                        label = "Bluetooth",
                        active = state.togglesState.bluetoothEnabled,
                        onClick = {
                            view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                            quickToggles.openBluetoothSettings()
                        },
                    )
                    QuickToggleChip(
                        icon = Icons.Rounded.FlashlightOn,
                        label = "Torch",
                        active = state.togglesState.flashlightOn,
                        onClick = {
                            view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                            quickToggles.toggleFlashlight()
                        },
                    )
                    QuickToggleChip(
                        icon = Icons.Rounded.DoNotDisturbOn,
                        label = "Focus",
                        active = settings.focusModeEnabled,
                        onClick = {
                            view.performGlassHaptic(GlassHapticKind.CONFIRM, glass.hapticsEnabled)
                            onToggleFocusMode()
                        },
                    )
                }
            }
        }

        // Recent & Suggested Apps Strip
        if (recentAndSuggested.isNotEmpty()) {
            item(key = "recent_suggested") {
                GlassCard(
                    cornerRadius = 24.dp,
                    elevated = false,
                    accessibilityLabel = "Recent and Suggested Apps",
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                    ) {
                        Text(
                            text = "Recent & Suggested",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.contentSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(recentAndSuggested, key = { it.key.id }) { app: AppEntry ->
                                val badge = if (settings.showNotificationBadges) {
                                    state.notificationCounts[app.key.packageName] ?: 0
                                } else {
                                    0
                                }
                                val dimmed = settings.focusModeEnabled &&
                                    app.key.id in settings.distractingAppKeys
                                val interactionSource = remember { MutableInteractionSource() }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(56.dp)
                                        .glassPressScale(interactionSource, 0.90f, glass.reducedMotion)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null,
                                        ) {
                                            view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                                            onLaunchApp(app.key)
                                        }
                                        .padding(vertical = 4.dp),
                                ) {
                                    AppIconTile(
                                        packageName = app.key.packageName,
                                        className = app.key.className,
                                        label = app.label,
                                        iconPackPackage = settings.appOverrides[app.key.id]?.customIconPackPackage
                                            ?: settings.iconPackPackage,
                                        maskShape = settings.iconMaskShape,
                                        size = 44.dp,
                                        badgeCount = badge,
                                        dimmedForFocus = dimmed,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.contentPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Resizable Glass Widgets
        if (settings.homeLayout.widgetPageWidgets.isEmpty()) {
            item(key = "empty_widgets") {
                GlassCard(
                    cornerRadius = 24.dp,
                    elevated = false,
                    accessibilityLabel = "No widgets added",
                ) {
                    Text(
                        text = "No widgets on Ambient Page yet. Tap + in the top bar to add a Glass or system widget.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.contentSecondary,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(settings.homeLayout.widgetPageWidgets, key = { it.id }) { widget ->
                GlassWidgetCard(
                    widget = widget,
                    editMode = widgetEditMode,
                    upcomingEvents = state.upcomingEvents,
                    widgetHostController = widgetHostController,
                    onRemove = { onRemoveWidget(widget.id) },
                    onResize = { delta -> onResizeWidget(widget.id, delta) },
                    onUpdateNote = { onUpdateQuickNote(widget.id, it) },
                    onOpenSearch = onOpenSearch,
                    onLongPressClock = {
                        view.performGlassHaptic(GlassHapticKind.LONG_PRESS, glass.hapticsEnabled)
                        showMoodPicker = true
                    },
                    onCalendarPermissionGranted = onCalendarPermissionGranted,
                )
            }
        }

        // Free-space area below widgets so long-pressing empty space opens Customize Home
        item(key = "ambient_free_space") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .pointerInput(glass.hapticsEnabled) {
                        detectTapGestures(
                            onLongPress = {
                                view.performGlassHaptic(GlassHapticKind.LONG_PRESS, glass.hapticsEnabled)
                                onLongPressFreeSpace()
                            },
                        )
                    },
            )
        }
    }

    if (showMoodPicker) {
        MoodThemePickerDialog(
            onDismiss = { showMoodPicker = false },
            onSelectMood = { pack, intensity ->
                onSelectMoodTheme(pack, intensity)
                showMoodPicker = false
            },
        )
    }
}

@Composable
private fun QuickToggleChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val glass = LocalGlassConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .glassPressScale(interactionSource, 0.90f, glass.reducedMotion)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) glass.accentColor else glass.contentSecondary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) glass.accentColor else glass.contentSecondary,
        )
    }
}

@Composable
private fun MoodThemePickerDialog(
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
        title = { Text("Mood Theme Picker") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Secret clock gesture unlocked! Pick a mood to transform Glassline:",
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
