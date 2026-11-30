package com.mob.mikheev.vpn

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object VpnStatus {

    var state by mutableStateOf(ConnectionState.DISCONNECTED)
        private set

    var serverAddress by mutableStateOf<String?>(null)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    fun connecting() {
        state = ConnectionState.CONNECTING
        message = null
    }

    fun connected(address: String) {
        state = ConnectionState.CONNECTED
        serverAddress = address
        message = null
    }

    fun disconnected() {
        state = ConnectionState.DISCONNECTED
        serverAddress = null
    }

    fun error(text: String) {
        state = ConnectionState.ERROR
        serverAddress = null
        message = text
    }

    fun clearError() {
        if (state == ConnectionState.ERROR) {
            state = ConnectionState.DISCONNECTED
            message = null
        }
    }
}
