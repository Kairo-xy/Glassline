package app.glassline.core.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import app.glassline.core.model.AppEntry
import app.glassline.core.model.SearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UnifiedSearchEngine(
    private val context: Context,
    private val calendarRepo: CalendarEventsRepository = CalendarEventsRepository(context),
) {

    private val settingShortcuts = listOf(
        SearchResult.SettingShortcutResult(
            title = "Glassline Appearance & Theme Packs",
            subtitle = "Adjust glass intensity, AGSL refraction, and theme packs",
            targetAction = "settings:appearance",
        ),
        SearchResult.SettingShortcutResult(
            title = "Icon Pack & Shape Mask",
            subtitle = "Choose icon pack, squircle, circle, or hexagon mask",
            targetAction = "settings:icons",
        ),
        SearchResult.SettingShortcutResult(
            title = "Gestures & Lock Screen",
            subtitle = "Configure double-tap lock and per-gesture app actions",
            targetAction = "settings:gestures",
        ),
        SearchResult.SettingShortcutResult(
            title = "QR Device Pairing",
            subtitle = "Share or import encrypted layout & theme offline",
            targetAction = "settings:pairing",
        ),
        SearchResult.SettingShortcutResult(
            title = "Backup & Restore JSON",
            subtitle = "Export or import launcher configuration locally",
            targetAction = "settings:backup",
        ),
    )

    suspend fun search(
        query: String,
        apps: List<AppEntry>,
        includeHidden: Boolean = false,
    ): List<SearchResult> = withContext(Dispatchers.Default) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val results = mutableListOf<SearchResult>()

        // 1. Unit conversion
        UnitConverter.convert(trimmed)?.let { conversion ->
            results += SearchResult.UnitConversionResult(
                query = trimmed,
                formattedOutput = conversion.formattedOutput,
                categoryLabel = conversion.categoryLabel,
            )
        }

        // 2. Calculator expression
        MathEvaluator.evaluateFormatted(trimmed)?.let { mathValue ->
            results += SearchResult.MathResult(
                expression = trimmed,
                formattedResult = mathValue,
            )
        }

        // 3. Installed Apps (fuzzy prefix + subsequence + edit-friendly scoring)
        val lowered = trimmed.lowercase()
        val matchedApps = apps
            .asSequence()
            .filter { includeHidden || !it.isHidden }
            .mapNotNull { app ->
                val score = scoreApp(app.label.lowercase(), app.key.packageName.lowercase(), lowered)
                if (score > 0) SearchResult.AppResult(app = app, matchScore = score) else null
            }
            .sortedByDescending { it.matchScore }
            .take(12)
            .toList()
        results += matchedApps

        // 4. Calendar events (when READ_CALENDAR granted)
        if (trimmed.length >= 2) {
            results += calendarRepo.getUpcomingEvents(limit = 4, queryFilter = trimmed)
        }

        // 5. Contacts (when READ_CONTACTS granted)
        if (trimmed.length >= 2 && hasContactsPermission()) {
            results += queryContacts(trimmed)
        }

        // 6. Glassline settings shortcuts
        results += settingShortcuts.filter {
            it.title.lowercase().contains(lowered) || it.subtitle.lowercase().contains(lowered)
        }

        // 7. Web Search fallback action
        results += SearchResult.WebSearchResult(query = trimmed)

        results
    }

    private fun scoreApp(label: String, packageName: String, query: String): Int {
        if (label == query) return 1000
        if (label.startsWith(query)) return 800 - label.length
        val words = label.split(' ', '-', '_', '.')
        if (words.any { it.startsWith(query) }) return 650 - label.length
        if (label.contains(query)) return 450 - label.indexOf(query)
        if (isSubsequence(query, label)) return 260
        if (packageName.contains(query)) return 150
        return 0
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var ni = 0
        var hi = 0
        while (ni < needle.length && hi < haystack.length) {
            if (needle[ni] == haystack[hi]) ni++
            hi++
        }
        return ni == needle.length
    }

    private fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    private fun queryContacts(query: String): List<SearchResult.ContactResult> {
        val out = mutableListOf<SearchResult.ContactResult>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} LIKE ?"
        val args = arrayOf("%$query%")
        val sort = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                args,
                sort,
            )?.use { cursor ->
                val seenIds = HashSet<Long>()
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val lookupIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)

                while (cursor.moveToNext() && out.size < 5) {
                    val contactId = cursor.getLong(idIdx)
                    if (!seenIds.add(contactId)) continue
                    val name = cursor.getString(nameIdx) ?: continue
                    val number = cursor.getString(numIdx)
                    val lookupKey = cursor.getString(lookupIdx) ?: continue
                    val lookupUri = ContactsContract.Contacts.getLookupUri(contactId, lookupKey).toString()
                    out += SearchResult.ContactResult(
                        contactId = contactId,
                        displayName = name,
                        phoneNumber = number,
                        lookupUri = lookupUri,
                    )
                }
            }
        }
        return out
    }
}
