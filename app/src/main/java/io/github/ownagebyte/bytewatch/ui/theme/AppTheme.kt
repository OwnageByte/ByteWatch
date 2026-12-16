package io.github.ownagebyte.bytewatch.ui.theme

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.content.edit
import io.github.ownagebyte.bytewatch.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The palettes offered in Settings. [key] is what's saved, so it must never change. */
enum class AppTheme(val key: String, @param:StringRes val label: Int, val palette: Palette) {
    TEAL("teal", R.string.theme_teal, TealPalette),
    BLUE("blue", R.string.theme_blue, BluePalette),
    GREEN("green", R.string.theme_green, GreenPalette),
    AMBER("amber", R.string.theme_amber, AmberPalette);

    companion object {
        val DEFAULT = TEAL
        fun fromKey(key: String?): AppTheme = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** Light or dark: following the phone, or always one of them. [key] is what's saved. */
enum class DarkMode(val key: String, @param:StringRes val label: Int) {
    SYSTEM("system", R.string.theme_mode_system),
    LIGHT("light", R.string.theme_mode_light),
    DARK("dark", R.string.theme_mode_dark);

    companion object {
        val DEFAULT = SYSTEM
        fun fromKey(key: String?): DarkMode = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** The chosen theme, kept in ByteWatch's own preferences on the phone. */
object ThemePreference {
    private const val FILE = "settings"
    private const val KEY = "theme"
    private const val DARK_MODE_KEY = "dark_mode"

    private val _theme = MutableStateFlow(AppTheme.DEFAULT)
    val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    private val _darkMode = MutableStateFlow(DarkMode.DEFAULT)
    val darkMode: StateFlow<DarkMode> = _darkMode.asStateFlow()

    /** Reads the saved theme; call before the first screen is drawn. */
    fun load(context: Context) {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        _theme.value = AppTheme.fromKey(prefs.getString(KEY, null))
        _darkMode.value = DarkMode.fromKey(prefs.getString(DARK_MODE_KEY, null))
    }

    fun set(context: Context, theme: AppTheme) {
        _theme.value = theme
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString(KEY, theme.key) }
    }

    fun setDarkMode(context: Context, mode: DarkMode) {
        _darkMode.value = mode
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString(DARK_MODE_KEY, mode.key) }
    }
}
