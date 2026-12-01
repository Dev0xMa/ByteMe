package app.byteme

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.byteme.dnslookup.DnsLookup
import app.byteme.httpheaders.HttpHeaders
import app.byteme.myip.MyIp
import app.byteme.myip.MyIpClient
import app.byteme.whois.Whois
import app.byteme.wifiinfo.WifiInfoActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WidgetAdapter : RecyclerView.Adapter<WidgetAdapter.WidgetViewHolder>() {

    private val handler = Handler(Looper.getMainLooper())

    inner class WidgetViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ramGauge: CircularGaugeView = itemView.findViewById(R.id.ramCircularGauge)
        val diskGauge: CircularGaugeView = itemView.findViewById(R.id.diskCircularGauge)
        val batteryGauge: CircularGaugeView = itemView.findViewById(R.id.batteryCircularGauge)

        val timeText: TextView = itemView.findViewById(R.id.timeText)
        val deviceText: TextView = itemView.findViewById(R.id.deviceText)
        val deviceNameText: TextView = itemView.findViewById(R.id.deviceNameText)
        val deviceModelText: TextView = itemView.findViewById(R.id.deviceModelText)
        val systemText: TextView = itemView.findViewById(R.id.systemText)
        val ipText: TextView = itemView.findViewById(R.id.ipText)
        val uptimeText: TextView = itemView.findViewById(R.id.uptimeText)
        val countryText: TextView = itemView.findViewById(R.id.countryText)

        val menuRecyclerView: RecyclerView = itemView.findViewById(R.id.menuRecy)
        val publicIpCard: View = itemView.findViewById(R.id.publicIpCard)
        val publicIpText: TextView = itemView.findViewById(R.id.publicIpText)
        val publicIspText: TextView = itemView.findViewById(R.id.publicIspText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WidgetViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.activity_anasayfa_widget, parent, false)
        return WidgetViewHolder(view)
    }

    override fun onBindViewHolder(holder: WidgetViewHolder, position: Int) {
        val context = holder.itemView.context

        holder.ramGauge.setProgress(getRamUsage(context))
        holder.ramGauge.setLabel(context.getString(R.string.gauge_ram))
        holder.diskGauge.setProgress(getDiskUsage())
        holder.diskGauge.setLabel(context.getString(R.string.gauge_disk))
        holder.batteryGauge.setProgress(getBatteryLevel(context))
        holder.batteryGauge.setLabel(context.getString(R.string.gauge_battery))

        holder.deviceText.text = Build.MANUFACTURER.replaceFirstChar { it.titlecase(Locale.ROOT) }
        holder.deviceNameText.text = Build.DEVICE.replaceFirstChar { it.titlecase(Locale.ROOT) }
        holder.deviceModelText.text = Build.MODEL.replaceFirstChar { it.titlecase(Locale.ROOT) }
        holder.systemText.text = context.getString(R.string.value_android_version, Build.VERSION.RELEASE)
        holder.ipText.text = NetUtils.localIpv4() ?: context.getString(R.string.value_unknown)
        holder.uptimeText.text = getUptimeDetailed(context)
        holder.countryText.text = deviceCountry(context)

        updateTime(holder.timeText)

        val groups = listOf(
            MenuGroup(context.getString(R.string.home_group_network), listOf(
                GridItem("", context.getString(R.string.menu_my_ip), MyIp::class.java),
                GridItem("", context.getString(R.string.menu_wifi_info), WifiInfoActivity::class.java),
                GridItem("", context.getString(R.string.menu_scan_network), IpConfig::class.java),
            )),
            MenuGroup(context.getString(R.string.home_group_test), listOf(
                GridItem("", context.getString(R.string.menu_ping), Ping::class.java),
                GridItem("", context.getString(R.string.menu_traceroute), Tracert::class.java),
                GridItem("", context.getString(R.string.menu_check_port), PortSorgula::class.java),
                GridItem("", context.getString(R.string.menu_port_scanner), PortScanner::class.java),
            )),
            MenuGroup(context.getString(R.string.home_group_lookup), listOf(
                GridItem("", context.getString(R.string.menu_dns_lookup), DnsLookup::class.java),
                GridItem("", context.getString(R.string.menu_whois), Whois::class.java),
                GridItem("", context.getString(R.string.menu_http_headers), HttpHeaders::class.java),
            )),
            MenuGroup(context.getString(R.string.home_group_tools), listOf(
                GridItem("", context.getString(R.string.menu_ip_calculator), IpCalc::class.java),
            )),
        )

        val menuAdapter = GridAdapter(groups) { item ->
            context.startActivity(Intent(context, item.activityClass))
        }
        holder.menuRecyclerView.layoutManager = GridLayoutManager(context, GridAdapter.SPAN_COUNT).apply {
            spanSizeLookup = menuAdapter.spanSizeLookup
        }
        holder.menuRecyclerView.adapter = menuAdapter

        holder.publicIpCard.setOnClickListener {
            if (publicIp == null) loadPublicIp(holder, force = true)
            else context.startActivity(Intent(context, MyIp::class.java))
        }
        loadPublicIp(holder, force = false)
    }

    private fun loadPublicIp(holder: WidgetViewHolder, force: Boolean) {
        val context = holder.itemView.context
        publicIp?.let { showPublicIp(holder, it); return }
        if (!force && publicIpTried) { showPublicIpFailed(holder); return }
        publicIpTried = true
        holder.publicIpText.setText(R.string.home_public_ip_loading)
        holder.publicIspText.visibility = View.GONE
        Thread {
            val result = try { MyIpClient.fetch() } catch (e: Exception) { null }
            handler.post {
                val info = (result as? MyIpClient.Result.Success)?.info
                if (info != null) { publicIp = info; showPublicIp(holder, info) }
                else if (result is MyIpClient.Result.NotConfigured) holder.publicIpCard.visibility = View.GONE
                else showPublicIpFailed(holder)
            }
        }.start()
    }

    private fun showPublicIp(holder: WidgetViewHolder, info: MyIpClient.Info) {
        holder.publicIpText.text = info.ip
        val extra = listOfNotNull(info.isp, info.country).joinToString(" · ")
        holder.publicIspText.text = extra
        holder.publicIspText.visibility = if (extra.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun showPublicIpFailed(holder: WidgetViewHolder) {
        holder.publicIpText.text = "—"
        holder.publicIspText.setText(R.string.home_public_ip_failed)
        holder.publicIspText.visibility = View.VISIBLE
    }

    override fun getItemCount(): Int = 1

    fun onNetworkChanged() {
        publicIp = null
        publicIpTried = false
        notifyItemChanged(0)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        handler.removeCallbacksAndMessages(null)
    }

    private fun deviceCountry(context: Context): String {
        val code = Resources.getSystem().configuration.locales[0].country
        if (code.isBlank()) return context.getString(R.string.value_unknown)
        return Locale("", code).getDisplayCountry(context.resources.configuration.locales[0])
    }

    private fun getRamUsage(context: Context): Float {
        val memoryInfo = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memoryInfo)
        return (memoryInfo.totalMem - memoryInfo.availMem).toFloat() / memoryInfo.totalMem * 100
    }

    private fun getDiskUsage(): Float {
        val statFs = StatFs(Environment.getDataDirectory().path)
        val total = statFs.blockCountLong
        val available = statFs.availableBlocksLong
        return (total - available).toFloat() / total * 100
    }

    private fun getBatteryLevel(context: Context): Float {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).toFloat()
    }

    private fun getUptimeDetailed(context: Context): String {
        val uptime = SystemClock.elapsedRealtime()
        val days = (uptime / (1000L * 60 * 60 * 24)).toInt()
        val hours = (uptime / (1000L * 60 * 60) % 24).toInt()
        val minutes = (uptime / (1000L * 60) % 60).toInt()
        val seconds = (uptime / 1000L % 60).toInt()
        return context.getString(R.string.value_uptime, days, hours, minutes, seconds)
    }

    private fun updateTime(timeTextView: TextView) {
        handler.removeCallbacksAndMessages(null)
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val timeRunnable = object : Runnable {
            override fun run() {
                timeTextView.text = timeFormat.format(Date())
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(timeRunnable)
    }

    private companion object {
        var publicIp: MyIpClient.Info? = null
        var publicIpTried = false
    }
}
