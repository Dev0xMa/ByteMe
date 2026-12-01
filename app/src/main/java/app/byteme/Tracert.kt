package app.byteme

import android.widget.AutoCompleteTextView
import app.byteme.history.InputHistory
import app.byteme.customextensions.applySystemBarsPadding
import android.view.View
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.RecyclerView
import app.byteme.customextensions.KeyboardUtils.hideKeyboard
import app.byteme.tracert.TracerouteAdapter
import app.byteme.tracert.TracerouteParser
import app.byteme.tracert.TracerouteResult
import com.synaptictools.traceroute.TraceRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class Tracert : AppCompatActivity() {

    private lateinit var tracerouteAdapter: TracerouteAdapter
    private var traceJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_tracert)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        val txtTarget: AutoCompleteTextView = findViewById(R.id.txttracert)
        InputHistory.attach(txtTarget, InputHistory.Tool.TRACEROUTE)
        val btnTraceroute: Button = findViewById(R.id.btnTracert)

        txtTarget.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val input = s.toString().trim()
                if (input.isNotEmpty() && !Validators.isIpv4OrDomain(input)) {
                    txtTarget.error = getString(R.string.error_invalid_ip_or_domain)
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        val recyclerView: RecyclerView = findViewById(R.id.recyTraceroute)
        tracerouteAdapter = TracerouteAdapter(mutableListOf())
        recyclerView.adapter = tracerouteAdapter
        recyclerView.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL).apply {
            ContextCompat.getDrawable(this@Tracert, R.drawable.divider_row)?.let { setDrawable(it) }
        })
        recyclerView.layoutManager = LinearLayoutManager(this)

        btnTraceroute.setOnClickListener {
            hideKeyboard(this)
            val target = txtTarget.text.toString().trim()
            if (traceJob?.isActive == true) return@setOnClickListener
            if (Validators.isIpv4OrDomain(target)) {
                tracerouteAdapter.clearResults()
                runTraceroute(target)
                InputHistory.record(txtTarget, InputHistory.Tool.TRACEROUTE, target)
            } else {
                Toast.makeText(this, R.string.error_invalid_ip_or_domain, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun runTraceroute(ipOrHostname: String) {
        if (traceJob?.isActive == true) return
        val parser = TracerouteParser()
        traceJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                TraceRoute.setCallback {
                    update { chunk ->
                        if (chunk == null) return@update
                        val rows = synchronized(parser) { parser.feed(chunk) }.map { hop ->
                            TracerouteResult(
                                hop = hop.number,
                                address = hop.host ?: if (hop.timeouts > 0) TracerouteResult.NO_REPLY else "…",
                                responseTimes = hop.timesMs.map { "$it ms" }
                            )
                        }
                        lifecycleScope.launch(Dispatchers.Main) {
                            tracerouteAdapter.setResults(rows)
                            findViewById<View>(R.id.recyTraceroute).visibility = View.VISIBLE
                        }
                    }
                    failed { code, reason ->
                        Log.e("Traceroute", "Failed with code: $code, reason: $reason")
                    }
                }

                TraceRoute.traceroute(ipOrHostname)

                val reached = synchronized(parser) { parser.reachedDestination() }
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@Tracert,
                        if (reached) R.string.msg_traceroute_reached else R.string.msg_traceroute_completed,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Log.e("Traceroute", "Traceroute failed", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@Tracert,
                        getString(R.string.msg_traceroute_failed, e.message ?: ""),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}
