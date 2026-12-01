package app.byteme

import android.widget.AutoCompleteTextView
import app.byteme.history.InputHistory
import app.byteme.customextensions.applySystemBarsPadding
import android.view.View
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.lifecycleScope
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.byteme.customextensions.CustomIndicator
import app.byteme.customextensions.KeyboardUtils.hideKeyboard
import app.byteme.ping.PingParser
import app.byteme.ping.PingResult
import app.byteme.ping.PingResultAdapter
import app.byteme.ping.PingStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class Ping : AppCompatActivity() {

    private lateinit var customIndicator: CustomIndicator
    private lateinit var pingAdapter: PingResultAdapter
    private var isUnlimitedPing = false
    private var pingJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ping)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        val constraintLayout = findViewById<ConstraintLayout>(R.id.main)
        customIndicator = CustomIndicator(this, constraintLayout)

        val recyclerView: RecyclerView = findViewById(R.id.recyResult)
        pingAdapter = PingResultAdapter(mutableListOf())
        recyclerView.adapter = pingAdapter
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL).apply {
            ContextCompat.getDrawable(this@Ping, R.drawable.divider_row)?.let { setDrawable(it) }
        })

        val txtPing: AutoCompleteTextView = findViewById(R.id.txtping)
        InputHistory.attach(txtPing, InputHistory.Tool.PING)
        val btnPing: Button = findViewById(R.id.btnPing)
        val txtTime: EditText = findViewById(R.id.txtTime)
        val txtLimit: EditText = findViewById(R.id.txtLimit)
        val swtchUnlimited: Switch = findViewById(R.id.switchUnlimited)
        val btnStopPing: Button = findViewById(R.id.stopPing)

        val clearInputFocus = {
            hideKeyboard(this)
            txtPing.clearFocus()
            txtTime.clearFocus()
            txtLimit.clearFocus()
        }
        constraintLayout.setOnTouchListener { _, _ -> clearInputFocus(); false }
        recyclerView.setOnTouchListener { _, _ -> clearInputFocus(); false }

        swtchUnlimited.setOnCheckedChangeListener { _, isChecked ->
            isUnlimitedPing = isChecked
            txtLimit.isEnabled = !isChecked
            txtLimit.setText(if (isChecked) "∞" else "5")
            clearInputFocus()
        }

        txtPing.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val input = s.toString().trim()
                if (input.isNotEmpty() && !Validators.isIpv4OrDomain(input)) {
                    txtPing.error = getString(R.string.error_invalid_ip_or_domain)
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnPing.setOnClickListener {
            clearInputFocus()
            val input = txtPing.text.toString().trim()
            val timeout = txtTime.text.toString().toIntOrNull() ?: 1000
            val limit = if (isUnlimitedPing) -1 else txtLimit.text.toString().toIntOrNull() ?: 5

            when {
                !Validators.isIpv4OrDomain(input) ->
                    showAlertDialog(R.string.title_invalid_input, getString(R.string.error_invalid_ip_or_domain))
                timeout <= 0 ->
                    showAlertDialog(R.string.title_invalid_timeout, getString(R.string.error_invalid_timeout))
                !isUnlimitedPing && (limit <= 0 || limit > 1000) ->
                    showAlertDialog(R.string.title_invalid_limit, getString(R.string.error_invalid_limit))
                else -> {
                    customIndicator.show()
                    pingAdapter.clearResults()
                    updateSummary()
                    pingJob?.cancel()
                    pingJob = startPing(input, timeout, limit)
                    InputHistory.record(txtPing, InputHistory.Tool.PING, input)
                }
            }
        }

        btnStopPing.setOnClickListener {
            if (pingJob?.isActive == true) {
                customIndicator.hide()
                pingJob?.cancel()
                showAlertDialog(R.string.title_ping_stopped, getString(R.string.msg_ping_stopped))
            } else {
                showAlertDialog(R.string.title_no_active_ping, getString(R.string.msg_no_active_ping))
            }
        }
        customIndicator.hide()
    }

    private fun showAlertDialog(@StringRes title: Int, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.action_ok) { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun startPing(target: String, timeout: Int, limit: Int): Job {
        return lifecycleScope.launch(Dispatchers.IO) {
            val waitSeconds = ((timeout + 999) / 1000).coerceAtLeast(1)
            val timedOut = getString(R.string.ping_timed_out)
            val failed = getString(R.string.ping_failed)
            var process: Process? = null
            try {
                var attempt = 0
                while (isActive && (limit == -1 || attempt < limit)) {
                    attempt++
                    process = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "$waitSeconds", target)
                        .start()
                    val outputLines = process.inputStream.bufferedReader().readLines()
                    val errorLines = process.errorStream.bufferedReader().readLines()
                    process.waitFor()

                    val results = outputLines.mapNotNull { PingParser.parse(it, timedOut) }.toMutableList()
                    errorLines.filter { it.isNotBlank() }.forEach { errorLine ->
                        results.add(PingResult(ip = target, bytes = "0", icmpSeq = "$attempt", ttl = "N/A", time = "$failed: $errorLine"))
                    }
                    if (results.isEmpty()) {
                        results.add(PingResult(ip = target, bytes = "0", icmpSeq = "$attempt", ttl = "N/A", time = timedOut))
                    }

                    withContext(Dispatchers.Main) {
                        results.forEach { pingAdapter.addResult(it) }
                        updateSummary()
                        scrollToBottom()
                    }

                    if (limit == -1 || attempt < limit) delay(1000)
                }

                withContext(Dispatchers.Main) {
                    customIndicator.hide()
                    showAlertDialog(R.string.title_ping_completed, getString(R.string.msg_ping_completed))
                }
            } catch (e: CancellationException) {
                process?.destroy()
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    customIndicator.hide()
                    showAlertDialog(R.string.title_error, e.message ?: getString(R.string.error_unknown))
                }
            }
        }
    }

    private fun updateSummary() {
        val hasResults = pingAdapter.itemCount > 0
        findViewById<View>(R.id.pingSummary).visibility = if (hasResults) View.VISIBLE else View.GONE
        findViewById<View>(R.id.recyResult).visibility = if (hasResults) View.VISIBLE else View.GONE
        val summary = PingStats.summarize(pingAdapter.items)
        findViewById<TextView>(R.id.pingAvg).text =
            summary.averageMs?.let { getString(R.string.value_ms, Math.round(it)) } ?: "—"
        findViewById<TextView>(R.id.pingLoss).text = getString(R.string.ping_loss_value, summary.lossPercent)
    }

    private fun scrollToBottom() {
        val recyclerView: RecyclerView = findViewById(R.id.recyResult)
        recyclerView.post {
            if (pingAdapter.itemCount > 0) {
                recyclerView.smoothScrollToPosition(pingAdapter.itemCount - 1)
            }
        }
    }
}
