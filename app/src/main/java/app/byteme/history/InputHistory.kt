package app.byteme.history

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import androidx.appcompat.app.AlertDialog
import app.byteme.R
import org.json.JSONArray

object InputHistory {

    enum class Tool(val key: String) {
        PING("ping"), TRACEROUTE("traceroute"), DNS("dns"), WHOIS("whois"),
        HTTP("http"), CHECK_PORT("check_port"), PORT_SCANNER("port_scanner"),
    }

    private const val PREFS = "byteme_history"
    private const val STAR = "★ "
    private const val MANAGE = "⚙ "

    fun load(context: Context, tool: Tool): HistoryList {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return HistoryList(
            recent = prefs.getString("${tool.key}.recent", null).toList(),
            favorites = prefs.getString("${tool.key}.favorites", null).toList().toCollection(LinkedHashSet()),
        )
    }

    private fun save(context: Context, tool: Tool, list: HistoryList) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("${tool.key}.recent", JSONArray(list.recent).toString())
            .putString("${tool.key}.favorites", JSONArray(list.favorites.toList()).toString())
            .apply()
    }

    private fun String?.toList(): List<String> = runCatching {
        val array = JSONArray(this ?: return emptyList())
        (0 until array.length()).map { array.getString(it) }
    }.getOrDefault(emptyList())

    fun record(view: AutoCompleteTextView, tool: Tool, value: String) {
        val context = view.context
        save(context, tool, load(context, tool).add(value))
        refreshAdapter(view, tool)
    }

    @SuppressLint("ClickableViewAccessibility")
    fun attach(view: AutoCompleteTextView, tool: Tool) {
        view.threshold = 1
        refreshAdapter(view, tool)
        view.setOnItemClickListener { parent, _, position, _ ->
            val item = parent.getItemAtPosition(position) as String
            if (item.startsWith(MANAGE)) {
                view.setText("")
                view.error = null
                manage(view, tool)
                return@setOnItemClickListener
            }
            val chosen = item.removePrefix(STAR)
            view.setText(chosen)
            view.setSelection(chosen.length)
        }

        view.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP && view.text.isEmpty() && view.adapter?.count ?: 0 > 0) {
                v.post { if (!view.isPopupShowing) view.showDropDown() }
            }
            false
        }
    }

    private fun refreshAdapter(view: AutoCompleteTextView, tool: Tool) {
        val list = load(view.context, tool)
        val items = list.ordered.map { if (it in list.favorites) STAR + it else it }.toMutableList()
        if (items.isNotEmpty()) items += MANAGE + view.context.getString(R.string.history_manage)
        view.setAdapter(ArrayAdapter(view.context, android.R.layout.simple_dropdown_item_1line, items))
    }

    private fun manage(view: AutoCompleteTextView, tool: Tool) {
        val context = view.context
        val list = load(context, tool)
        if (list.ordered.isEmpty()) {
            AlertDialog.Builder(context)
                .setTitle(R.string.history_title)
                .setMessage(R.string.history_empty)
                .setPositiveButton(R.string.action_ok, null)
                .show()
            return
        }
        val entries = list.ordered
        val labels = entries.map { if (it in list.favorites) STAR + it else it }.toTypedArray()
        AlertDialog.Builder(context)
            .setTitle(R.string.history_title)
            .setItems(labels) { _, which -> entryActions(view, tool, entries[which]) }
            .setNegativeButton(R.string.history_clear) { _, _ ->
                save(context, tool, load(context, tool).clearRecent())
                refreshAdapter(view, tool)
            }
            .setPositiveButton(R.string.action_close, null)
            .show()
    }

    private fun entryActions(view: AutoCompleteTextView, tool: Tool, entry: String) {
        val context = view.context
        val isFavorite = entry in load(context, tool).favorites
        val actions = arrayOf(
            context.getString(R.string.history_use),
            context.getString(if (isFavorite) R.string.history_unfavorite else R.string.history_favorite),
            context.getString(R.string.history_delete),
        )
        AlertDialog.Builder(context)
            .setTitle(entry)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> { view.setText(entry); view.setSelection(entry.length) }
                    1 -> save(context, tool, load(context, tool).toggleFavorite(entry))
                    2 -> save(context, tool, load(context, tool).remove(entry))
                }
                refreshAdapter(view, tool)
            }
            .show()
    }
}
