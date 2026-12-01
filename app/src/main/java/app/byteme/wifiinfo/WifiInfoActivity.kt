package app.byteme.wifiinfo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import app.byteme.R
import app.byteme.customextensions.hideWhenEmpty
import app.byteme.customextensions.applySystemBarsPadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.Inet4Address

class WifiInfoActivity : AppCompatActivity() {

    private lateinit var rows: LinearLayout
    private lateinit var status: TextView
    private lateinit var btnPermission: Button
    private val values = mutableMapOf<Int, TextView>()

    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_wifi_info)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        rows = findViewById(R.id.infoRows)
        rows.hideWhenEmpty()
        status = findViewById(R.id.statusText)
        btnPermission = findViewById(R.id.btnPermission)
        btnPermission.setOnClickListener {
            permissionRequest.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    refresh()
                    delay(2000)
                }
            }
        }
    }

    private fun hasLocationPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun locationEnabled(): Boolean {
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return LocationManagerCompat.isLocationEnabled(lm)
    }

    @Suppress("DEPRECATION")
    private fun refresh() {
        val cm = getSystemService(ConnectivityManager::class.java)
        val network = cm.allNetworks.firstOrNull {
            cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
        if (network == null) {
            rows.removeAllViews()
            values.clear()
            status.setText(R.string.wifi_not_connected)
            btnPermission.visibility = View.GONE
            return
        }

        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val info = wifi.connectionInfo
        val link: LinkProperties? = cm.getLinkProperties(network)
        val unknown = getString(R.string.value_unknown)

        val ssid = WifiMath.cleanSsid(info.ssid)
        when {
            ssid != null -> { status.text = ""; btnPermission.visibility = View.GONE }
            !hasLocationPermission() -> {
                status.setText(R.string.wifi_need_permission)
                btnPermission.visibility = View.VISIBLE
            }
            !locationEnabled() -> {
                status.setText(R.string.wifi_need_location)
                btnPermission.visibility = View.GONE
            }
            else -> { status.text = ""; btnPermission.visibility = View.GONE }
        }

        val freq = info.frequency
        val band = when (WifiMath.band(freq)) {
            WifiMath.Band.GHZ_2_4 -> "2.4 GHz"
            WifiMath.Band.GHZ_5 -> "5 GHz"
            WifiMath.Band.GHZ_6 -> "6 GHz"
            WifiMath.Band.UNKNOWN -> unknown
        }
        val ipv4 = link?.linkAddresses?.firstOrNull { it.address is Inet4Address }

        set(R.string.wifi_ssid, ssid ?: unknown)
        set(R.string.wifi_bssid, WifiMath.cleanBssid(info.bssid) ?: unknown)
        set(R.string.wifi_signal, getString(R.string.wifi_signal_value, info.rssi, WifiMath.signalPercent(info.rssi)))
        set(R.string.wifi_link_speed, if (info.linkSpeed > 0) getString(R.string.wifi_mbps, info.linkSpeed) else unknown)
        set(R.string.wifi_band, if (freq > 0) "$band · $freq MHz" else unknown)
        set(R.string.wifi_channel, WifiMath.channel(freq)?.toString() ?: unknown)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            set(R.string.wifi_standard, standardName(info.wifiStandard) ?: unknown)
        }
        set(R.string.label_ip_address, ipv4?.address?.hostAddress ?: unknown)
        set(R.string.label_subnet_mask, ipv4?.let { WifiMath.prefixToMask(it.prefixLength) } ?: unknown)
        set(R.string.wifi_gateway,
            link?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress ?: unknown)
        set(R.string.wifi_dns, link?.dnsServers?.mapNotNull { it.hostAddress }?.joinToString("\n")
            ?.takeIf { it.isNotEmpty() } ?: unknown)
    }

    private fun standardName(standard: Int): String? = when (standard) {
        ScanResult.WIFI_STANDARD_LEGACY -> "802.11a/b/g"
        ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4 (802.11n)"
        ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5 (802.11ac)"
        ScanResult.WIFI_STANDARD_11AX -> "Wi-Fi 6 (802.11ax)"
        ScanResult.WIFI_STANDARD_11BE -> "Wi-Fi 7 (802.11be)"
        else -> null
    }

    private fun set(@StringRes label: Int, value: String) {
        val view = values.getOrPut(label) {
            val row = LayoutInflater.from(this).inflate(R.layout.item_info_row, rows, false)
            row.findViewById<TextView>(R.id.rowLabel).setText(label)
            rows.addView(row)
            row.findViewById<TextView>(R.id.rowValue).apply { setTextIsSelectable(true) }
        }
        if (view.text.toString() != value) view.text = value
    }
}
