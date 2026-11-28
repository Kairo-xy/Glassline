package app.glassline.launcher.ui.widgets

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import app.glassline.core.glass.GlassCard
import app.glassline.core.glass.LocalGlassConfig
import app.glassline.core.model.GlassWidgetKind
import app.glassline.core.model.HomeItem
import app.glassline.core.model.SearchResult
import app.glassline.launcher.system.WidgetHostController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GlassWidgetCard(
    widget: HomeItem.GlassWidgetItem,
    editMode: Boolean,
    upcomingEvents: List<SearchResult.CalendarEventResult>,
    widgetHostController: WidgetHostController,
    onRemove: () -> Unit,
    onResize: (deltaRows: Int) -> Unit,
    onUpdateNote: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onLongPressClock: () -> Unit,
    onCalendarPermissionGranted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassConfig.current
    val extraRows = (widget.spanRows - widget.kind.defaultSpanRows).coerceAtLeast(0)
    val minHeight = when {
        widget.kind == GlassWidgetKind.ANDROID_APP_WIDGET -> (widget.spanRows.coerceIn(1, 4) * 76).dp
        extraRows > 0 -> (96 + extraRows * 56).dp
        else -> 0.dp
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .then(if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier),
        cornerRadius = 24.dp,
        elevated = true,
        accessibilityLabel = widget.kind.displayName,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            when (widget.kind) {
                GlassWidgetKind.CLOCK -> ClockWidgetContent(onLongPress = onLongPressClock)
                GlassWidgetKind.WEATHER -> WeatherHorizonWidgetContent()
                GlassWidgetKind.BATTERY_RINGS -> BatteryAndStorageRingsContent()
                GlassWidgetKind.QUICK_NOTES -> QuickNoteWidgetContent(
                    noteText = widget.noteText,
                    onSave = onUpdateNote,
                )
                GlassWidgetKind.CALENDAR_UPCOMING -> CalendarUpcomingWidgetContent(
                    events = upcomingEvents,
                    onPermissionGranted = onCalendarPermissionGranted,
                )
                GlassWidgetKind.MEDIA_CARD -> MediaGlanceWidgetContent(onOpenSearch = onOpenSearch)
                GlassWidgetKind.ANDROID_APP_WIDGET -> AndroidAppWidgetContent(
                    widgetId = widget.androidWidgetId,
                    widgetHostController = widgetHostController,
                )
            }

            if (editMode) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onResize(-1) }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Shrink widget",
                            tint = glass.contentPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(onClick = { onResize(1) }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Expand widget",
                            tint = glass.contentPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove widget",
                            tint = glass.contentPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClockWidgetContent(onLongPress: () -> Unit) {
    val glass = LocalGlassConfig.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val zoned = remember(nowMillis) {
        Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
    }
    val timeText = remember(zoned.minute, zoned.hour) {
        zoned.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
    }
    val dateText = remember(zoned.dayOfYear) {
        zoned.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPress,
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraLight,
                ),
                color = glass.contentPrimary,
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.bodyMedium,
                color = glass.contentSecondary,
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = glass.themePack.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = glass.accentColor,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Hold clock for moods",
                style = MaterialTheme.typography.labelSmall,
                color = glass.contentSecondary,
            )
        }
    }
}

@Composable
private fun WeatherHorizonWidgetContent() {
    val glass = LocalGlassConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.WbSunny,
                contentDescription = null,
                tint = glass.accentColor,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Ambient Horizon",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.contentPrimary,
                )
                Text(
                    text = "Clear • Calm Breeze",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.contentSecondary,
                )
            }
        }
        Text(
            text = "22°",
            fontSize = 26.sp,
            fontWeight = FontWeight.Light,
            color = glass.contentPrimary,
        )
    }
}

@Composable
private fun BatteryAndStorageRingsContent() {
    val context = LocalContext.current
    val glass = LocalGlassConfig.current
    var stats by remember { mutableStateOf(SystemStats()) }

    LaunchedEffect(context) {
        while (true) {
            stats = withContext(Dispatchers.IO) { readSystemStats(context) }
            delay(30_000L)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RingGauge(
            fraction = stats.batteryPct / 100f,
            centerText = "${stats.batteryPct}%",
            label = if (stats.isCharging) "Charging" else "Battery",
            ringColor = glass.accentColor,
            trackColor = glass.contentSecondary.copy(alpha = 0.22f),
            textColor = glass.contentPrimary,
            subColor = glass.contentSecondary,
        )
        RingGauge(
            fraction = stats.storageUsedFraction,
            centerText = "${stats.freeStorageGb}G",
            label = "Free Disk",
            ringColor = glass.effectiveSecondary,
            trackColor = glass.contentSecondary.copy(alpha = 0.22f),
            textColor = glass.contentPrimary,
            subColor = glass.contentSecondary,
        )
        RingGauge(
            fraction = stats.ramUsedFraction,
            centerText = "${stats.freeRamGb}G",
            label = "Free RAM",
            ringColor = glass.effectivePrimary,
            trackColor = glass.contentSecondary.copy(alpha = 0.22f),
            textColor = glass.contentPrimary,
            subColor = glass.contentSecondary,
        )
    }
}

@Composable
private fun RingGauge(
    fraction: Float,
    centerText: String,
    label: String,
    ringColor: Color,
    trackColor: Color,
    textColor: Color,
    subColor: Color,
) {
    val glass = LocalGlassConfig.current
    val animatedSweep by animateFloatAsState(
        targetValue = fraction.coerceIn(0.03f, 1f) * 360f,
        animationSpec = app.glassline.core.glass.GlassSprings.morph(glass.reducedMotion),
        label = "ringSweep",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(54.dp)) {
                val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke,
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    style = stroke,
                )
            }
            Text(
                text = centerText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = subColor)
    }
}

