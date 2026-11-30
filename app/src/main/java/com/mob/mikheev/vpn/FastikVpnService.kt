package com.mob.mikheev.vpn

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.mob.mikheev.MainActivity
import com.mob.mikheev.R

class FastikVpnService : VpnService() {

    private var tunnel: ParcelFileDescriptor? = null
    private var starting = false
    private var stopping = false
    private val handler = Handler(Looper.getMainLooper())
    private var lastUp = 0L
    private var lastDown = 0L
    private var lastTick = 0L

    private val statsTicker = object : Runnable {
        override fun run() {
            if (tunnel == null) return
            updateStats()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTunnel()
            ACTION_STOP -> stopTunnel()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startTunnel() {
        if (starting || tunnel != null) return
        starting = true

        VpnStatus.connecting()
        showForeground(getString(R.string.vpn_connecting))

        Thread {
            try {
                val link = VpnStorage.link(this)
                    ?: throw IllegalStateException(getString(R.string.error_no_link))

                val config = VlessLinkParser.parse(link).getOrThrow()
                val json = XrayConfigBuilder.build(config)

                val fd = createTunnel()
                tunnel = fd

                XrayCore.start(this, json, fd.fd)

                lastUp = 0L
                lastDown = 0L
                lastTick = System.currentTimeMillis()
                handler.post(statsTicker)

                VpnStatus.connected(config.address)
                updateNotification(getString(R.string.vpn_connected_to, config.address))
            } catch (e: Exception) {
                Log.e(TAG, "Не удалось включить VPN: ${e.message}")
                XrayCore.stop()
                closeTunnel()
                VpnStatus.error(e.message ?: getString(R.string.error_unknown))
                finish()
            } finally {
                starting = false
            }
        }.start()
    }

    private fun stopTunnel() {
        if (stopping) return
        stopping = true

        handler.removeCallbacks(statsTicker)
        Thread {
            XrayCore.stop()
            closeTunnel()
            VpnStatus.disconnected()
            finish()
            stopping = false
        }.start()
    }

    private fun createTunnel(): ParcelFileDescriptor {
        val builder = Builder()
            .setSession(getString(R.string.app_name))
            .setMtu(TUN_MTU)
            .addAddress(TUN_ADDRESS_V4, TUN_PREFIX_V4)
            .addAddress(TUN_ADDRESS_V6, TUN_PREFIX_V6)
            .addRoute("0.0.0.0", 0)
            .addRoute("::", 0)
            .addDnsServer(DNS_PRIMARY)
            .addDnsServer(DNS_SECONDARY)

        try {
            builder.addDisallowedApplication(packageName)
        } catch (e: Exception) {
            Log.w(TAG, "Не удалось исключить приложение из туннеля: ${e.message}")
        }

        return builder.establish()
            ?: throw IllegalStateException(getString(R.string.error_tunnel))
    }

    private fun closeTunnel() {
        try {
            tunnel?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Ошибка при закрытии туннеля: ${e.message}")
        }
        tunnel = null
    }

    private fun finish() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun showForeground(text: String) {
        createChannel()
        val notification = buildNotification(text)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(text: String) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_vpn)
        .setContentTitle(getString(R.string.app_name))
        .setContentText(text)
        .setOngoing(true)
        .setSilent(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        .build()

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.vpn_channel),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onRevoke() {
        Log.i(TAG, "Разрешение на VPN отозвано")
        stopTunnel()
        super.onRevoke()
    }

    private fun updateStats() {
        val now = System.currentTimeMillis()
        val elapsed = (now - lastTick).coerceAtLeast(1L)
        var up = 0L
        var down = 0L

        val raw = XrayCore.traffic()
        if (raw.isNotBlank()) {
            raw.lineSequence().forEach { line ->
                val parts = line.split(":", limit = 2)
                if (parts.size != 2) return@forEach
                val value = parts[1].trim().toLongOrNull() ?: return@forEach
                when (parts[0].trim()) {
                    "uplink" -> up += value
                    "downlink" -> down += value
                }
            }
        }

        val upSpeed = ((up - lastUp).coerceAtLeast(0L) * 1000L) / elapsed
        val downSpeed = ((down - lastDown).coerceAtLeast(0L) * 1000L) / elapsed
        lastUp = up
        lastDown = down
        lastTick = now
        VpnStatus.updateTraffic(up, down, upSpeed, downSpeed)
    }

    override fun onDestroy() {
        handler.removeCallbacks(statsTicker)
        XrayCore.stop()
        closeTunnel()
        if (VpnStatus.state != ConnectionState.ERROR) {
            VpnStatus.disconnected()
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "FastikVPN"

        const val ACTION_START = "com.mob.mikheev.action.START"
        const val ACTION_STOP = "com.mob.mikheev.action.STOP"

        private const val CHANNEL_ID = "vpn"
        private const val NOTIFICATION_ID = 1001

        private const val TUN_MTU = 1500
        private const val TUN_ADDRESS_V4 = "172.19.0.1"
        private const val TUN_PREFIX_V4 = 30
        private const val TUN_ADDRESS_V6 = "fdfe:dcba:9876::1"
        private const val TUN_PREFIX_V6 = 126
        private const val DNS_PRIMARY = "1.1.1.1"
        private const val DNS_SECONDARY = "8.8.8.8"

        fun startIntent(context: Context): Intent =
            Intent(context, FastikVpnService::class.java).setAction(ACTION_START)

        fun stopIntent(context: Context): Intent =
            Intent(context, FastikVpnService::class.java).setAction(ACTION_STOP)
    }
}
