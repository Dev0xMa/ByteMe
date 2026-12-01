package app.byteme.dnslookup

import android.widget.AutoCompleteTextView
import app.byteme.history.InputHistory
import app.byteme.customextensions.applySystemBarsPadding
import android.view.View
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import app.byteme.R
import app.byteme.customextensions.KeyboardUtils.hideKeyboard
import org.xbill.DNS.ExtendedResolver
import org.xbill.DNS.Lookup
import kotlin.concurrent.thread

class DnsLookup : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_dns_lookup)
        findViewById<View>(R.id.main).applySystemBarsPadding()

        val domainInput = findViewById<AutoCompleteTextView>(R.id.domainInput)
        InputHistory.attach(domainInput, InputHistory.Tool.DNS)
        val btnDnsLookup = findViewById<Button>(R.id.btnDnsLookup)
        val resultText = findViewById<TextView>(R.id.resultText)
        val recordTypeSpinner = findViewById<Spinner>(R.id.recordTypeSpinner)

        val recordTypes = listOf("A", "AAAA", "MX", "TXT", "CNAME", "NS")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, recordTypes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        recordTypeSpinner.adapter = adapter

        btnDnsLookup.setOnClickListener {
            hideKeyboard(this)
            val domain = domainInput.text.toString().trim()
            val selectedRecordType = recordTypeSpinner.selectedItem.toString()

            if (domain.isNotEmpty() && isValidDomain(domain)) {
                if (isInternetAvailable(this@DnsLookup)) {
                    val recordType = getRecordType(selectedRecordType)
                    InputHistory.record(domainInput, InputHistory.Tool.DNS, domain)
                    dnsLookupWithGoogleDns(domain, recordType) { result ->
                        runOnUiThread {
                            resultText.text = result
                        }
                    }
                } else {
                    Toast.makeText(this, R.string.error_no_internet, Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, R.string.error_invalid_domain, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun isInternetAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val nw      = connectivityManager.activeNetwork ?: return false
            val actNw = connectivityManager.getNetworkCapabilities(nw) ?: return false
            return when {
                actNw.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
                actNw.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
                actNw.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
                actNw.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> true
                else -> false
            }
        } else {
            return connectivityManager.activeNetworkInfo?.isConnected ?: false
        }
    }

    private fun dnsLookupWithGoogleDns(domain: String, recordType: Int, callback: (String) -> Unit) {
        thread {
            try {
                val resolver = ExtendedResolver(arrayOf("8.8.8.8", "8.8.4.4"))
                resolver.setPort(53)
                val lookup = Lookup(domain, recordType)
                lookup.setResolver(resolver)
                val result = lookup.run()

                if (lookup.result == Lookup.SUCCESSFUL) {
                    callback(result.joinToString("\n") { it.toString() })
                } else {
                    callback(getString(R.string.dns_failed, lookup.errorString))
                    Log.d("dnserror", "Error: ${lookup.errorString}")
                }
            } catch (e: Exception) {
                callback(getString(R.string.error_with_message, e.message ?: ""))
                Log.d("dnserror", "Error: ${e.message}")
            }
        }
    }

    private fun isValidDomain(domain: String): Boolean {
        val regex = "^(?!-)[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*(\\.[A-Za-z]{2,})\$".toRegex()
        return domain.matches(regex)
    }

    private fun getRecordType(type: String): Int {
        return when (type.uppercase()) {
            "A" -> 1
            "AAAA" -> 28
            "MX" -> 15
            "TXT" -> 16
            "CNAME" -> 5
            "NS" -> 2
            else -> 1
        }
    }
}