@Composable
private fun QuickNoteWidgetContent(
    noteText: String,
    onSave: (String) -> Unit,
) {
    val glass = LocalGlassConfig.current
    var editing by remember { mutableStateOf(false) }
    var draft by remember(noteText) { mutableStateOf(noteText) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { editing = true }
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = null,
                tint = glass.accentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Quick Note",
                style = MaterialTheme.typography.labelMedium,
                color = glass.contentSecondary,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = noteText.ifBlank { "Tap to jot a quick note..." },
            style = MaterialTheme.typography.bodyMedium,
            color = glass.contentPrimary,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Quick Note") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Note") },
                    maxLines = 5,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSave(draft)
                        editing = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CalendarUpcomingWidgetContent(
    events: List<SearchResult.CalendarEventResult>,
    onPermissionGranted: () -> Unit,
) {
    val context = LocalContext.current
    val glass = LocalGlassConfig.current

    var hasCalPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val calPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCalPerm = granted
        if (granted) onPermissionGranted()
    }

    var nextAlarmText by remember { mutableStateOf("No alarm set") }
    LaunchedEffect(context) {
        while (true) {
            nextAlarmText = withContext(Dispatchers.IO) {
                runCatching {
                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                    val next = alarmManager?.nextAlarmClock
                    if (next != null) {
                        val zdt = Instant.ofEpochMilli(next.triggerTime).atZone(ZoneId.systemDefault())
                        zdt.format(DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault()))
                    } else {
                        "No alarm set"
                    }
                }.getOrDefault("No alarm set")
            }
            delay(60_000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = glass.accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Agenda & Alarm",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.contentSecondary,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = glass.contentSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = nextAlarmText,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.contentPrimary,
                )
            }
        }

        if (!hasCalPerm) {
            TextButton(
                onClick = { calPermLauncher.launch(Manifest.permission.READ_CALENDAR) },
            ) {
                Text("Grant Calendar Access to Show Events")
            }
        } else if (events.isEmpty()) {
            Text(
                text = "Clear schedule for the next 14 days",
                style = MaterialTheme.typography.bodyMedium,
                color = glass.contentSecondary,
            )
        } else {
            events.take(3).forEach { ev ->
                val whenStr = remember(ev.startEpochMs) {
                    Instant.ofEpochMilli(ev.startEpochMs)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault()))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = ev.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.contentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Text(
                        text = whenStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaGlanceWidgetContent(onOpenSearch: () -> Unit) {
    val glass = LocalGlassConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSearch)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = glass.accentColor,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "Quick Media & Search",
                style = MaterialTheme.typography.titleMedium,
                color = glass.contentPrimary,
            )
            Text(
                text = "Tap to launch music or unified search",
                style = MaterialTheme.typography.labelSmall,
                color = glass.contentSecondary,
            )
        }
    }
}

@Composable
private fun AndroidAppWidgetContent(
    widgetId: Int?,
    widgetHostController: WidgetHostController,
) {
    val glass = LocalGlassConfig.current
    if (widgetId == null) {
        Text(
            text = "Widget unavailable",
            color = glass.contentSecondary,
            modifier = Modifier.padding(16.dp),
        )
        return
    }
    AndroidView(
        factory = { ctx ->
            widgetHostController.createHostView(widgetId)?.apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
            } ?: android.widget.TextView(ctx).apply {
                text = "System widget could not be loaded"
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
    )
}

private data class SystemStats(
    val batteryPct: Int = 0,
    val isCharging: Boolean = false,
    val freeRamGb: String = "--",
    val ramUsedFraction: Float = 0.02f,
    val freeStorageGb: String = "--",
    val storageUsedFraction: Float = 0.02f,
)

private fun readSystemStats(context: Context): SystemStats {
    val (pct, charging) = runCatching {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val capacity = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 0
        capacity to (bm?.isCharging ?: false)
    }.getOrDefault(0 to false)

    val (freeRam, ramUsed) = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        if (am != null) {
            am.getMemoryInfo(memInfo)
            val free = String.format(Locale.US, "%.1f", memInfo.availMem / (1024.0 * 1024.0 * 1024.0))
            val used = if (memInfo.totalMem > 0) {
                1f - (memInfo.availMem.toFloat() / memInfo.totalMem.toFloat())
            } else {
                0.5f
            }
            free to used
        } else {
            "--" to 0.02f
        }
    }.getOrDefault("--" to 0.02f)

    val (freeStorage, storageUsed) = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.totalBytes.coerceAtLeast(1L)
        val freeBytes = stat.availableBytes
        val free = String.format(Locale.US, "%.0f", freeBytes / (1024.0 * 1024.0 * 1024.0))
        val used = 1f - (freeBytes.toFloat() / totalBytes.toFloat())
        free to used
    }.getOrDefault("--" to 0.02f)

    return SystemStats(
        batteryPct = pct,
        isCharging = charging,
        freeRamGb = freeRam,
        ramUsedFraction = ramUsed,
        freeStorageGb = freeStorage,
        storageUsedFraction = storageUsed,
    )
}
