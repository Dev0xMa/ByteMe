package app.byteme

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

data class GridItem ( val iconUnicode: String, val title: String, val activityClass: Class<*>)

data class MenuGroup(val title: String, val items: List<GridItem>)

class GridAdapter (
    groups: List<MenuGroup>,
    private val onItemClick: (GridItem) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private sealed class Row {
        data class Header(val title: String) : Row()
        data class Item(val item: GridItem, val fullWidth: Boolean) : Row()
    }

    private val rows: List<Row> = groups.filter { it.items.isNotEmpty() }.flatMap { group ->
        listOf(Row.Header(group.title)) + group.items.mapIndexed { i, item ->
            Row.Item(item, fullWidth = group.items.size % 2 == 1 && i == group.items.lastIndex)
        }
    }

    val spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
        override fun getSpanSize(position: Int): Int = when (val row = rows[position]) {
            is Row.Header -> SPAN_COUNT
            is Row.Item -> if (row.fullWidth) SPAN_COUNT else 1
        }
    }

    inner class ItemHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: TextView = view.findViewById(R.id.txtIcon)
        val title: TextView = view.findViewById(R.id.menuTitle)

        fun bind(item: GridItem) {
            icon.text = item.iconUnicode
            title.text = item.title
            itemView.setOnClickListener { onItemClick(item) }
        }
    }

    inner class HeaderHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.groupTitle)
    }

    override fun getItemViewType(position: Int): Int =
        if (rows[position] is Row.Header) TYPE_HEADER else TYPE_ITEM

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(inflater.inflate(R.layout.grid_header, parent, false))
        } else {
            ItemHolder(inflater.inflate(R.layout.grid_menu, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.Header -> (holder as HeaderHolder).title.text = row.title
            is Row.Item -> (holder as ItemHolder).bind(row.item)
        }
    }

    override fun getItemCount(): Int = rows.size

    companion object {
        const val SPAN_COUNT = 2
        private const val TYPE_HEADER = 0
        private const val TYPE_ITEM = 1
    }
}
