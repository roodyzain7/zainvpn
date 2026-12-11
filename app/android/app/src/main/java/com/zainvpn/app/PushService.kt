package com.zainvpn.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder

/**
 * PushService - foreground service yang menjalankan engine ZAINVPN.
 *
 * Engine dijalankan dari native lib (jniLibs/libdnstt.so atau binary
 * executable di assets yang diekstrak ke filesDir), lalu Xray VLESS
 * dijalankan sebagai proses lokal seperti pada script server.
 *
 * Catatan implementasi nyata:
 *  - binary dnstt-server/client harus ditempatkan di
 *    app/src/main/jniLibs/arm64-v8a/libdnstt.so (disamarkan sebagai .so
 *    agar bisa di-exec, atau diekstrak dari assets ke filesDir lalu chmod 755)
 *  - proses Xray dijalankan dengan VpnService bila perlu tun2socks
 */
class PushService : Service() {

    companion object {
        const val CHANNEL_ID = "zainvpn_foreground"
        const val NOTIF_ID = 1001
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "ZAINVPN",
                NotificationManager.IMPORTANCE_LOW
            )
            ch.description = "Status koneksi ZAINVPN"
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(ch)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notif = buildNotification()
        startForeground(NOTIF_ID, notif)

        val prefs = getSharedPreferences("zainvpn", MODE_PRIVATE)
        val address = prefs.getString("address", "") ?: ""
        val uuid = prefs.getString("uuid", "") ?: ""
        val ns = prefs.getString("ns_domain", "") ?: ""
        val pubkey = prefs.getString("public_key", "") ?: ""

        if (address.isBlank() || uuid.isBlank() || ns.isBlank() || pubkey.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        startEngine(address, uuid, ns, pubkey)
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, CHANNEL_ID)
        else
            @Suppress("DEPRECATION") Notification.Builder(this)

        return builder
            .setContentTitle("ZAINVPN")
            .setContentText("Terhubung melalui DNSTT")
            .setSmallIcon(android.R.drawable.stat_sys_vpn_ic)
            .setOngoing(true)
            .build()
    }

    /**
     * Titik integrasi engine.
     * Di sini dipanggil proses native. Implementasi lengkap butuh
     * binary dnstt + Xray yang dikemas di jniLibs.
     */
    private fun startEngine(address: String, uuid: String, ns: String, pubkey: String) {
        Thread {
            try {
                // Contoh: ekstrak binary dari assets lalu jalankan.
                // val bin = EngineBinary.extract(this)
                // ProcessBuilder(bin.absolutePath, "-udp", ":0", ...).start()
                android.util.Log.i("ZAINVPN", "engine start: $address ns=$ns")
            } catch (t: Throwable) {
                android.util.Log.e("ZAINVPN", "engine error", t)
            }
        }.start()
    }

    override fun onDestroy() {
        // stop child processes
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}