package app.byteme

import android.widget.AutoCompleteTextView
import app.byteme.history.InputHistory
import app.byteme.customextensions.applySystemBarsPadding
import android.view.View
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import app.byteme.customextensions.KeyboardUtils.hideKeyboard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.random.Random

class PortScanner : AppCompatActivity() {

    companion object {
        private const val MIN_DELAY_MS = 3000L
        private const val MAX_DELAY_MS = 6000L
        private const val CONNECT_TIMEOUT_MS = 800
        private const val MAX_PORTS_PER_SCAN = 1000
    }

    private var scanJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_port_scanner)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        val txtIp: AutoCompleteTextView = findViewById(R.id.txtIp)
        InputHistory.attach(txtIp, InputHistory.Tool.PORT_SCANNER)
        val txtStartPort: EditText = findViewById(R.id.txtStartPort)
        val txtEndPort: EditText = findViewById(R.id.txtEndPort)
        val btnScanPorts: Button = findViewById(R.id.btnScanPorts)
        val txtPortResult: TextView = findViewById(R.id.txtPortResult)
        txtPortResult.movementMethod = ScrollingMovementMethod()

        btnScanPorts.setOnClickListener {
            hideKeyboard(this)

            if (scanJob?.isActive == true) {
                scanJob?.cancel()
                return@setOnClickListener
            }

            val ipAddress = txtIp.text.toString().trim()
            val startPort = txtStartPort.text.toString().trim().toIntOrNull()
            val endPort = txtEndPort.text.toString().trim().toIntOrNull()

            when {
                !Validators.isIp(ipAddress) ->
                    showAlertDialog(getString(R.string.error_invalid_ip))
                !Validators.isPort(startPort) || !Validators.isPort(endPort) || startPort!! > endPort!! ->
                    showAlertDialog(getString(R.string.error_invalid_port_range))
                endPort - startPort + 1 > MAX_PORTS_PER_SCAN ->
                    showAlertDialog(getString(R.string.error_range_too_large, MAX_PORTS_PER_SCAN))
                else -> {
                    txtPortResult.text = ""
                    scanJob = startScan(ipAddress, startPort, endPort, txtPortResult, btnScanPorts)
                    InputHistory.record(txtIp, InputHistory.Tool.PORT_SCANNER, ipAddress)
                }
            }
        }
    }

    private fun startScan(
        ip: String,
        startPort: Int,
        endPort: Int,
        output: TextView,
        button: Button
    ): Job = lifecycleScope.launch {
        val ports = (startPort..endPort).shuffled()
        val openPorts = mutableListOf<Int>()
        button.setText(R.string.action_stop)
        output.append(getString(R.string.scan_started, ports.size, ip) + "\n")

        try {
            ports.forEachIndexed { index, port ->
                val open = withContext(Dispatchers.IO) { isPortOpen(ip, port, CONNECT_TIMEOUT_MS) }
                if (open) openPorts.add(port)
                val status = getString(if (open) R.string.port_open else R.string.port_closed, port)
                output.append("[${index + 1}/${ports.size}] $status\n")

                if (index < ports.lastIndex && isActive) {
                    delay(Random.nextLong(MIN_DELAY_MS, MAX_DELAY_MS + 1))
                }
            }
            output.append("\n" + getString(R.string.scan_completed) + "\n")
        } finally {
            val summary = if (openPorts.isEmpty()) getString(R.string.scan_no_open_ports)
            else getString(R.string.scan_open_ports, openPorts.sorted().joinToString(", "))
            output.append(summary + "\n")
            button.setText(R.string.btn_scan_ports)
        }
    }

    private fun isPortOpen(ip: String, port: Int, timeout: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeout)
                true
            }
        } catch (e: IOException) {
            false
        }
    }

    private fun showAlertDialog(message: String) {
        AlertDialog.Builder(this)
            .setTitle(R.string.title_invalid_input)
            .setMessage(message)
            .setPositiveButton(R.string.action_ok) { dialog, _ -> dialog.dismiss() }
            .show()
    }
}
