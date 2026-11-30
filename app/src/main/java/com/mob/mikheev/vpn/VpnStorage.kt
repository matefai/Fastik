package com.mob.mikheev.vpn

import android.content.Context

object VpnStorage {

    private const val PREFS = "fastik_vpn"
    private const val KEY_LINK = "vless_link"

    fun link(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LINK, null)
            ?.takeIf { it.isNotBlank() }

    fun saveLink(context: Context, link: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LINK, link.trim())
            .apply()
    }
}
