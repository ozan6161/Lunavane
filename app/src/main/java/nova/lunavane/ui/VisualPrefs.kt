package nova.lunavane.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

internal enum class StatusPaletteMode {
    GREEN,
    BLUE,
    PURPLE,
}

internal enum class BreathingSpeed(val durationMs: Int) {
    SLOW(4200),
    NORMAL(2800),
    FAST(1600),
}

private const val FILE_NAME = "lunavane_visual"
private const val KEY_STATUS_COLORS = "status_colors"
private const val KEY_PALETTE = "status_palette"
private const val KEY_BREATHING = "breathing"
private const val KEY_BREATHING_SPEED = "breathing_speed"
private const val KEY_SPINNER = "spinner"
private const val KEY_ERROR_SHAKE = "error_shake"

private inline fun <reified T : Enum<T>> SharedPreferences.getEnum(key: String, default: T): T =
    runCatching { enumValueOf<T>(getString(key, default.name) ?: default.name) }
        .getOrDefault(default)

internal class VisualPrefs private constructor(private val prefs: SharedPreferences) {

    var statusColors by mutableStateOf(prefs.getBoolean(KEY_STATUS_COLORS, true))
        private set
    var palette by mutableStateOf(prefs.getEnum(KEY_PALETTE, StatusPaletteMode.GREEN))
        private set
    var breathing by mutableStateOf(prefs.getBoolean(KEY_BREATHING, true))
        private set
    var breathingSpeed by mutableStateOf(prefs.getEnum(KEY_BREATHING_SPEED, BreathingSpeed.NORMAL))
        private set
    var spinner by mutableStateOf(prefs.getBoolean(KEY_SPINNER, true))
        private set
    var errorShake by mutableStateOf(prefs.getBoolean(KEY_ERROR_SHAKE, true))
        private set

    fun updateStatusColors(value: Boolean) {
        statusColors = value
        prefs.edit().putBoolean(KEY_STATUS_COLORS, value).apply()
    }

    fun updatePalette(value: StatusPaletteMode) {
        palette = value
        prefs.edit().putString(KEY_PALETTE, value.name).apply()
    }

    fun updateBreathing(value: Boolean) {
        breathing = value
        prefs.edit().putBoolean(KEY_BREATHING, value).apply()
    }

    fun updateBreathingSpeed(value: BreathingSpeed) {
        breathingSpeed = value
        prefs.edit().putString(KEY_BREATHING_SPEED, value.name).apply()
    }

    fun updateSpinner(value: Boolean) {
        spinner = value
        prefs.edit().putBoolean(KEY_SPINNER, value).apply()
    }

    fun updateErrorShake(value: Boolean) {
        errorShake = value
        prefs.edit().putBoolean(KEY_ERROR_SHAKE, value).apply()
    }

    companion object {
        @Volatile
        private var instance: VisualPrefs? = null

        fun get(context: Context): VisualPrefs =
            instance ?: synchronized(this) {
                instance ?: VisualPrefs(
                    context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
                ).also { instance = it }
            }
    }
}

@Composable
internal fun rememberVisualPrefs(): VisualPrefs {
    val context = LocalContext.current
    return remember(context) { VisualPrefs.get(context) }
}
