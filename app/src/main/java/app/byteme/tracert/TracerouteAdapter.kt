package app.byteme.tracert

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import app.byteme.R
import app.byteme.ping.PingStats

class TracerouteAdapter(private val results: MutableList<TracerouteResult>) :
    RecyclerView.Adapter<TracerouteAdapter.TracerouteViewHolder>() {

    inner class TracerouteViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val txtHop: TextView = view.findViewById(R.id.tracerHopResult)
        val txtAddress: TextView = view.findViewById(R.id.tracertAddressResult)
        val txtTimes: TextView = view.findViewById(R.id.tracertTimeResult)
        val txtAvg: TextView = view.findViewById(R.id.tracertAvgResult)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TracerouteViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.traceroute_item, parent, false)
        return TracerouteViewHolder(view)
    }

    override fun onBindViewHolder(holder: TracerouteViewHolder, position: Int) {
        val result = results[position]
        val context = holder.itemView.context
        holder.txtHop.text = result.hop.toString()
        holder.txtAddress.text = result.address
        holder.txtTimes.text = result.responseTimes.joinToString(" · ")
        holder.txtTimes.visibility = if (result.responseTimes.isEmpty()) View.GONE else View.VISIBLE

        val times = result.responseTimes.mapNotNull { it.removeSuffix(" ms").toDoubleOrNull() }
        val noReply = result.address == TracerouteResult.NO_REPLY
        if (times.isEmpty() && !noReply) {
            holder.txtAvg.visibility = View.GONE
            return
        }
        val avg = times.takeIf { it.isNotEmpty() }?.average()
        holder.txtAvg.visibility = View.VISIBLE
        holder.txtAvg.text = avg?.let { context.getString(R.string.value_ms, Math.round(it)) }
            ?: context.getString(R.string.traceroute_no_reply)
        val (fg, bg) = when (PingStats.level(avg)) {
            PingStats.Level.GOOD -> R.color.statusOk to R.color.statusOkBg
            PingStats.Level.SLOW -> R.color.statusWarn to R.color.statusWarnBg
            PingStats.Level.BAD -> R.color.statusBad to R.color.statusBadBg
        }
        holder.txtAvg.setTextColor(ContextCompat.getColor(context, fg))
        holder.txtAvg.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, bg))
    }

    override fun getItemCount() = results.size

    fun addResult(result: TracerouteResult) {
        results.add(result)
        notifyItemInserted(results.size - 1)
    }

    fun setResults(newResults: List<TracerouteResult>) {
        results.clear()
        results.addAll(newResults)
        notifyDataSetChanged()
    }

    fun clearResults() {
        results.clear()
        notifyDataSetChanged()
    }
}
