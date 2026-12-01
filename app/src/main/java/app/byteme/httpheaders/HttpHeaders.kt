package app.byteme.httpheaders

import android.widget.AutoCompleteTextView
import app.byteme.history.InputHistory
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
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
import app.byteme.customextensions.hideWhenEmpty
import app.byteme.customextensions.KeyboardUtils.hideKeyboard
import app.byteme.customextensions.applySystemBarsPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HttpHeaders : AppCompatActivity() {

    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private var job: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_http_headers)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        val input: AutoCompleteTextView = findViewById(R.id.txtUrl)
        InputHistory.attach(input, InputHistory.Tool.HTTP)
        content = findViewById(R.id.infoRows)
        content.hideWhenEmpty()
        status = findViewById(R.id.statusText)

        findViewById<Button>(R.id.btnCheck).setOnClickListener { check(input) }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) { check(input); true } else false
        }
    }

    private fun check(input: AutoCompleteTextView) {
        hideKeyboard(this)
        if (job?.isActive == true) return
        val url = HttpHeaderClient.normalize(input.text.toString())
        if (url == null) {
            input.error = getString(R.string.error_invalid_url)
            return
        }
        content.removeAllViews()
        status.setText(R.string.msg_checking)

        job = lifecycleScope.launch {
            val result = try {
                withContext(Dispatchers.IO) { HttpHeaderClient.fetch(url) }
            } catch (e: Exception) {
                status.text = getString(R.string.http_failed, e.message ?: e.javaClass.simpleName)
                return@launch
            }
            status.text = ""
            InputHistory.record(input, InputHistory.Tool.HTTP, input.text.toString().trim())
            show(result)
        }
    }

    private fun show(result: HttpHeaderClient.Result) {
        if (result.redirects.isNotEmpty()) {
            section(R.string.http_redirects)
            result.redirects.forEach { hop -> row("${hop.code} ${hop.message}".trim(), hop.url) }
            row(getString(R.string.http_final), result.finalUrl)
        }

        section(R.string.http_response)
        row(getString(R.string.http_status), "${result.code} ${result.message}".trim())
        row(getString(R.string.http_protocol), listOfNotNull(result.protocol, result.tlsVersion).joinToString(" · "))
        row(getString(R.string.http_time), getString(R.string.value_ms, result.millis))

        section(R.string.http_security)
        val isHttps = result.finalUrl.startsWith("https://")
        SecurityHeaders.evaluate(result.headers, isHttps).forEach { (name, present) ->
            row(name, getString(if (present) R.string.http_present else R.string.http_missing),
                color = getColor(if (present) R.color.statusOk else R.color.statusBad))
        }

        section(R.string.http_headers)
        result.headers.forEach { (name, value) -> row(name, value) }
    }

    private fun section(@StringRes title: Int) {
        content.addView(TextView(this).apply {
            setText(title)
            setTextColor(getColor(R.color.colorPrimary))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(16), 0, dp(4))
        })
    }

    private fun row(label: String, value: String, color: Int? = null) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_info_row, content, false)
        row.findViewById<TextView>(R.id.rowLabel).text = label
        row.findViewById<TextView>(R.id.rowValue).apply {
            text = value
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextIsSelectable(true)
            color?.let { setTextColor(it) }
        }
        content.addView(row)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
