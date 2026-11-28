package app.glassline.core.model

sealed interface SearchResult {
    val stableId: String

    data class AppResult(
        val app: AppEntry,
        val matchScore: Int,
    ) : SearchResult {
        override val stableId: String = "app:${app.key.id}"
    }

    data class ContactResult(
        val contactId: Long,
        val displayName: String,
        val phoneNumber: String?,
        val lookupUri: String,
    ) : SearchResult {
        override val stableId: String = "contact:$contactId"
    }

    data class CalendarEventResult(
        val eventId: Long,
        val title: String,
        val startEpochMs: Long,
        val location: String?,
    ) : SearchResult {
        override val stableId: String = "cal:$eventId:$startEpochMs"
    }

    data class MathResult(
        val expression: String,
        val formattedResult: String,
    ) : SearchResult {
        override val stableId: String = "math:$expression"
    }

    data class UnitConversionResult(
        val query: String,
        val formattedOutput: String,
        val categoryLabel: String,
    ) : SearchResult {
        override val stableId: String = "unit:$query"
    }

    data class WebSearchResult(
        val query: String,
    ) : SearchResult {
        override val stableId: String = "web:$query"
    }

    data class SettingShortcutResult(
        val title: String,
        val subtitle: String,
        val targetAction: String,
    ) : SearchResult {
        override val stableId: String = "setting:$targetAction"
    }
}
