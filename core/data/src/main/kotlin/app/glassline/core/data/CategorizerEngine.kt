package app.glassline.core.data

import android.content.pm.ApplicationInfo
import app.glassline.core.model.AppCategory

object CategorizerEngine {

    fun categorize(
        packageName: String,
        label: String,
        androidCategory: Int,
        overrides: Map<String, AppCategory> = emptyMap(),
        appKeyId: String? = null,
    ): AppCategory {
        if (appKeyId != null && overrides.containsKey(appKeyId)) {
            return overrides.getValue(appKeyId)
        }
        if (overrides.containsKey(packageName)) {
            return overrides.getValue(packageName)
        }

        val haystack = "${packageName.lowercase()} ${label.lowercase()}"

        // Check settings/tools/social specifics before coarse Android category fallbacks
        if (hasAny(haystack, "android.settings", "com.android.settings", "settings", "preferences", "wellbeing")) {
            return AppCategory.SETTINGS
        }
        if (hasAny(haystack, "instagram", "facebook", "threads", "mastodon", "bluesky", "twitter", "x.com", "tiktok", "snapchat", "linkedin", "reddit")) {
            return AppCategory.SOCIAL
        }

        val mappedAndroid = when (androidCategory) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_IMAGE -> AppCategory.PHOTOGRAPHY
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.COMMUNICATION
            ApplicationInfo.CATEGORY_NEWS -> AppCategory.INTERNET
            ApplicationInfo.CATEGORY_MAPS -> AppCategory.NAVIGATION
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.WORK
            ApplicationInfo.CATEGORY_ACCESSIBILITY -> AppCategory.SETTINGS
            else -> null
        }
        if (mappedAndroid != null) return mappedAndroid

        return categorizeByKeywords(haystack)
    }

    internal fun categorizeByKeywords(haystack: String): AppCategory = when {
        hasAny(haystack, "whatsapp", "telegram", "signal", "discord", "slack", "sms", "mms", "messaging", "dialer", "phone", "contacts", "mail", "gmail", "outlook", "proton") ->
            AppCategory.COMMUNICATION
        hasAny(haystack, "instagram", "facebook", "threads", "mastodon", "bluesky", "tiktok", "snapchat", "social", "reddit") ->
            AppCategory.SOCIAL
        hasAny(haystack, "browser", "chrome", "firefox", "brave", "duckduckgo", "edge", "vivaldi", "opera", "news", "rss", "feed") ->
            AppCategory.INTERNET
        hasAny(haystack, "spotify", "music", "podcast", "player", "vlc", "youtube", "netflix", "plex", "jellyfin", "twitch", "radio", "soundcloud", "tidal") ->
            AppCategory.MEDIA
        hasAny(haystack, "camera", "gallery", "photos", "lightroom", "snapseed", "raw", "pix", "recorder") ->
            AppCategory.PHOTOGRAPHY
        hasAny(haystack, "maps", "nav", "osm", "waze", "transit", "uber", "lyft", "gps", "compass", "trail", "flight") ->
            AppCategory.NAVIGATION
        hasAny(haystack, "bank", "wallet", "pay", "venmo", "cash", "finance", "invest", "stock", "crypto", "budget", "ledger") ->
            AppCategory.FINANCE
        hasAny(haystack, "game", "chess", "puzzle", "arcade", "minecraft", "steam", "epic", "retroarch") ->
            AppCategory.GAMES
        hasAny(haystack, "docs", "sheets", "notes", "obsidian", "notion", "todo", "tasks", "calendar", "drive", "office", "keep", "pdf", "editor", "work", "teams", "zoom", "meet") ->
            AppCategory.WORK
        hasAny(haystack, "calculator", "clock", "alarm", "files", "filemanager", "flashlight", "scan", "qr", "weather", "compass", "authenticator", "bitwarden", "keepass", "termux") ->
            AppCategory.TOOLS
        hasAny(haystack, "settings", "android.settings", "launcher", "glassline", "systemui", "updater", "permission") ->
            AppCategory.SETTINGS
        else -> AppCategory.TOOLS
    }

    private fun hasAny(text: String, vararg tokens: String): Boolean =
        tokens.any { text.contains(it) }
}
