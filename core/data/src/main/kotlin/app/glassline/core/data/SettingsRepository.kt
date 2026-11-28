package app.glassline.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.glassline.core.model.LauncherSettings
import app.glassline.core.model.PairingBundle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.glasslineDataStore: DataStore<Preferences> by preferencesDataStore(name = "glassline_prefs")

class SettingsRepository(private val context: Context) {

    private val settingsKey = stringPreferencesKey("launcher_settings_json")

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    val settings: Flow<LauncherSettings> = context.glasslineDataStore.data.map { prefs ->
        val raw = prefs[settingsKey]
        if (raw.isNullOrBlank()) {
            LauncherSettings()
        } else {
            runCatching { json.decodeFromString<LauncherSettings>(raw) }
                .getOrDefault(LauncherSettings())
        }
    }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        context.glasslineDataStore.edit { prefs ->
            val current = prefs[settingsKey]?.let {
                runCatching { json.decodeFromString<LauncherSettings>(it) }.getOrNull()
            } ?: LauncherSettings()
            val updated = transform(current)
            prefs[settingsKey] = json.encodeToString(updated)
        }
    }

    suspend fun replaceAll(newSettings: LauncherSettings) {
        context.glasslineDataStore.edit { prefs ->
            prefs[settingsKey] = json.encodeToString(newSettings)
        }
    }

    suspend fun exportBackupJson(deviceName: String): String {
        val current = settings.first()
        val bundle = PairingBundle(
            exportedAtEpochMs = System.currentTimeMillis(),
            deviceName = deviceName,
            settings = current,
        )
        return json.encodeToString(bundle)
    }

    suspend fun importBackupJson(rawJson: String): Result<PairingBundle> = runCatching {
        val bundle = json.decodeFromString<PairingBundle>(rawJson)
        replaceAll(bundle.settings)
        bundle
    }
}
