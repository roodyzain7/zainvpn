package com.zainvpn.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * ZAINVPN - Edit Config Xray
 *
 * Struktur mengikuti 1FTunnel:
 *   UUID
 *   Transport: [x] SlowDNS
 *     - Tipe DNS (1F / 4G / DTLS)
 *     - NS (Nameserver)
 *     - Kunci publik server
 *     - [x] setel resolver sendiri -> DNS resolver (auto)
 *   Jaringan (WS / TCP / GRPC / DNS)
 *   Keamanan (None / TLS)
 *   Path, Host header, Address, Port
 */
class MainActivity : AppCompatActivity() {

    private lateinit var prefs: android.content.SharedPreferences

    private lateinit var edUuid: EditText
    private lateinit var swSlowDns: Switch
    private lateinit var groupSlowDns: LinearLayout
    private lateinit var spDnsType: Spinner
    private lateinit var edNs: EditText
    private lateinit var edPubkey: EditText
    private lateinit var cbCustomResolver: CheckBox
    private lateinit var edResolver: EditText

    private lateinit var spNetwork: Spinner
    private lateinit var spSecurity: Spinner
    private lateinit var groupWs: LinearLayout
    private lateinit var edPath: EditText
    private lateinit var edHost: EditText
    private lateinit var edAddress: EditText
    private lateinit var edPort: EditText

    private val dnsTypes = arrayOf("1F", "4G", "DTLS")
    private val networks = arrayOf("WS", "TCP", "GRPC", "DNS")
    private val securities = arrayOf("None", "TLS")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = getSharedPreferences("zainvpn", MODE_PRIVATE)

        edUuid          = findViewById(R.id.edUuid)
        swSlowDns       = findViewById(R.id.swSlowDns)
        groupSlowDns    = findViewById(R.id.groupSlowDns)
        spDnsType       = findViewById(R.id.spDnsType)
        edNs            = findViewById(R.id.edNs)
        edPubkey        = findViewById(R.id.edPubkey)
        cbCustomResolver = findViewById(R.id.cbCustomResolver)
        edResolver      = findViewById(R.id.edResolver)

        spNetwork       = findViewById(R.id.spNetwork)
        spSecurity      = findViewById(R.id.spSecurity)
        groupWs         = findViewById(R.id.groupWs)
        edPath          = findViewById(R.id.edPath)
        edHost          = findViewById(R.id.edHost)
        edAddress       = findViewById(R.id.edAddress)
        edPort          = findViewById(R.id.edPort)

        fill("spDnsType", spDnsType, dnsTypes, prefs.getString("dns_type", "1F"))
        fill("spNetwork", spNetwork, networks, prefs.getString("network", "WS"))
        fill("spSecurity", spSecurity, securities, prefs.getString("security", "None"))

        edUuid.setText(prefs.getString("uuid", ""))
        edNs.setText(prefs.getString("ns_domain", ""))
        edPubkey.setText(prefs.getString("public_key", ""))
        edResolver.setText(prefs.getString("resolver", "auto"))
        edPath.setText(prefs.getString("path", "/vmess"))
        edHost.setText(prefs.getString("host", ""))
        edAddress.setText(prefs.getString("address", ""))
        edPort.setText(prefs.getString("port", "443"))

        swSlowDns.isChecked = prefs.getBoolean("slowdns", true)
        cbCustomResolver.isChecked = prefs.getBoolean("custom_resolver", true)

        swSlowDns.setOnCheckedChangeListener { _, on -> applyVisibility(on) }
        cbCustomResolver.setOnCheckedChangeListener { _, on ->
            edResolver.isEnabled = on
            edResolver.alpha = if (on) 1f else 0.4f
        }
        spNetwork.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                // Jaringan "DNS" = hanya SlowDNS
                groupWs.visibility = if (networks[pos] == "DNS") View.GONE else View.VISIBLE
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        applyVisibility(swSlowDns.isChecked)
        edResolver.isEnabled = cbCustomResolver.isChecked

        findViewById<Button>(R.id.btnConnect).setOnClickListener {
            if (validate()) {
                save()
                ContextCompat.startForegroundService(
                    this, Intent(this, PushService::class.java)
                )
                Toast.makeText(this, "ZAINVPN: config disimpan", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun fill(id: String, sp: Spinner, items: Array<String>, value: String?) {
        val a = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        sp.adapter = a
        val i = items.indexOfFirst { it.equals(value, ignoreCase = true) }
        if (i >= 0) sp.setSelection(i)
    }

    private fun applyVisibility(slowDns: Boolean) {
        groupSlowDns.visibility = if (slowDns) View.VISIBLE else View.GONE
        if (slowDns) {
            spNetwork.setSelection(networks.indexOf("DNS"))
            groupWs.visibility = View.GONE
        }
    }

    private fun validate(): Boolean {
        fun toast(m: String): Boolean {
            Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); return false
        }
        if (edUuid.text.toString().isBlank()) return toast("UUID wajib diisi")
        if (swSlowDns.isChecked) {
            if (edNs.text.toString().isBlank()) return toast("NS (Nameserver) wajib diisi")
            if (edPubkey.text.toString().isBlank()) return toast("Kunci publik server wajib diisi")
        } else {
            if (edAddress.text.toString().isBlank()) return toast("Address wajib diisi")
            if (edPort.text.toString().isBlank()) return toast("Port wajib diisi")
        }
        return true
    }

    private fun save() {
        prefs.edit()
            .putString("uuid", edUuid.text.toString().trim())
            .putBoolean("slowdns", swSlowDns.isChecked)
            .putString("dns_type", spDnsType.selectedItem.toString())
            .putString("ns_domain", edNs.text.toString().trim())
            .putString("public_key", edPubkey.text.toString().trim())
            .putBoolean("custom_resolver", cbCustomResolver.isChecked)
            .putString("resolver", edResolver.text.toString().trim())
            .putString("network", spNetwork.selectedItem.toString())
            .putString("security", spSecurity.selectedItem.toString())
            .putString("path", edPath.text.toString().trim())
            .putString("host", edHost.text.toString().trim())
            .putString("address", edAddress.text.toString().trim())
            .putString("port", edPort.text.toString().trim())
            .apply()
    }
}