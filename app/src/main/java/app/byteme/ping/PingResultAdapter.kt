package app.byteme.ping

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import app.byteme.R

class PingResultAdapter(private val results: MutableList<PingResult>) :
    RecyclerView.Adapter<PingResultAdapter.PingViewHolder>() {

    inner class PingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val txtIp: TextView = view.findViewById(R.id.pingIpResult)
        val txtDetail: TextView = view.findViewById(R.id.pingDetailResult)
        val txtTime: TextView = view.findViewById(R.id.pingTimeResult)
    }

    val items: List<PingResult> get() = results

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PingViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.ping_result, parent, false)
        return PingViewHolder(view)
    }

    override fun onBindViewHolder(holder: PingViewHolder, position: Int) {
        val result = results[position]
        val context = holder.itemView.context
        val ms = PingStats.millis(result)

        holder.txtIp.text = "#${position + 1} · ${result.ip}"
        holder.txtDetail.text = if (ms != null) {
            context.getString(R.string.ping_row_detail, result.ttl, result.bytes)
        } else {
            result.time
        }

        holder.txtTime.text = if (ms != null) result.time else context.getString(R.string.ping_no_reply)
        val (fg, bg) = when (PingStats.level(ms)) {
            PingStats.Level.GOOD -> R.color.statusOk to R.color.statusOkBg
            PingStats.Level.SLOW -> R.color.statusWarn to R.color.statusWarnBg
            PingStats.Level.BAD -> R.color.statusBad to R.color.statusBadBg
        }
        holder.txtTime.setTextColor(ContextCompat.getColor(context, fg))
        holder.txtTime.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, bg))
    }

    override fun getItemCount() = results.size

    fun addResult(result: PingResult) {
        results.add(result)
        notifyItemInserted(results.size - 1)
    }

    fun clearResults() {
        val count = results.size
        results.clear()
        notifyItemRangeRemoved(0, count)
    }
}
