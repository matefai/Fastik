package com.mob.mikheev.vpn

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object VpnStatus {

    var state by mutableStateOf(ConnectionState.DISCONNECTED)
        private set

    var serverAddress by mutableStateOf<String?>(null)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var uplinkBytes by mutableLongStateOf(0L)
        private set

    var downlinkBytes by mutableLongStateOf(0L)
        private set

    var uplinkSpeed by mutableLongStateOf(0L)
        private set

    var downlinkSpeed by mutableLongStateOf(0L)
        private set

    var pingMs by mutableLongStateOf(-1L)
        private set

    var pinging by mutableStateOf(false)
        private set

    fun connecting() {
        state = ConnectionState.CONNECTING
        message = null
        resetStats()
    }

    fun connected(address: String) {
        state = ConnectionState.CONNECTED
        serverAddress = address
        message = null
    }

    fun disconnected() {
        state = ConnectionState.DISCONNECTED
        serverAddress = null
        resetStats()
    }

    fun error(text: String) {
        state = ConnectionState.ERROR
        serverAddress = null
        message = text
        resetStats()
    }

    fun clearError() {
        if (state == ConnectionState.ERROR) {
            state = ConnectionState.DISCONNECTED
            message = null
        }
    }

    fun updateTraffic(up: Long, down: Long, upSpeed: Long, downSpeed: Long) {
        uplinkBytes = up
        downlinkBytes = down
        uplinkSpeed = upSpeed
        downlinkSpeed = downSpeed
    }

    fun updatePinging(value: Boolean) {
        pinging = value
    }

    fun setPing(value: Long) {
        pingMs = value
        pinging = false
    }

    private fun resetStats() {
        uplinkBytes = 0L
        downlinkBytes = 0L
        uplinkSpeed = 0L
        downlinkSpeed = 0L
        pingMs = -1L
        pinging = false
    }
}
