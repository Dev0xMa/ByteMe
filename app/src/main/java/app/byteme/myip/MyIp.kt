package app.byteme.myip

import app.byteme.customextensions.hideWhenEmpty
import app.byteme.customextensions.watchNetworkChanges
import app.byteme.customextensions.applySystemBarsPadding
import android.view.View
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import app.byteme.NetUtils
import app.byteme.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MyIp : AppCompatActivity() {

    private lateinit var rows: LinearLayout
    private lateinit var status: TextView
    private var loadJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_my_ip)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        rows = findViewById(R.id.infoRows)
        rows.hideWhenEmpty()
        status = findViewById(R.id.statusText)
        findViewById<Button>(R.id.btnRefresh).setOnClickListener { load() }
        watchNetworkChanges(this) { load() }

        load()
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        rows.removeAllViews()
        status.setText(R.string.msg_checking)
        loadJob = lifecycleScope.launch {
            val result = try {
                withContext(Dispatchers.IO) { MyIpClient.fetch() }
            } catch (e: Exception) {
                null
            }
            when (result) {
                is MyIpClient.Result.Success -> {
                    status.text = ""
                    show(result.info)
                }
                is MyIpClient.Result.Rejected -> status.setText(
                    if (result.reason == "rate_limited") R.string.portcheck_rate_limited else R.string.error_unknown
                )
                MyIpClient.Result.NotConfigured -> status.setText(R.string.portcheck_not_configured)
                null -> status.setText(R.string.myip_unreachable)
            }
            addRow(R.string.myip_local_ip, NetUtils.localIpv4())
        }
    }

    private fun show(info: MyIpClient.Info) {
        addRow(R.string.myip_public_ip, info.ip, copyable = true)
        addRow(R.string.myip_ip_version, "IPv${info.version}")
        addRow(R.string.myip_isp, info.isp)
        addRow(R.string.myip_asn, info.asn?.let { "AS$it" })
        addRow(R.string.label_country, info.country?.let { countryName(it) })
        addRow(R.string.myip_region, info.region)
        addRow(R.string.myip_city, info.city)
        addRow(R.string.myip_timezone, info.timezone)
    }

    private fun countryName(code: String): String {
        val name = Locale("", code).getDisplayCountry(resources.configuration.locales[0])
        return if (name.isBlank() || name == code) code else "$name ($code)"
    }

    private fun addRow(@StringRes label: Int, value: String?, copyable: Boolean = false) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_info_row, rows, false)
        row.findViewById<TextView>(R.id.rowLabel).setText(label)
        row.findViewById<TextView>(R.id.rowValue).text = value ?: getString(R.string.value_unknown)
        if (copyable && value != null) {
            row.setOnClickListener {
                getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("IP", value))
                Toast.makeText(this, R.string.msg_copied, Toast.LENGTH_SHORT).show()
            }
        }
        rows.addView(row)
    }
}
