package app.glassline.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class GlassWidgetKind(
    val displayName: String,
    val defaultSpanCols: Int,
    val defaultSpanRows: Int,
) {
    CLOCK("Glass Clock", 4, 2),
    WEATHER("Weather Horizon", 4, 1),
    CALENDAR_UPCOMING("Upcoming Calendar", 4, 2),
    MEDIA_CARD("Now Playing Glass", 4, 1),
    BATTERY_RINGS("Battery & Storage Rings", 4, 1),
    QUICK_NOTES("Quick Note", 2, 1),
    ANDROID_APP_WIDGET("System Widget", 4, 2),
}

@Serializable
data class FolderChild(
    val packageName: String,
    val className: String,
    val userSerial: Long = 0L,
)

@Serializable
sealed interface HomeItem {
    val id: String
    val page: Int
    val row: Int
    val col: Int

    @Serializable
    @SerialName("shortcut")
    data class AppShortcut(
        override val id: String,
        override val page: Int,
        override val row: Int,
        override val col: Int,
        val packageName: String,
        val className: String,
        val userSerial: Long = 0L,
        val customLabel: String? = null,
    ) : HomeItem

    @Serializable
    @SerialName("folder")
    data class FolderItem(
        override val id: String,
        override val page: Int,
        override val row: Int,
        override val col: Int,
        val title: String,
        val children: List<FolderChild>,
    ) : HomeItem

    @Serializable
    @SerialName("widget")
    data class GlassWidgetItem(
        override val id: String,
        override val page: Int,
        override val row: Int,
        override val col: Int,
        val spanCols: Int,
        val spanRows: Int,
        val kind: GlassWidgetKind,
        val androidWidgetId: Int? = null,
        val noteText: String = "",
    ) : HomeItem
}

@Serializable
data class DockSlot(
    val position: Int,
    val packageName: String,
    val className: String,
    val userSerial: Long = 0L,
)

@Serializable
data class HomeLayoutConfig(
    val pageCount: Int = 2,
    val columns: Int = 4,
    val rows: Int = 5,
    val dockPageCount: Int = 2,
    val items: List<HomeItem> = emptyList(),
    val dock: List<DockSlot> = emptyList(),
    val widgetPageWidgets: List<HomeItem.GlassWidgetItem> = defaultWidgetPage(),
) {
    companion object {
        fun defaultWidgetPage(): List<HomeItem.GlassWidgetItem> = listOf(
            HomeItem.GlassWidgetItem(
                id = "widget_clock",
                page = -1,
                row = 0,
                col = 0,
                spanCols = 4,
                spanRows = 2,
                kind = GlassWidgetKind.CLOCK,
            ),
            HomeItem.GlassWidgetItem(
                id = "widget_battery_rings",
                page = -1,
                row = 2,
                col = 0,
                spanCols = 4,
                spanRows = 1,
                kind = GlassWidgetKind.BATTERY_RINGS,
            ),
            HomeItem.GlassWidgetItem(
                id = "widget_calendar",
                page = -1,
                row = 3,
                col = 0,
                spanCols = 4,
                spanRows = 2,
                kind = GlassWidgetKind.CALENDAR_UPCOMING,
            ),
            HomeItem.GlassWidgetItem(
                id = "widget_notes",
                page = -1,
                row = 5,
                col = 0,
                spanCols = 2,
                spanRows = 1,
                kind = GlassWidgetKind.QUICK_NOTES,
                noteText = "Tap to jot a quick note",
            ),
        )
    }
}
