package app.glassline.core.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import app.glassline.core.model.SearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CalendarEventsRepository(private val context: Context) {

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun getUpcomingEvents(
        limit: Int = 5,
        queryFilter: String? = null,
        horizonDays: Long = 14L,
    ): List<SearchResult.CalendarEventResult> = withContext(Dispatchers.IO) {
        if (!hasCalendarPermission()) return@withContext emptyList()

        val now = System.currentTimeMillis()
        val end = now + horizonDays * 24L * 60L * 60L * 1000L
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, end)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.EVENT_LOCATION,
        )

        val out = mutableListOf<SearchResult.CalendarEventResult>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)

                while (cursor.moveToNext() && out.size < limit) {
                    val title = cursor.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: continue
                    val location = cursor.getString(locIdx)?.takeIf { it.isNotBlank() }
                    if (!queryFilter.isNullOrBlank()) {
                        val q = queryFilter.lowercase()
                        if (!title.lowercase().contains(q) &&
                            !(location?.lowercase()?.contains(q) == true)
                        ) {
                            continue
                        }
                    }
                    out += SearchResult.CalendarEventResult(
                        eventId = cursor.getLong(idIdx),
                        title = title,
                        startEpochMs = cursor.getLong(beginIdx),
                        location = location,
                    )
                }
            }
        }
        out
    }
}
