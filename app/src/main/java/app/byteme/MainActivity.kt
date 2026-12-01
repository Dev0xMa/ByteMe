package app.byteme

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.byteme.customextensions.applySystemBarsPadding
import app.byteme.customextensions.watchNetworkChanges
import app.byteme.settings.SettingsActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        supportActionBar?.hide()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.mainContent).applySystemBarsPadding(top = false)

        findViewById<DrawerLayout>(R.id.main).setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)

        val recyclerView: RecyclerView = findViewById(R.id.mainArea)
        recyclerView.layoutManager = LinearLayoutManager(this)
        val widgetAdapter = WidgetAdapter()
        recyclerView.adapter = widgetAdapter
        watchNetworkChanges(this) { widgetAdapter.onNetworkChanged() }

        findViewById<View>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }
}
