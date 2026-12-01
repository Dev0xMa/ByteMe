package app.byteme.settings

import app.byteme.customextensions.applySystemBarsPadding
import android.view.View
import android.os.Bundle
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import app.byteme.BuildConfig
import app.byteme.R
class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_settings)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        val themeGroup: RadioGroup = findViewById(R.id.themeGroup)
        val languageGroup: RadioGroup = findViewById(R.id.languageGroup)

        themeGroup.check(
            when (AppSettings.theme(this)) {
                AppSettings.Theme.SYSTEM -> R.id.themeSystem
                AppSettings.Theme.LIGHT -> R.id.themeLight
                AppSettings.Theme.DARK -> R.id.themeDark
            }
        )
        languageGroup.check(
            when (AppSettings.language(this)) {
                AppSettings.Language.ENGLISH -> R.id.languageEnglish
                AppSettings.Language.TURKISH -> R.id.languageTurkish
            }
        )

        themeGroup.setOnCheckedChangeListener { _, checkedId ->
            val theme = when (checkedId) {
                R.id.themeLight -> AppSettings.Theme.LIGHT
                R.id.themeDark -> AppSettings.Theme.DARK
                else -> AppSettings.Theme.SYSTEM
            }
            if (theme != AppSettings.theme(this)) AppSettings.setTheme(this, theme)
        }
        languageGroup.setOnCheckedChangeListener { _, checkedId ->
            val language = if (checkedId == R.id.languageTurkish) AppSettings.Language.TURKISH
            else AppSettings.Language.ENGLISH
            if (language != AppSettings.language(this)) AppSettings.setLanguage(this, language)
        }

        findViewById<TextView>(R.id.versionText).text =
            getString(R.string.settings_version, BuildConfig.VERSION_NAME)
    }
}
