package com.zainvpn.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CompoundButton
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * ZAINVPN - Edit Config Xray
 *
 * Sengaja ditulis defensif:
 *  - tidak memakai lateinit untuk widget (hindari crash jika id tidak ditemukan)
 *  - tidak memakai lambda indexOfFirst
 *  - setiap findViewById dicek null
 */
class MainActivity : AppCompatActivity() {

    private var prefs: android.content.SharedPreferences? = null

    private var edUuid: EditText? = null
    private var swSlowDns: CompoundButton? = null
    private var groupSlowDns: LinearLayout? = null
    private var spDnsType: Spinner? = null
    private var edNs: EditText? = null
    private var edPubkey: EditText? = null
    private var cbCustomResolver: CheckBox? = null
    private var edResolver: EditText? = null

    private var spNetwork: Spinner? = null
    private var spSecurity: Spinner? = null
    private var groupWs: LinearLayout? = null
    private var edPath: EditText? = null
    private var edHost: EditText? = null
    private var edAddress: EditText? = null
    private var edPort: EditText? = null

    private val dnsTypes = arrayOf("1F", "4G", "DTLS")
    private val networks = arrayOf("WS", "TCP", "GRPC", "DNS")
    private val securities = arrayOf("None", "TLS")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            setContentView(R.layout.activity_main)
        } catch (t: Throwable) {
            android.util.Log.e("ZAINVPN", "setContentView gagal", t)
            finish()
            return
        }

        prefs = getSharedPreferences("zainvpn", MODE_PRIVATE)
        val p = prefs

        edUuid           = findViewById(R.id.edUuid)
        swSlowDns        = findViewById(R.id.swSlowDns)
        groupSlowDns     = findViewById(R.id.groupSlowDns)
        spDnsType        = findViewById(R.id.spDnsType)
        edNs             = findViewById(R.id.edNs)
        edPubkey         = findViewById(R.id.edPubkey)
        cbCustomResolver = findViewById(R.id.cbCustomResolver)
        edResolver       = findViewById(R.id.edResolver)

        spNetwork        = findViewById(R.id.spNetwork)
        spSecurity       = findViewById(R.id.spSecurity)
        groupWs          = findViewById(R.id.groupWs)
        edPath           = findViewById(R.id.edPath)
        edHost           = findViewById(R.id.edHost)
        edAddress        = findViewById(R.id.edAddress)
        edPort           = findViewById(R.id.edPort)

        spDnsType?.let { bindSpinner(it, dnsTypes, p?.getString("dns_type", "1F")) }
        spNetwork?.let { bindSpinner(it, networks, p?.getString("network", "WS")) }
        spSecurity?.let { bindSpinner(it, securities, p?.getString("security", "None")) }

        edUuid?.setText(p?.getString("uuid", ""))
        edNs?.setText(p?.getString("ns_domain", ""))
        edPubkey?.setText(p?.getString("public_key", ""))
        edResolver?.setText(p?.getString("resolver", "auto"))
        edPath?.setText(p?.getString("path", "/vmess"))
        edHost?.setText(p?.getString("host", ""))
        edAddress?.setText(p?.getString("address", ""))
        edPort?.setText(p?.getString("port", "443"))

        swSlowDns?.isChecked = p?.getBoolean("slowdns", true) ?: true
        cbCustomResolver?.isChecked = p?.getBoolean("custom_resolver", true) ?: true

        swSlowDns?.setOnCheckedChangeListener { _, isOn -> applyVisibility(isOn) }
        cbCustomResolver?.setOnCheckedChangeListener { _, isOn ->
            edResolver?.isEnabled = isOn
            edResolver?.alpha = if (isOn) 1f else 0.4f
        }
        spNetwork?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val net = if (pos in networks.indices) networks[pos] else "WS"
                groupWs?.visibility = if (net == "DNS") View.GONE else View.VISIBLE
            }
            override fun onNothingSelected(a: AdapterView<*>?) {}
        }

        applyVisibility(swSlowDns?.isChecked ?: true)
        edResolver?.isEnabled = cbCustomResolver?.isChecked ?: true

        findViewById<Button>(R.id.btnConnect)?.setOnClickListener { onConnect() }
    }

    private fun bindSpinner(sp: Spinner, items: Array<String>, value: String?) {
        try {
            val a = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)
            a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            sp.adapter = a
            var idx = -1
            var i = 0
            while (i < items.size) {
                if (items[i].equals(value, ignoreCase = true)) { idx = i; break }
                i++
            }
            if (idx >= 0) sp.setSelection(idx)
        } catch (t: Throwable) {
            android.util.Log.e("ZAINVPN", "bindSpinner gagal", t)
        }
    }

    private fun applyVisibility(slowDns: Boolean) {
        groupSlowDns?.visibility = if (slowDns) View.VISIBLE else View.GONE
        if (slowDns) {
            val idx = networks.indexOf("DNS")
            if (idx >= 0) spNetwork?.setSelection(idx)
            groupWs?.visibility = View.GONE
        } else {
            groupWs?.visibility = View.VISIBLE
        }
    }

    private fun onConnect() {
        if (!validate()) return
        save()
        try {
            ContextCompat.startForegroundService(this, Intent(this, PushService::class.java))
            Toast.makeText(this, "ZAINVPN: config disimpan", Toast.LENGTH_SHORT).show()
        } catch (t: Throwable) {
            android.util.Log.e("ZAINVPN", "gagal start service", t)
            Toast.makeText(this, "Gagal memulai service", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toast(m: String): Boolean {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
        return false
    }

    private fun validate(): Boolean {
        val slow = swSlowDns?.isChecked ?: true
        if ((edUuid?.text?.toString() ?: "").isBlank()) return toast("UUID wajib diisi")
        if (slow) {
            if ((edNs?.text?.toString() ?: "").isBlank()) return toast("NS (Nameserver) wajib diisi")
            if ((edPubkey?.text?.toString() ?: "").isBlank()) return toast("Kunci publik server wajib diisi")
        } else {
            if ((edAddress?.text?.toString() ?: "").isBlank()) return toast("Address wajib diisi")
            if ((edPort?.text?.toString() ?: "").isBlank()) return toast("Port wajib diisi")
        }
        return true
    }

    private fun save() {
        prefs?.edit()
            ?.putString("uuid", edUuid?.text?.toString()?.trim() ?: "")
            ?.putBoolean("slowdns", swSlowDns?.isChecked ?: true)
            ?.putString("dns_type", spDnsType?.selectedItem?.toString() ?: "1F")
            ?.putString("ns_domain", edNs?.text?.toString()?.trim() ?: "")
            ?.putString("public_key", edPubkey?.text?.toString()?.trim() ?: "")
            ?.putBoolean("custom_resolver", cbCustomResolver?.isChecked ?: true)
            ?.putString("resolver", edResolver?.text?.toString()?.trim() ?: "auto")
            ?.putString("network", spNetwork?.selectedItem?.toString() ?: "WS")
            ?.putString("security", spSecurity?.selectedItem?.toString() ?: "None")
            ?.putString("path", edPath?.text?.toString()?.trim() ?: "/vmess")
            ?.putString("host", edHost?.text?.toString()?.trim() ?: "")
            ?.putString("address", edAddress?.text?.toString()?.trim() ?: "")
            ?.putString("port", edPort?.text?.toString()?.trim() ?: "443")
            ?.apply()
    }
}