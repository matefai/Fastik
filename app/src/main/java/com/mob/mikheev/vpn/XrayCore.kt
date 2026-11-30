package com.mob.mikheev.vpn

import android.content.Context
import android.util.Log
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray

object XrayCore {

    private const val TAG = "FastikVPN"

    private var controller: CoreController? = null

    private val callbackHandler = object : CoreCallbackHandler {
        override fun startup(): Long = 0

        override fun shutdown(): Long = 0

        override fun onEmitStatus(code: Long, message: String?): Long {
            if (!message.isNullOrBlank()) Log.i(TAG, message)
            return 0
        }
    }

    val isRunning: Boolean
        get() = controller != null

    @Synchronized
    fun start(context: Context, config: String, tunFd: Int) {
        if (controller != null) return

        Libv2ray.initCoreEnv(context.applicationContext.filesDir.absolutePath, "")

        val newController = Libv2ray.newCoreController(callbackHandler)
        newController.startLoop(config, tunFd)
        controller = newController
    }

    @Synchronized
    fun stop() {
        val current = controller ?: return
        controller = null
        try {
            current.stopLoop()
        } catch (e: Exception) {
            Log.w(TAG, "stopLoop: ${e.message}")
        }
    }

    fun ping(url: String): Long {
        val current = synchronized(this) { controller } ?: return -1
        return try {
            current.measureDelay(url)
        } catch (e: Exception) {
            -1
        }
    }

    fun traffic(): String {
        val current = synchronized(this) { controller } ?: return ""
        return current.queryAllOutboundTrafficStats()
    }
}
