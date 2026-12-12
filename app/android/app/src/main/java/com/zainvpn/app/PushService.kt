package com.zainvpn.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder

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
                CHANNEL_ID, "ZAINVPN", NotificationManager.IMPORTANCE_LOW
            )
            ch.description = "Status koneksi ZAINVPN"
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildNotification())

        val p = getSharedPreferences("zainvpn", MODE_PRIVATE)
        val slowDns = p.getBoolean("slowdns", true)
        val ns = p.getString("ns_domain", "") ?: ""
        val pubkey = p.getString("public_key", "") ?: ""
        val dnsType = p.getString("dns_type", "1F") ?: "1F"
        val resolver = p.getString("resolver", "auto") ?: "auto"
        val network = p.getString("network", "WS") ?: "WS"

        android.util.Log.i(
            "ZAINVPN",
            "config: slowdns=$slowDns type=$dnsType ns=$ns resolver=$resolver network=$network pubkey=${pubkey.take(8)}..."
        )

        startEngine(slowDns, dnsType, ns, pubkey, resolver, network)
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val b = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, CHANNEL_ID)
        else @Suppress("DEPRECATION") Notification.Builder(this)

        return b.setContentTitle("ZAINVPN")
            .setContentText("Terhubung melalui SlowDNS")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .build()
    }

    /**
     * TITIK INTEGRASI ENGINE.
     *
     * Belum mengaktifkan tunnel. Yang perlu ditambahkan agar benar-benar jalan:
     *  1) binary dnstt-client -> jniLibs/arm64-v8a/libdnstt.so
     *  2) binary Xray core     -> jniLibs/arm64-v8a/libxray.so
     *  3) VpnService + tun2socks agar trafik dialihkan
     *
     * Contoh pemanggilan yang akan dipakai:
     *   ProcessBuilder(binPath,
     *       "-type", dnsType,          // 1F / 4G / DTLS
     *       "-ns", ns,                 // nameserver
     *       "-pubkey", pubkey,         // kunci publik
     *       "-resolver", resolver,     // auto / udp:// / tcp:// / https:// / tls://
     *       "-listen", "127.0.0.1:5300"
     *   ).start()
     */
    private fun startEngine(
        slowDns: Boolean, dnsType: String, ns: String,
        pubkey: String, resolver: String, network: String
    ) {
        Thread {
            try {
                if (!slowDns) {
                    android.util.Log.i("ZAINVPN", "mode $network (engine belum tersedia)")
                    return@Thread
                }
                if (ns.isBlank() || pubkey.isBlank()) {
                    android.util.Log.e("ZAINVPN", "ns / pubkey kosong, engine tidak dijalankan")
                    return@Thread
                }
                android.util.Log.i("ZAINVPN", "engine siap dijalankan (dnstt belum dipasang)")
            } catch (t: Throwable) {
                android.util.Log.e("ZAINVPN", "engine error", t)
            }
        }.start()
    }

    override fun onDestroy() = super.onDestroy()
    override fun onBind(intent: Intent?): IBinder? = null
}