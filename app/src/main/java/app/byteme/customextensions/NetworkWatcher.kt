package app.byteme.customextensions

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import app.byteme.NetUtils

fun LifecycleOwner.watchNetworkChanges(context: Context, onChange: () -> Unit) {
    val connectivity = context.applicationContext
        .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val main = Handler(Looper.getMainLooper())
    var lastIp: String? = NetUtils.localIpv4()

    val check = Runnable {
        val ip = NetUtils.localIpv4()
        if (ip != lastIp) {
            lastIp = ip
            onChange()
        }
    }

    val schedule: () -> Unit = { main.removeCallbacks(check); main.postDelayed(check, SETTLE_MS) }

    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { schedule() }
        override fun onLost(network: Network) { schedule() }
        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) { schedule() }
    }

    lifecycle.addObserver(object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            try { connectivity.registerDefaultNetworkCallback(callback) } catch (_: Exception) { }

            schedule()
        }

        override fun onStop(owner: LifecycleOwner) {
            main.removeCallbacks(check)
            try { connectivity.unregisterNetworkCallback(callback) } catch (_: Exception) { }
        }
    })
}

private const val SETTLE_MS = 800L
