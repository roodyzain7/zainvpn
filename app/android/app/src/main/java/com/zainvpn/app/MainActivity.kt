package com.zainvpn.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * ZAINVPN - layar utama.
 * Form sederhana: Address, UUID, NS domain, Public key.
 * Disimpan di SharedPreferences, lalu PushService yang menjalankan engine.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var edAddress: EditText
    private lateinit var edUuid: EditText
    private lateinit var edNs: EditText
    private lateinit var edPubkey: EditText
    private lateinit var btnConnect: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("zainvpn", MODE_PRIVATE)

        edAddress = findViewById(R.id.edAddress)
        edUuid    = findViewById(R.id.edUuid)
        edNs      = findViewById(R.id.edNs)
        edPubkey  = findViewById(R.id.edPubkey)
        btnConnect = findViewById(R.id.btnConnect)

        edAddress.setText(prefs.getString("address", ""))
        edUuid.setText(prefs.getString("uuid", ""))
        edNs.setText(prefs.getString("ns_domain", ""))
        edPubkey.setText(prefs.getString("public_key", ""))

        btnConnect.setOnClickListener {
            if (validate()) {
                save()
                startPushService()
            }
        }
    }

    private fun validate(): Boolean {
        if (edAddress.text.toString().isBlank()) {
            toast("Address wajib diisi")
            return false
        }
        if (edUuid.text.toString().isBlank()) {
            toast("UUID wajib diisi")
            return false
        }
        if (edNs.text.toString().isBlank()) {
            toast("NS domain wajib diisi")
            return false
        }
        if (edPubkey.text.toString().isBlank()) {
            toast("Public key wajib diisi")
            return false
        }
        return true
    }

    private fun save() {
        prefs.edit()
            .putString("address", edAddress.text.toString().trim())
            .putString("uuid", edUuid.text.toString().trim())
            .putString("ns_domain", edNs.text.toString().trim())
            .putString("public_key", edPubkey.text.toString().trim())
            .putString("resolver", "1.1.1.1:53")
            .putString("port", "443")
            .putString("network", "dnstt")
            .putString("security", "none")
            .apply()
    }

    private fun startPushService() {
        val i = Intent(this, PushService::class.java)
        ContextCompat.startForegroundService(this, i)
        toast("ZAINVPN connecting...")
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}