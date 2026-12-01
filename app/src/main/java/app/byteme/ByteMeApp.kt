package app.byteme

import android.app.Application
import app.byteme.settings.AppSettings

class ByteMeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettings.applySaved(this)
    }
}
