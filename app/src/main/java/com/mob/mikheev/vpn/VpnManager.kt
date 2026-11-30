package com.mob.mikheev.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService
import androidx.core.content.ContextCompat

object VpnManager {

    fun prepareIntent(context: Context): Intent? = VpnService.prepare(context)

    fun connect(context: Context, link: String): Result<Unit> = runCatching {
        VlessLinkParser.parse(link).getOrThrow()
        VpnStorage.saveLink(context, link)
        ContextCompat.startForegroundService(context, FastikVpnService.startIntent(context))
    }

    fun disconnect(context: Context) {
        context.startService(FastikVpnService.stopIntent(context))
    }
}
