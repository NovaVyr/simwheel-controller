package com.simwheel.controller.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.simWheelDataStore: DataStore<Preferences> by preferencesDataStore(name = "simwheel_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val STEERING_MODE = stringPreferencesKey("steering_mode")
        val SENSITIVITY = floatPreferencesKey("sensitivity")
        val DEADZONE_PERCENT = floatPreferencesKey("deadzone_percent")
        val HAPTIC_ON_SHIFT = booleanPreferencesKey("haptic_on_shift")
        val HAPTIC_ON_PEDAL = booleanPreferencesKey("haptic_on_pedal")
        val FLIP_SCREEN = booleanPreferencesKey("flip_screen")
        val DRIVE_MODE = stringPreferencesKey("drive_mode")
        val LAST_IP = stringPreferencesKey("last_ip")
        val LAYOUT_JSON = stringPreferencesKey("layout_json")
    }

    val settings: Flow<CalibrationSettings> = context.simWheelDataStore.data.map { prefs ->
        val modeName = prefs[Keys.STEERING_MODE]
        val mode = if (modeName == SteeringMode.BUTTONS.name) {
            SteeringMode.BUTTONS
        } else {
            SteeringMode.GYROSCOPE
        }
        CalibrationSettings(
            steeringMode = mode,
            sensitivity = (prefs[Keys.SENSITIVITY] ?: 1.2f).coerceIn(0.5f, 2.5f),
            deadzonePercent = (prefs[Keys.DEADZONE_PERCENT] ?: 4f).coerceIn(0f, 15f),
            hapticOnShift = prefs[Keys.HAPTIC_ON_SHIFT] ?: true,
            hapticOnPedal = prefs[Keys.HAPTIC_ON_PEDAL] ?: true,
            flipScreen = prefs[Keys.FLIP_SCREEN] ?: false,
            driveMode = if (prefs[Keys.DRIVE_MODE] == DriveMode.PURE.name) DriveMode.PURE else DriveMode.PRO,
            lastIp = prefs[Keys.LAST_IP] ?: "192.168.1.",
        )
    }

    suspend fun setSteeringMode(mode: SteeringMode) {
        context.simWheelDataStore.edit { it[Keys.STEERING_MODE] = mode.name }
    }

    suspend fun setSensitivity(value: Float) {
        context.simWheelDataStore.edit { it[Keys.SENSITIVITY] = value.coerceIn(0.5f, 2.5f) }
    }

    suspend fun setDeadzonePercent(value: Float) {
        context.simWheelDataStore.edit { it[Keys.DEADZONE_PERCENT] = value.coerceIn(0f, 15f) }
    }

    suspend fun setHapticOnShift(enabled: Boolean) {
        context.simWheelDataStore.edit { it[Keys.HAPTIC_ON_SHIFT] = enabled }
    }

    suspend fun setHapticOnPedal(enabled: Boolean) {
        context.simWheelDataStore.edit { it[Keys.HAPTIC_ON_PEDAL] = enabled }
    }

    suspend fun setDriveMode(mode: DriveMode) {
        context.simWheelDataStore.edit { it[Keys.DRIVE_MODE] = mode.name }
    }

    suspend fun setFlipScreen(enabled: Boolean) {
        context.simWheelDataStore.edit { it[Keys.FLIP_SCREEN] = enabled }
    }

    suspend fun setLastIp(ip: String) {
        context.simWheelDataStore.edit { it[Keys.LAST_IP] = ip.trim() }
    }

    /** Layout Customizer (posisi, ukuran, visibility, preset) disimpan sebagai JSON. */
    val layout: Flow<LayoutConfig> = context.simWheelDataStore.data.map { prefs ->
        LayoutJson.decode(prefs[Keys.LAYOUT_JSON])
    }

    suspend fun setLayout(config: LayoutConfig) {
        context.simWheelDataStore.edit { it[Keys.LAYOUT_JSON] = LayoutJson.encode(config) }
    }
}
