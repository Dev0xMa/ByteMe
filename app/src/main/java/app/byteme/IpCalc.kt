package app.byteme

import app.byteme.customextensions.applySystemBarsPadding
import android.view.View
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.byteme.customextensions.KeyboardUtils.hideKeyboard
import app.byteme.ipcalc.IpcalcAdapter
import app.byteme.ipcalc.IpcalcResult

class IpCalc : AppCompatActivity() {

    private lateinit var calcAdapter: IpcalcAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ip_calc)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        val ipAddressInput: EditText = findViewById(R.id.ipAddressInput)
        val subnetMaskSpinner: Spinner = findViewById(R.id.subnetMaskSpinner)
        val calculateButton: Button = findViewById(R.id.calculateButton)

        val recyclerView: RecyclerView = findViewById(R.id.ipCalcRecy)
        calcAdapter = IpcalcAdapter(mutableListOf())
        recyclerView.adapter = calcAdapter
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.setOnTouchListener { _, _ ->
            hideKeyboard(this)
            ipAddressInput.clearFocus()
            false
        }

        val options = (1..32).map { "/$it - ${IpCalculator.prefixToMask(it)}" }
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        subnetMaskSpinner.adapter = spinnerAdapter
        subnetMaskSpinner.setSelection(23)

        calculateButton.setOnClickListener {
            hideKeyboard(this)
            ipAddressInput.clearFocus()

            val ipAddress = ipAddressInput.text.toString().trim()
            if (!Validators.isIpv4(ipAddress)) {
                showAlertDialog(R.string.title_invalid_input, R.string.error_invalid_ipv4)
                return@setOnClickListener
            }

            val subnetMask = subnetMaskSpinner.selectedItem.toString().substringAfter(" - ")
            val info = IpCalculator().calculateNetworkInfo(ipAddress, subnetMask)
            calcAdapter.clearResults()
            if (info == null) {
                showAlertDialog(R.string.title_error, R.string.error_invalid_ip_or_mask)
            } else {
                calcAdapter.addResult(
                    IpcalcResult(
                        ip = info.ipAddress,
                        networkaddr = info.networkAddress,
                        broadcastaddr = info.broadcastAddress,
                        iprange = info.usableHostRange,
                        subnet = info.subnetMask,
                        hosts = info.totalHosts.toString()
                    )
                )
            }
        }
    }

    private fun showAlertDialog(@StringRes title: Int, @StringRes message: Int) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.action_ok) { dialog, _ -> dialog.dismiss() }
            .show()
    }
}
