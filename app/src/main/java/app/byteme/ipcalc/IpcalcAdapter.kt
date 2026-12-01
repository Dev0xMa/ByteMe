package app.byteme.ipcalc

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import app.byteme.R

class IpcalcAdapter (private val results: MutableList<IpcalcResult>) :
RecyclerView.Adapter<IpcalcAdapter.IpcalcViewHolder>() {

    inner class IpcalcViewHolder(view: View) : RecyclerView.ViewHolder(view)  {
        val txtip: TextView = view.findViewById(R.id.calcIp)
        val txtNetwork: TextView = view.findViewById(R.id.calcnetwork)
        val txtBroadcast: TextView = view.findViewById(R.id.calcbroadcast)
        val txtRange: TextView = view.findViewById(R.id.calcIprange)
        val txtSubnet: TextView = view.findViewById(R.id.calcSubnet)
        val txtHosts: TextView = view.findViewById(R.id.calcHost)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IpcalcViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.ipcalc_item, parent, false)
        return IpcalcViewHolder(view)
    }

    override fun onBindViewHolder(holder: IpcalcViewHolder, position: Int) {
        val result = results[position]
        holder.txtip.text = result.ip
        holder.txtNetwork.text = result.networkaddr
        holder.txtBroadcast.text = result.broadcastaddr
        holder.txtRange.text = result.iprange
        holder.txtSubnet.text = result.subnet
        holder.txtHosts.text = result.hosts
    }

    override fun getItemCount() = results.size

    fun addResult(result: IpcalcResult) {
        results.add(result)
        notifyItemInserted(results.size - 1)
    }

    fun clearResults() {
        results.clear()
        notifyDataSetChanged()
    }
}
