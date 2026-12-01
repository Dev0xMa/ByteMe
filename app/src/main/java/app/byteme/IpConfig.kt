package app.byteme

import app.byteme.customextensions.applySystemBarsPadding
import android.view.View
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.lifecycleScope
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.byteme.customextensions.CustomIndicator
import app.byteme.customextensions.watchNetworkChanges
import app.byteme.ipscanner.DeviceInfo
import app.byteme.ipscanner.NetworkAdapter
import app.byteme.ipscanner.NetworkScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.NetworkInterface

class IpConfig : AppCompatActivity() {

    private lateinit var customIndicator: CustomIndicator
    private lateinit var adapter: NetworkAdapter
    private var scanJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ip_config)
        findViewById<View>(R.id.main).applySystemBarsPadding()
        customIndicator = CustomIndicator(this, findViewById<ConstraintLayout>(R.id.main))

        val recyclerView: RecyclerView = findViewById(R.id.ipScanresult)
        adapter = NetworkAdapter(mutableListOf())
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        recyclerView.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL).apply {
            ContextCompat.getDrawable(this@IpConfig, R.drawable.divider_row)?.let { setDrawable(it) }
        })
        showNetworkInfo()

        watchNetworkChanges(this) {
            if (scanJob?.isActive == true) {
                scanJob?.cancel()
                customIndicator.hide()
            }
            showScanResults(emptyList())
            findViewById<View>(R.id.txtFoundCount).visibility = View.GONE
            showNetworkInfo()
        }

        findViewById<Button>(R.id.btnScanner).setOnClickListener {

            if (scanJob?.isActive == true) return@setOnClickListener

            val subnet = getSubnet(this)
            if (subnet == null) {
                AlertDialog.Builder(this)
                    .setTitle(R.string.title_no_wifi)
                    .setMessage(R.string.msg_no_wifi)
                    .setPositiveButton(R.string.action_ok) { dialog, _ -> dialog.dismiss() }
                    .show()
                return@setOnClickListener
            }
            customIndicator.show()
            scanJob = startNetworkScanParallel(subnet)
        }

        customIndicator.hide()
    }

    private fun showNetworkInfo() {
        val ip = NetUtils.localIpv4()
        findViewById<TextView>(R.id.txtIpInfo).text = ip ?: getString(R.string.value_unknown)
        val subnet = getSubnet(this)
        findViewById<TextView>(R.id.txtSubnetInfo).text =
            if (subnet != null) getString(R.string.scan_network_range, subnet) else getString(R.string.scan_wifi_needed)
        adapter.ownIp = ip
    }

    private fun startNetworkScanParallel(subnet: String): Job {

        val notAvailable = getString(R.string.value_not_available)
        val ownIp = NetUtils.localIpv4()
        val devices = sortedMapOf<Int, DeviceInfo>()
        adapter.ownIp = ownIp
        showScanResults(emptyList())
        return lifecycleScope.launch(Dispatchers.IO) {
            val jobs = (1..254).map { i ->
                launch {
                    val ip = "$subnet$i"
                    try {
                        if (ip != ownIp && !NetworkScanner.isAlive(ip)) return@launch

                        publish(devices, i, DeviceInfo(ip, ip, notAvailable))
                        val details = NetworkScanner.details(ip)
                        val mac = details.mac ?: (if (ip == ownIp) getMacAddress(ip) else null)
                        val name = if (ip == ownIp) getString(R.string.scan_this_device, Build.MODEL)
                        else details.name ?: ip
                        publish(devices, i, DeviceInfo(name, ip, mac ?: notAvailable))
                    } catch (e: Exception) {
                        Log.e("NetworkScanner", "Error scanning $ip", e)
                    }
                }
            }
            jobs.forEach { it.join() }

            withContext(Dispatchers.Main) {
                customIndicator.hide()
                if (devices.isEmpty()) {
                    Toast.makeText(this@IpConfig, R.string.scan_no_devices, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private suspend fun publish(devices: MutableMap<Int, DeviceInfo>, key: Int, device: DeviceInfo) {
        val snapshot = synchronized(devices) {
            devices[key] = device
            devices.values.toList()
        }
        withContext(Dispatchers.Main) { showScanResults(snapshot) }
    }

    private fun showScanResults(devices: List<DeviceInfo>) {
        adapter.devices.clear()
        adapter.devices.addAll(devices)
        adapter.notifyDataSetChanged()
        findViewById<View>(R.id.ipScanresult).visibility = if (devices.isEmpty()) View.GONE else View.VISIBLE
        findViewById<TextView>(R.id.txtFoundCount).apply {
            visibility = View.VISIBLE
            text = getString(R.string.scan_found, devices.size)
        }
    }

    private fun getSubnet(context: Context): String? {
        return try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val ipAddressInt = wifiManager.connectionInfo.ipAddress
            if (ipAddressInt == 0) return null
            val ipAddress = String.format(
                "%d.%d.%d.%d",
                ipAddressInt and 0xFF,
                ipAddressInt shr 8 and 0xFF,
                ipAddressInt shr 16 and 0xFF,
                ipAddressInt shr 24 and 0xFF
            )
            ipAddress.substringBeforeLast(".") + "."
        } catch (e: Exception) {
            Log.e("SubnetError", "Error getting subnet: ${e.message}", e)
            null
        }
    }

    private fun getMacAddress(ip: String): String? {
        return try {
            val networkInterface = NetworkInterface.getByInetAddress(InetAddress.getByName(ip)) ?: return null
            val macBytes = networkInterface.hardwareAddress ?: return null
            macBytes.joinToString(":") { "%02X".format(it) }
        } catch (e: Exception) {
            null
        }
    }
}
