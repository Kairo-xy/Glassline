package app.glassline.launcher.ui.search

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.glassline.core.glass.GlassCard
import app.glassline.core.glass.GlassHapticKind
import app.glassline.core.glass.LocalGlassConfig
import app.glassline.core.glass.performGlassHaptic
import app.glassline.core.model.AppKey
import app.glassline.core.model.SearchResult
import app.glassline.launcher.system.QuickTogglesController
import app.glassline.launcher.system.SystemActionController
import app.glassline.launcher.ui.LauncherOverlay
import app.glassline.launcher.ui.LauncherUiState
import app.glassline.launcher.ui.components.AppIconTile
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun UnifiedSearchOverlay(
    state: LauncherUiState,
    quickToggles: QuickTogglesController,
    systemActions: SystemActionController,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onLaunchApp: (AppKey) -> Unit,
    onToggleFocusMode: () -> Unit,
    onOpenOverlay: (LauncherOverlay) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalGlassConfig.current
    val focusRequester = remember { FocusRequester() }
    var secretTapCount by remember { mutableIntStateOf(0) }

    var hasContactsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasCalendarPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasContactsPerm = granted
        if (granted && state.searchQuery.isNotBlank()) {
            onQueryChange(state.searchQuery)
        }
    }
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCalendarPerm = granted
        if (granted && state.searchQuery.isNotBlank()) {
            onQueryChange(state.searchQuery)
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val statusPadding = WindowInsets.statusBars.asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        view.performGlassHaptic(GlassHapticKind.CONFIRM, glass.hapticsEnabled)
        onShowMessage("Copied $text")
    }

    fun openCalendarEvent(eventId: Long) {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { onShowMessage("No calendar app available to open this event") }
    }

    fun openContact(lookupUri: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(lookupUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { onShowMessage("No contacts app available") }
    }

    fun launchTopResult() {
        val first = state.searchResults.firstOrNull() ?: return
        when (first) {
            is SearchResult.AppResult -> onLaunchApp(first.app.key)
            is SearchResult.MathResult -> copyToClipboard("Result", first.formattedResult)
            is SearchResult.UnitConversionResult -> copyToClipboard("Conversion", first.formattedOutput)
            is SearchResult.WebSearchResult -> systemActions.openWebSearch(first.query)
            is SearchResult.CalendarEventResult -> openCalendarEvent(first.eventId)
            is SearchResult.SettingShortcutResult -> {
                if (first.targetAction == "settings:pairing") {
                    onOpenOverlay(LauncherOverlay.PAIRING)
                } else {
                    onOpenOverlay(LauncherOverlay.SETTINGS)
                }
            }
            is SearchResult.ContactResult -> openContact(first.lookupUri)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.scrimColor)
            .padding(
                top = statusPadding.calculateTopPadding() + 8.dp,
                bottom = navPadding.calculateBottomPadding() + 8.dp,
            )
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Results list above the bottom ergonomic search bar
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                reverseLayout = true,
            ) {
                if (state.searchQuery.isBlank()) {
                    item {
                        GlassCard(cornerRadius = 24.dp, elevated = true) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Smart Unified Search",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.contentPrimary,
                                )
                                Text(
                                    text = "Search apps, contacts, calendar events, web, calculator like \"(18 * 4.5) + 12\", or units like \"10 km to mi\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.contentSecondary,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (!hasContactsPerm) {
                                        TextButton(
                                            onClick = {
                                                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                            },
                                        ) {
                                            Text("Allow Contacts")
                                        }
                                    }
                                    if (!hasCalendarPerm) {
                                        TextButton(
                                            onClick = {
                                                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                            },
                                        ) {
                                            Text("Allow Calendar")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(state.searchResults, key = { it.stableId }) { result ->
                        when (result) {
                            is SearchResult.MathResult -> {
                                GlassCard(
                                    cornerRadius = 22.dp,
                                    elevated = true,
                                    onClick = { copyToClipboard("Math", result.formattedResult) },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = glass.accentColor)
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text("= ${result.formattedResult}", style = MaterialTheme.typography.headlineSmall, color = glass.contentPrimary)
                                                Text(result.expression, style = MaterialTheme.typography.labelSmall, color = glass.contentSecondary)
                                            }
                                        }
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = glass.contentSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            is SearchResult.UnitConversionResult -> {
                                GlassCard(
                                    cornerRadius = 22.dp,
                                    elevated = true,
                                    onClick = { copyToClipboard("Conversion", result.formattedOutput) },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = glass.accentColor)
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(result.formattedOutput, style = MaterialTheme.typography.headlineSmall, color = glass.contentPrimary)
                                                Text("${result.categoryLabel} • ${result.query}", style = MaterialTheme.typography.labelSmall, color = glass.contentSecondary)
                                            }
                                        }
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = glass.contentSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            is SearchResult.AppResult -> {
                                val badge = if (state.settings.showNotificationBadges) {
                                    state.notificationCounts[result.app.key.packageName] ?: 0
                                } else {
                                    0
                                }
                                val overridePack = state.settings.appOverrides[result.app.key.id]?.customIconPackPackage
                                    ?: state.settings.iconPackPackage
                                GlassCard(
                                    cornerRadius = 20.dp,
                                    onClick = {
                                        view.performGlassHaptic(GlassHapticKind.BOUNCE, glass.hapticsEnabled)
                                        onLaunchApp(result.app.key)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AppIconTile(
                                            packageName = result.app.key.packageName,
                                            className = result.app.key.className,
                                            label = result.app.label,
                                            iconPackPackage = overridePack,
                                            maskShape = state.settings.iconMaskShape,
                                            size = 42.dp,
                                            badgeCount = badge,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(result.app.label, style = MaterialTheme.typography.titleMedium, color = glass.contentPrimary)
                                            Text(result.app.category.displayName, style = MaterialTheme.typography.labelSmall, color = glass.contentSecondary)
                                        }
                                    }
                                }
                            }

                            is SearchResult.CalendarEventResult -> {
                                val whenText = remember(result.startEpochMs) {
                                    Instant.ofEpochMilli(result.startEpochMs)
                                        .atZone(ZoneId.systemDefault())
                                        .format(DateTimeFormatter.ofPattern("EEE, MMM d • HH:mm", Locale.getDefault()))
                                }
                                GlassCard(
                                    cornerRadius = 20.dp,
                                    onClick = { openCalendarEvent(result.eventId) },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = glass.accentColor)
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(result.title, style = MaterialTheme.typography.titleMedium, color = glass.contentPrimary)
                                            Text(
                                                text = listOfNotNull(whenText, result.location).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = glass.contentSecondary,
                                            )
                                        }
                                    }
                                }
                            }

                            is SearchResult.ContactResult -> {
                                GlassCard(
                                    cornerRadius = 20.dp,
                                    onClick = { openContact(result.lookupUri) },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = glass.accentColor, modifier = Modifier.size(28.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(result.displayName, style = MaterialTheme.typography.titleMedium, color = glass.contentPrimary)
                                            Text(result.phoneNumber ?: "Contact", style = MaterialTheme.typography.labelSmall, color = glass.contentSecondary)
                                        }
                                    }
                                }
                            }

                            is SearchResult.SettingShortcutResult -> {
                                GlassCard(
                                    cornerRadius = 20.dp,
                                    onClick = {
                                        if (result.targetAction == "settings:pairing") {
                                            onOpenOverlay(LauncherOverlay.PAIRING)
                                        } else {
                                            onOpenOverlay(LauncherOverlay.SETTINGS)
                                        }
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = glass.accentColor)
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(result.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = glass.contentPrimary)
                                            Text(result.subtitle, style = MaterialTheme.typography.labelSmall, color = glass.contentSecondary)
                                        }
                                    }
                                }
                            }

                            is SearchResult.WebSearchResult -> {
                                GlassCard(
                                    cornerRadius = 20.dp,
                                    onClick = { systemActions.openWebSearch(result.query) },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Public, contentDescription = null, tint = glass.accentColor)
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text("Search Web for \"${result.query}\"", style = MaterialTheme.typography.titleMedium, color = glass.contentPrimary)
                                            Text("Opens default browser search", style = MaterialTheme.typography.labelSmall, color = glass.contentSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pinned Quick Actions Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.settings.pinnedSearchActions, key = { it }) { actionId ->
                    val (icon, label, handler) = when (actionId) {
                        "wifi" -> Triple(Icons.Rounded.Wifi, "Wi-Fi") { quickToggles.toggleOrOpenWifi() }
                        "bluetooth" -> Triple(Icons.Rounded.Bluetooth, "Bluetooth") { quickToggles.openBluetoothSettings() }
                        "flashlight" -> Triple(Icons.Rounded.FlashlightOn, "Torch") { quickToggles.toggleFlashlight(); Unit }
                        "focus" -> Triple(Icons.Rounded.DoNotDisturbOn, "Focus") { onToggleFocusMode() }
                        else -> Triple(Icons.Rounded.QrCode2, "QR Pair") { onOpenOverlay(LauncherOverlay.PAIRING) }
                    }
                    GlassCard(
                        cornerRadius = 16.dp,
                        elevated = false,
                        onClick = {
                            view.performGlassHaptic(GlassHapticKind.TAP, glass.hapticsEnabled)
                            handler()
                        },
                        accessibilityLabel = "$label quick action",
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(icon, contentDescription = null, tint = glass.accentColor, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.labelSmall, color = glass.contentPrimary)
                        }
                    }
                }
            }

            // Bottom Ergonomic Frosted Search Bar (5 taps on search icon opens hidden Glass Marble game!)
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(54.dp),
                cornerRadius = 27.dp,
                elevated = true,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            secretTapCount++
                            if (secretTapCount >= 5) {
                                secretTapCount = 0
                                view.performGlassHaptic(GlassHapticKind.CONFIRM, glass.hapticsEnabled)
                                onOpenOverlay(LauncherOverlay.MARBLE_GAME)
                            }
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = glass.accentColor,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.searchQuery.isEmpty()) {
                            Text(
                                text = "Search apps, calendar, web, math…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.contentSecondary,
                            )
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = glass.contentPrimary),
                            cursorBrush = SolidColor(glass.accentColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { launchTopResult() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Search",
                            tint = glass.contentSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
