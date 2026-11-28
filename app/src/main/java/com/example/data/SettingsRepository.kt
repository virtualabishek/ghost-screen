package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.ghostTouchDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ghost_touch_blocker_prefs"
)

class SettingsRepository private constructor(private val context: Context) {

    private object Keys {
        val ZONES_JSON = stringPreferencesKey("zones_json")
        val IS_BLOCKER_ENABLED = booleanPreferencesKey("is_blocker_enabled")
        val DEBUG_OVERLAY_ENABLED = booleanPreferencesKey("debug_overlay_enabled")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
        val MAP_IN_LANDSCAPE = booleanPreferencesKey("map_in_landscape")
        val TEST_MODE_ENABLED = booleanPreferencesKey("test_mode_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val MIUI_AUTOSTART_CONFIRMED = booleanPreferencesKey("miui_autostart_confirmed")
        val MIUI_POPUP_CONFIRMED = booleanPreferencesKey("miui_popup_confirmed")
        val MIUI_RECENTS_CONFIRMED = booleanPreferencesKey("miui_recents_confirmed")
    }

    val preferencesFlow: Flow<AppPreferences> = context.ghostTouchDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppPreferences(
                zones = ZoneJsonCodec.decode(prefs[Keys.ZONES_JSON]),
                isBlockerEnabled = prefs[Keys.IS_BLOCKER_ENABLED] ?: false,
                debugOverlayEnabled = prefs[Keys.DEBUG_OVERLAY_ENABLED] ?: false,
                startOnBoot = prefs[Keys.START_ON_BOOT] ?: false,
                mapInLandscape = prefs[Keys.MAP_IN_LANDSCAPE] ?: true,
                testModeEnabled = prefs[Keys.TEST_MODE_ENABLED] ?: false,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                miuiAutostartConfirmed = prefs[Keys.MIUI_AUTOSTART_CONFIRMED] ?: false,
                miuiPopupConfirmed = prefs[Keys.MIUI_POPUP_CONFIRMED] ?: false,
                miuiRecentsConfirmed = prefs[Keys.MIUI_RECENTS_CONFIRMED] ?: false
            )
        }

    suspend fun currentPreferences(): AppPreferences = preferencesFlow.first()

    suspend fun saveZones(zones: List<BlockZone>) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.ZONES_JSON] = ZoneJsonCodec.encode(zones)
        }
    }

    suspend fun upsertZone(zone: BlockZone) {
        context.ghostTouchDataStore.edit { prefs ->
            val current = ZoneJsonCodec.decode(prefs[Keys.ZONES_JSON]).toMutableList()
            val index = current.indexOfFirst { it.id == zone.id }
            if (index >= 0) {
                current[index] = zone
            } else {
                current.add(zone)
            }
            prefs[Keys.ZONES_JSON] = ZoneJsonCodec.encode(current)
        }
    }

    suspend fun deleteZone(zoneId: String) {
        context.ghostTouchDataStore.edit { prefs ->
            val updated = ZoneJsonCodec.decode(prefs[Keys.ZONES_JSON])
                .filterNot { it.id == zoneId }
            prefs[Keys.ZONES_JSON] = ZoneJsonCodec.encode(updated)
        }
    }

    suspend fun toggleZoneEnabled(zoneId: String, enabled: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            val updated = ZoneJsonCodec.decode(prefs[Keys.ZONES_JSON]).map { zone ->
                if (zone.id == zoneId) zone.copy(enabled = enabled) else zone
            }
            prefs[Keys.ZONES_JSON] = ZoneJsonCodec.encode(updated)
        }
    }

    suspend fun setBlockerEnabled(enabled: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.IS_BLOCKER_ENABLED] = enabled
        }
    }

    suspend fun setDebugOverlayEnabled(enabled: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.DEBUG_OVERLAY_ENABLED] = enabled
        }
    }

    suspend fun setStartOnBoot(enabled: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.START_ON_BOOT] = enabled
        }
    }

    suspend fun setMapInLandscape(enabled: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.MAP_IN_LANDSCAPE] = enabled
        }
    }

    suspend fun setTestModeEnabled(enabled: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.TEST_MODE_ENABLED] = enabled
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setMiuiAutostartConfirmed(confirmed: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.MIUI_AUTOSTART_CONFIRMED] = confirmed
        }
    }

    suspend fun setMiuiPopupConfirmed(confirmed: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.MIUI_POPUP_CONFIRMED] = confirmed
        }
    }

    suspend fun setMiuiRecentsConfirmed(confirmed: Boolean) {
        context.ghostTouchDataStore.edit { prefs ->
            prefs[Keys.MIUI_RECENTS_CONFIRMED] = confirmed
        }
    }

    companion object {
        @Volatile
        private var instance: SettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository {
            return instance ?: synchronized(this) {
                instance ?: SettingsRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
