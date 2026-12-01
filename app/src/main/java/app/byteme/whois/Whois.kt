package app.byteme.whois

import android.widget.AutoCompleteTextView
import app.byteme.history.InputHistory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import app.byteme.R
import app.byteme.Validators
import app.byteme.customextensions.hideWhenEmpty
import app.byteme.customextensions.KeyboardUtils.hideKeyboard
import app.byteme.customextensions.applySystemBarsPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class Whois : AppCompatActivity() {

    private lateinit var rows: LinearLayout
    private lateinit var status: TextView
    private lateinit var btnRaw: TextView
    private lateinit var rawText: TextView
    private var job: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_whois)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        val input: AutoCompleteTextView = findViewById(R.id.txtQuery)
        InputHistory.attach(input, InputHistory.Tool.WHOIS)
        rows = findViewById(R.id.infoRows)
        rows.hideWhenEmpty()
        status = findViewById(R.id.statusText)
        btnRaw = findViewById(R.id.btnRaw)
        rawText = findViewById(R.id.rawText)

        btnRaw.setOnClickListener {
            val show = rawText.visibility != View.VISIBLE
            rawText.visibility = if (show) View.VISIBLE else View.GONE
            btnRaw.setText(if (show) R.string.whois_hide_raw else R.string.whois_show_raw)
        }
        findViewById<Button>(R.id.btnLookup).setOnClickListener { lookup(input) }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { lookup(input); true } else false
        }
    }

    private fun lookup(input: AutoCompleteTextView) {
        hideKeyboard(this)
        if (job?.isActive == true) return
        val query = input.text.toString().trim()
            .removePrefix("https://").removePrefix("http://").substringBefore('/')
        if (!Validators.isIpv4OrDomain(query)) {
            input.error = getString(R.string.error_invalid_ip_or_domain)
            return
        }
        rows.removeAllViews()
        rawText.text = ""
        rawText.visibility = View.GONE
        btnRaw.visibility = View.GONE
        btnRaw.setText(R.string.whois_show_raw)
        status.setText(R.string.msg_checking)

        job = lifecycleScope.launch {
            val result = try {
                withContext(Dispatchers.IO) { WhoisClient.lookup(query) }
            } catch (e: Exception) {
                null
            }
            if (result == null) {
                status.setText(R.string.whois_failed)
                return@launch
            }
            status.text = getString(R.string.whois_source, result.source)
            InputHistory.record(input, InputHistory.Tool.WHOIS, query)
            if (result.fields.isEmpty()) {
                addRow(R.string.whois_result, getString(R.string.whois_no_summary))
            }
            result.fields.forEach { (field, value) -> addRow(label(field), value) }
            rawText.text = result.raw
            btnRaw.visibility = if (result.raw.isNotBlank()) View.VISIBLE else View.GONE
        }
    }

    @StringRes
    private fun label(field: WhoisField): Int = when (field) {
        WhoisField.DOMAIN -> R.string.whois_domain
        WhoisField.REGISTRAR -> R.string.whois_registrar
        WhoisField.CREATED -> R.string.whois_created
        WhoisField.UPDATED -> R.string.whois_updated
        WhoisField.EXPIRES -> R.string.whois_expires
        WhoisField.STATUS -> R.string.whois_status
        WhoisField.NAME_SERVERS -> R.string.whois_name_servers
        WhoisField.NETWORK -> R.string.whois_network
        WhoisField.RANGE -> R.string.whois_range
        WhoisField.ORGANIZATION -> R.string.whois_organization
        WhoisField.COUNTRY -> R.string.label_country
        WhoisField.HANDLE -> R.string.whois_handle
    }

    private fun addRow(@StringRes label: Int, value: String) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_info_row, rows, false)
        row.findViewById<TextView>(R.id.rowLabel).setText(label)
        row.findViewById<TextView>(R.id.rowValue).apply {
            text = value
            setTextIsSelectable(true)
        }
        rows.addView(row)
    }
}
