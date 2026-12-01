package app.byteme

import android.widget.AutoCompleteTextView
import app.byteme.history.InputHistory
import app.byteme.customextensions.applySystemBarsPadding
import android.view.View
import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import app.byteme.customextensions.KeyboardUtils.hideKeyboard
import app.byteme.portcheck.PortCheckClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PortSorgula : AppCompatActivity() {

    private var checkJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_port_sorgula)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        val txtIp: AutoCompleteTextView = findViewById(R.id.txtIp)
        InputHistory.attach(txtIp, InputHistory.Tool.CHECK_PORT)
        val txtPort: EditText = findViewById(R.id.txtPort)
        val btnScanPort: Button = findViewById(R.id.btnScanPort)
        val txtPortResult: TextView = findViewById(R.id.txtPortResult)

        btnScanPort.setOnClickListener {
            hideKeyboard(this)
            if (checkJob?.isActive == true) return@setOnClickListener

            val host = txtIp.text.toString().trim()
            val port = txtPort.text.toString().trim().toIntOrNull()

            if (!Validators.isIpv4OrDomain(host)) {
                showAlertDialog(R.string.title_invalid_input, R.string.error_invalid_ip_or_domain)
                return@setOnClickListener
            }
            if (!Validators.isPort(port)) {
                showAlertDialog(R.string.title_invalid_port, R.string.error_invalid_port)
                return@setOnClickListener
            }

            txtPortResult.setTextColor(getColor(R.color.colorTextPrimary))
            txtPortResult.background = null
            txtPortResult.text = getString(R.string.msg_checking)
            checkJob = lifecycleScope.launch {
                val result = try {
                    withContext(Dispatchers.IO) { PortCheckClient.check(host, port!!) }
                } catch (e: Exception) {
                    null
                }
                when (result) {
                    is PortCheckClient.Result.Checked -> {
                        InputHistory.record(txtIp, InputHistory.Tool.CHECK_PORT, host)
                        txtPortResult.text = getString(if (result.open) R.string.port_open else R.string.port_closed, port)
                        showBadge(txtPortResult, result.open)
                    }
                    is PortCheckClient.Result.Rejected -> {
                        txtPortResult.text = getString(R.string.error_with_message, rejectionText(result.reason))
                        showBadge(txtPortResult, false)
                    }
                    PortCheckClient.Result.NotConfigured -> {
                        txtPortResult.setText(R.string.portcheck_not_configured)
                        showBadge(txtPortResult, false)
                    }
                    null -> {
                        txtPortResult.setText(R.string.portcheck_unreachable)
                        showBadge(txtPortResult, false)
                    }
                }
            }
        }
    }

    private fun rejectionText(reason: String): String = getString(
        when (reason) {
            "rate_limited" -> R.string.portcheck_rate_limited
            "private_address" -> R.string.portcheck_private_address
            "port_not_allowed" -> R.string.portcheck_port_not_allowed
            else -> R.string.error_unknown
        }
    )

    private fun showAlertDialog(@StringRes title: Int, @StringRes message: Int) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.action_ok) { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun showBadge(view: TextView, ok: Boolean) {
        view.setTextColor(getColor(if (ok) R.color.statusOk else R.color.statusBad))
        view.background = ContextCompat.getDrawable(this, R.drawable.bg_soft_box)
        view.backgroundTintList = ColorStateList.valueOf(getColor(if (ok) R.color.statusOkBg else R.color.statusBadBg))
    }
}
