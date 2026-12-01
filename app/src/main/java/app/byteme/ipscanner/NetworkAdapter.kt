package app.byteme.ipscanner

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import app.byteme.R

class NetworkAdapter(var devices: MutableList<DeviceInfo>) :
    RecyclerView.Adapter<NetworkAdapter.NetworkViewHolder>() {

    var ownIp: String? = null

    inner class NetworkViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: TextView = itemView.findViewById(R.id.scanDeviceIcon)
        val deviceName: TextView = itemView.findViewById(R.id.scanIpDevice)
        val deviceIp: TextView = itemView.findViewById(R.id.scanIpAddress)
        val deviceMac: TextView = itemView.findViewById(R.id.scanMacAddress)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NetworkViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_network_device, parent, false)
        return NetworkViewHolder(view)
    }

    override fun onBindViewHolder(holder: NetworkViewHolder, position: Int) {
        val device = devices[position]
        val notAvailable = holder.itemView.context.getString(R.string.value_not_available)
        holder.icon.text = if (device.ip == ownIp) ICON_PHONE else ICON_DEVICE
        holder.deviceName.text = device.name
        holder.deviceIp.text = device.ip
        holder.deviceIp.visibility = if (device.name == device.ip) View.GONE else View.VISIBLE
        holder.deviceMac.text = device.mac
        holder.deviceMac.visibility = if (device.mac == notAvailable) View.GONE else View.VISIBLE
    }

    override fun getItemCount() = devices.size

    private companion object {
        const val ICON_DEVICE = ""
        const val ICON_PHONE = ""
    }
}
