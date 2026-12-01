package app.byteme.settings

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object AppSettings {

    private const val PREFS = "byteme_settings"
    private const val KEY_THEME = "theme"
    private const val KEY_LANGUAGE = "language"

    enum class Theme(val nightMode: Int) {
        SYSTEM(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
        LIGHT(AppCompatDelegate.MODE_NIGHT_NO),
        DARK(AppCompatDelegate.MODE_NIGHT_YES),
    }

    enum class Language(val tag: String) {
        ENGLISH("en"),
        TURKISH("tr"),
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun theme(context: Context): Theme =
        prefs(context).getString(KEY_THEME, null)
            ?.let { runCatching { Theme.valueOf(it) }.getOrNull() } ?: Theme.SYSTEM

    fun language(context: Context): Language =
        prefs(context).getString(KEY_LANGUAGE, null)
            ?.let { runCatching { Language.valueOf(it) }.getOrNull() } ?: Language.ENGLISH

    fun setTheme(context: Context, theme: Theme) {
        prefs(context).edit().putString(KEY_THEME, theme.name).apply()
        AppCompatDelegate.setDefaultNightMode(theme.nightMode)
    }

    fun setLanguage(context: Context, language: Language) {
        prefs(context).edit().putString(KEY_LANGUAGE, language.name).apply()
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
    }

    fun applySaved(context: Context) {
        AppCompatDelegate.setDefaultNightMode(theme(context).nightMode)
        val wanted = language(context).tag
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != wanted) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(wanted))
        }
    }
}
