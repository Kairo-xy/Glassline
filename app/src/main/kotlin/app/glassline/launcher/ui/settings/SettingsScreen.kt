package app.glassline.launcher.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.glassline.core.glass.GlassCard
import app.glassline.core.glass.LocalGlassConfig
import app.glassline.core.glass.toComposeShape
import app.glassline.core.model.AppEntry
import app.glassline.core.model.GestureAction
import app.glassline.core.model.GestureBinding
import app.glassline.core.model.GlassThemeMode
import app.glassline.core.model.IconMaskShape
import app.glassline.core.model.ThemePack
import app.glassline.launcher.system.SystemActionController
import app.glassline.launcher.ui.LauncherUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: LauncherUiState,
    systemActions: SystemActionController,
    onClose: () -> Unit,
    onOpenQrPairing: () -> Unit,
    onThemeModeChange: (GlassThemeMode) -> Unit,
    onThemePackChange: (ThemePack) -> Unit,
    onGlassIntensityPreview: (Float) -> Unit,
    onGlassIntensityCommit: () -> Unit,
    onRefractionChange: (Boolean) -> Unit,
    onGrainPreview: (Float) -> Unit,
    onGrainCommit: () -> Unit,
    onWallpaperTintChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onGyroParallaxChange: (Boolean) -> Unit,
    onShakeToShuffleChange: (Boolean) -> Unit,
    onFocusModeToggle: () -> Unit,
    onIconMaskChange: (IconMaskShape) -> Unit,
    onIconPackChange: (String?) -> Unit,
    onGridSizeChange: (Int, Int) -> Unit,
    onShowDockChange: (Boolean) -> Unit,
    onShowDockCategoryRowChange: (Boolean) -> Unit,
    onShowLabelsChange: (Boolean) -> Unit,
    onShowDrawerCategoriesChange: (Boolean) -> Unit,
    onShowNotificationBadgesChange: (Boolean) -> Unit,
    onSetHiddenAppsPin: (String?) -> Unit,
    onGestureBindingChange: (slot: String, GestureBinding) -> Unit,
    onUnhideApp: (String) -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: suspend (String) -> Result<*>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glass = LocalGlassConfig.current
    val settings = state.settings
    val scope = rememberCoroutineScope()

    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreText by remember { mutableStateOf("") }
    var restoreError by remember { mutableStateOf<String?>(null) }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var gestureAppPickerSlot by remember { mutableStateOf<String?>(null) }

    val statusPadding = WindowInsets.statusBars.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(glass.scrimColor)
            .padding(
                top = statusPadding.calculateTopPadding() + 8.dp,
                bottom = navPadding.calculateBottomPadding() + 8.dp,
            ),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassCard(cornerRadius = 18.dp) {
                    IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = glass.contentPrimary,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Glassline Studio",
                    style = MaterialTheme.typography.headlineSmall,
                    color = glass.contentPrimary,
                )
            }

            GlassCard(
                cornerRadius = 18.dp,
                elevated = true,
                onClick = onOpenQrPairing,
                accessibilityLabel = "Open encrypted QR pairing",
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = glass.accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Pair",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentPrimary,
                    )
                }
            }
        }

        // Live Interactive Glass Preview Card
        LiveGlassPreviewCard(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Theme Packs Carousel + Liquid Glass Intensity
            item {
                SettingsSectionCard(title = "Theme Packs & Liquid Glass") {
                    Text(
                        text = "One-Tap Theme Packs",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ThemePack.entries, key = { it.name }) { pack ->
                            ThemePackPreviewCard(
                                pack = pack,
                                selected = settings.themePack == pack,
                                onClick = { onThemePackChange(pack) },
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Light / Dark Mode",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GlassThemeMode.entries.forEach { mode ->
                            ChoiceGlassPill(
                                label = mode.displayName,
                                selected = settings.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    SettingsToggleRow(
                        title = "Wallpaper-Sampled Tint",
                        subtitle = "Tint glass dynamically from active system wallpaper",
                        checked = settings.wallpaperTintEnabled,
                        onCheckedChange = onWallpaperTintChange,
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Glass Intensity (${(settings.glassIntensity * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentPrimary,
                    )
                    Slider(
                        value = settings.glassIntensity,
                        onValueChange = onGlassIntensityPreview,
                        onValueChangeFinished = onGlassIntensityCommit,
                        valueRange = 0.15f..1.0f,
                    )

                    Text(
                        text = "Film Grain Texture (${(settings.grainOpacity * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentPrimary,
                    )
                    Slider(
                        value = settings.grainOpacity,
                        onValueChange = onGrainPreview,
                        onValueChangeFinished = onGrainCommit,
                        valueRange = 0.0f..0.14f,
                    )

                    SettingsToggleRow(
                        title = "AGSL Refraction & Ripple",
                        subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            "Hardware RuntimeShader active (Android 13+)"
                        } else {
                            "Specular rim & caustic fallback active (Android 8–12)"
                        },
                        checked = settings.refractionEnabled,
                        onCheckedChange = onRefractionChange,
                    )
                }
            }

            // Physics, Focus & Accessibility
            item {
                SettingsSectionCard(title = "Physics, Focus & Accessibility") {
                    SettingsToggleRow(
                        title = "Focus Mode",
                        subtitle = "Dim distracting apps and keep a calm workspace",
                        checked = settings.focusModeEnabled,
                        onCheckedChange = { onFocusModeToggle() },
                    )
                    SettingsToggleRow(
                        title = "Gyroscope Icon Parallax",
                        subtitle = "Icons drift gently as you tilt the phone",
                        checked = settings.gyroParallaxEnabled,
                        onCheckedChange = onGyroParallaxChange,
                    )
                    SettingsToggleRow(
                        title = "Shake to Shuffle Layout",
                        subtitle = "Shake on home screen to shuffle icons (undoable)",
                        checked = settings.shakeToShuffleEnabled,
                        onCheckedChange = onShakeToShuffleChange,
                    )
                    SettingsToggleRow(
                        title = "Tactile Haptics",
                        subtitle = "Spring squish & gesture haptics",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onHapticsChange,
                    )
                    SettingsToggleRow(
                        title = "Reduced Motion (Accessibility)",
                        subtitle = "Minimize spring motion, parallax, and touch ripples",
                        checked = settings.reducedMotion,
                        onCheckedChange = onReducedMotionChange,
                    )
                }
            }

            // Icons, Dock & Badges
            item {
                SettingsSectionCard(title = "Icons, Dock & Badges") {
                    Text(
                        text = "Adaptive Icon Mask",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconMaskShape.entries.forEach { mask ->
                            ChoiceGlassPill(
                                label = mask.displayName,
                                selected = settings.iconMaskShape == mask,
                                onClick = { onIconMaskChange(mask) },
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Icon Pack",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ChoiceGlassPill(
                            label = "Default Icons",
                            selected = settings.iconPackPackage == null,
                            onClick = { onIconPackChange(null) },
                        )
                        state.installedIconPacks.forEach { pack ->
                            ChoiceGlassPill(
                                label = pack.label,
                                selected = settings.iconPackPackage == pack.packageName,
                                onClick = { onIconPackChange(pack.packageName) },
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Home Grid Density",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.contentSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4 to 5, 4 to 6, 5 to 5, 5 to 6).forEach { (cols, rows) ->
                            ChoiceGlassPill(
                                label = "${cols}×${rows}",
                                selected = settings.gridColumns == cols && settings.gridRows == rows,
                                onClick = { onGridSizeChange(cols, rows) },
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Show Quick Access Dock",
                        subtitle = "Swipeable multi-page bottom dock & search bar",
                        checked = settings.showDock,
                        onCheckedChange = onShowDockChange,
                    )
                    SettingsToggleRow(
                        title = "Dock Category Shortcut Row",
                        subtitle = "Quick category chips above bottom search pill",
                        checked = settings.showDockCategoryRow,
                        onCheckedChange = onShowDockCategoryRowChange,
                    )
                    SettingsToggleRow(
                        title = "Notification Badges",
                        subtitle = "Show active notification counts on app icons",
                        checked = settings.showNotificationBadges,
                        onCheckedChange = onShowNotificationBadgesChange,
                    )
                    OutlinedButton(
                        onClick = { systemActions.openNotificationListenerSettings() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Configure Notification Access")
                    }
                    Spacer(Modifier.height(6.dp))
                    SettingsToggleRow(
                        title = "Show Home Labels",
                        subtitle = "Display app titles under home grid icons",
                        checked = settings.showHomeLabels,
                        onCheckedChange = onShowLabelsChange,
                    )
                    SettingsToggleRow(
                        title = "Auto-Categorized Drawer",
                        subtitle = "Smart category chips above app drawer",
                        checked = settings.showDrawerCategories,
                        onCheckedChange = onShowDrawerCategoriesChange,
                    )
                }
            }

            // Gestures & Per-Gesture App/Action Assignment
            item {
                SettingsSectionCard(title = "Gestures & System") {
                    val doubleTap = settings.bindingFor("double_tap", settings.doubleTapGesture)
                    val swipeDown = settings.bindingFor("swipe_down", settings.swipeDownGesture)
                    val swipeUp = settings.bindingFor("swipe_up", settings.swipeUpGesture)
                    val twoFinger = settings.bindingFor("two_finger_tap", settings.twoFingerTapGesture)

                    GesturePickerRow(
                        label = "Double-Tap Home",
                        binding = doubleTap,
                        allApps = state.allApps,
                        onSelect = { action ->
                            if (action == GestureAction.LAUNCH_APP) {
                                gestureAppPickerSlot = "double_tap"
                            } else {
                                onGestureBindingChange("double_tap", GestureBinding(action))
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    GesturePickerRow(
                        label = "Swipe Down",
                        binding = swipeDown,
                        allApps = state.allApps,
                        onSelect = { action ->
                            if (action == GestureAction.LAUNCH_APP) {
                                gestureAppPickerSlot = "swipe_down"
                            } else {
                                onGestureBindingChange("swipe_down", GestureBinding(action))
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    GesturePickerRow(
                        label = "Swipe Up",
                        binding = swipeUp,
                        allApps = state.allApps,
                        onSelect = { action ->
                            if (action == GestureAction.LAUNCH_APP) {
                                gestureAppPickerSlot = "swipe_up"
                            } else {
                                onGestureBindingChange("swipe_up", GestureBinding(action))
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    GesturePickerRow(
                        label = "Two-Finger Tap",
                        binding = twoFinger,
                        allApps = state.allApps,
                        onSelect = { action ->
                            if (action == GestureAction.LAUNCH_APP) {
                                gestureAppPickerSlot = "two_finger_tap"
                            } else {
                                onGestureBindingChange("two_finger_tap", GestureBinding(action))
                            }
                        },
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { systemActions.openAccessibilitySettings() },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gesture Service")
                        }
                        OutlinedButton(
                            onClick = onRequestDeviceAdmin,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Device Admin Lock")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { systemActions.openWallpaperPicker() },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Wallpaper")
                        }
                        OutlinedButton(
                            onClick = { systemActions.openDefaultLauncherChooser() },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Default Home")
                        }
                    }
                }
            }

            // Hidden Apps & Optional Lock
            item {
                val hiddenApps = state.allApps.filter { it.isHidden }
                SettingsSectionCard(title = "Hidden Apps & Privacy (${hiddenApps.size})") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Hidden Vault PIN Lock", style = MaterialTheme.typography.bodyMedium, color = glass.contentPrimary)
                            Text(
                                text = if (settings.hiddenAppsLockEnabled) "PIN protection enabled" else "Require PIN to open hidden apps",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.contentSecondary,
                            )
                        }
                        if (settings.hiddenAppsLockEnabled) {
                            TextButton(onClick = { onSetHiddenAppsPin(null) }) { Text("Remove PIN") }
                        } else {
                            TextButton(onClick = { showPinSetupDialog = true }) { Text("Set PIN") }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    if (hiddenApps.isEmpty()) {
                        Text(
                            text = "No hidden apps. Long-press any app in the drawer to hide it.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.contentSecondary,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            hiddenApps.forEach { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(app.label, color = glass.contentPrimary)
                                    TextButton(onClick = { onUnhideApp(app.key.id) }) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Unhide")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Backup, Restore & QR Pairing
            item {
                SettingsSectionCard(title = "Pairing & Local Backups") {
                    Button(
                        onClick = onOpenQrPairing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Encrypted QR Device Pairing")
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val json = onExportBackup()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Glassline Backup", json))
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(share, "Export Glassline Backup").apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    }
                                    onShowMessage("Copied & ready to share JSON backup")
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                restoreError = null
                                restoreText = ""
                                showRestoreDialog = true
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        var pinDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text("Set Hidden Vault PIN") },
            text = {
                OutlinedTextField(
                    value = pinDraft,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinDraft = it },
                    label = { Text("4–6 Digit PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = pinDraft.length >= 4,
                    onClick = {
                        onSetHiddenAppsPin(pinDraft)
                        showPinSetupDialog = false
                    },
                ) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") }
            },
        )
    }

    gestureAppPickerSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { gestureAppPickerSlot = null },
            title = { Text("Assign App to Gesture") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(state.allApps.filterNot { it.isHidden }, key = { it.key.id }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onGestureBindingChange(
                                        slot,
                                        GestureBinding(GestureAction.LAUNCH_APP, app.key.id),
                                    )
                                    gestureAppPickerSlot = null
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Text(app.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { gestureAppPickerSlot = null }) { Text("Cancel") }
            },
        )
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore Glassline Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = restoreText,
                        onValueChange = { restoreText = it },
                        label = { Text("Paste JSON Backup") },
                        maxLines = 6,
                    )
                    restoreError?.let { err ->
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            onImportBackup(restoreText)
                                .onSuccess { showRestoreDialog = false }
                                .onFailure { restoreError = it.message ?: "Invalid backup JSON" }
                        }
                    },
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun LiveGlassPreviewCard(
    state: LauncherUiState,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    val backdropBrush = Brush.linearGradient(
        colors = listOf(
            glass.effectivePrimary,
            glass.effectiveTertiary,
            glass.effectiveSecondary,
        ),
    )

    Box(
        modifier = modifier
            .height(126.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(backdropBrush)
            .border(1.dp, glass.specularTopLeft.copy(alpha = 0.4f), RoundedCornerShape(26.dp))
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 20.dp,
            elevated = true,
            accessibilityLabel = "Live glass preview",
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                ) {
                    Text(
                        text = "${state.settings.themePack.displayName} • Live Preview",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.contentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${state.settings.iconMaskShape.displayName} • ${(state.settings.glassIntensity * 100).toInt()}% frost",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.contentSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SwatchDot(glass.effectivePrimary)
                        SwatchDot(glass.effectiveSecondary)
                        SwatchDot(glass.effectiveTertiary)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(state.settings.iconMaskShape.toComposeShape())
                        .background(glass.accentColor.copy(alpha = 0.90f))
                        .border(1.dp, Color.White.copy(alpha = 0.6f), state.settings.iconMaskShape.toComposeShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "GL",
                        fontWeight = FontWeight.Bold,
                        color = glass.onAccentColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePackPreviewCard(
    pack: ThemePack,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val glass = LocalGlassConfig.current
    val gradient = Brush.linearGradient(
        listOf(Color(pack.primaryArgb), Color(pack.secondaryArgb), Color(pack.tertiaryArgb)),
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) glass.accentColor else glass.specularBottomRight,
                shape = RoundedCornerShape(18.dp),
            )
            .padding(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 70.dp, height = 42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(gradient),
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = pack.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) glass.accentColor else glass.contentPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SwatchDot(color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
    )
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val glass = LocalGlassConfig.current
    GlassCard(cornerRadius = 24.dp, elevated = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = glass.accentColor,
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val glass = LocalGlassConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = glass.contentPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = glass.contentSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ChoiceGlassPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val glass = LocalGlassConfig.current
    GlassCard(
        cornerRadius = 16.dp,
        elevated = selected,
        borderWidth = if (selected) 1.5.dp else 0.8.dp,
        onClick = onClick,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) glass.accentColor else glass.contentPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun GesturePickerRow(
    label: String,
    binding: GestureBinding,
    allApps: List<AppEntry>,
    onSelect: (GestureAction) -> Unit,
) {
    val glass = LocalGlassConfig.current
    val assignedAppLabel = remember(binding.targetAppKeyId, allApps) {
        binding.targetAppKeyId?.let { id -> allApps.find { it.key.id == id }?.label }
    }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = glass.contentPrimary)
            if (binding.action == GestureAction.LAUNCH_APP && assignedAppLabel != null) {
                Text(
                    text = assignedAppLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.accentColor,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GestureAction.entries.forEach { action ->
                ChoiceGlassPill(
                    label = action.displayName,
                    selected = binding.action == action,
                    onClick = { onSelect(action) },
                )
            }
        }
    }
}
