package com.mob.mikheev.vpn

import org.json.JSONArray
import org.json.JSONObject

object XrayConfigBuilder {

    fun build(config: VlessConfig): String {
        require(config.network == "tcp") { "Транспорт ${config.network} пока не поддерживается" }

        val root = JSONObject()
        root.put("log", JSONObject().put("access", "none").put("loglevel", "warning"))
        root.put("stats", JSONObject())
        root.put(
            "policy",
            JSONObject().put(
                "system",
                JSONObject()
                    .put("statsOutboundUplink", true)
                    .put("statsOutboundDownlink", true)
            )
        )
        root.put("dns", JSONObject().put("servers", JSONArray().put("1.1.1.1").put("8.8.8.8")))
        root.put("inbounds", JSONArray().put(tunInbound()))
        root.put(
            "outbounds",
            JSONArray()
                .put(vlessOutbound(config))
                .put(JSONObject().put("tag", "direct").put("protocol", "freedom"))
                .put(JSONObject().put("tag", "block").put("protocol", "blackhole"))
        )

        return root.toString()
    }

    private fun tunInbound(): JSONObject = JSONObject()
        .put("tag", "tun-in")
        .put("port", 0)
        .put("protocol", "tun")
        .put("settings", JSONObject().put("name", "xray0").put("mtu", 1500))
        .put(
            "sniffing",
            JSONObject()
                .put("enabled", true)
                .put("destOverride", JSONArray().put("http").put("tls").put("quic"))
        )

    private fun vlessOutbound(config: VlessConfig): JSONObject {
        val user = JSONObject()
            .put("id", config.uuid)
            .put("encryption", "none")

        if (config.flow.isNotBlank()) user.put("flow", config.flow)

        val server = JSONObject()
            .put("address", config.address)
            .put("port", config.port)
            .put("users", JSONArray().put(user))

        return JSONObject()
            .put("tag", "proxy")
            .put("protocol", "vless")
            .put("settings", JSONObject().put("vnext", JSONArray().put(server)))
            .put("streamSettings", streamSettings(config))
    }

    private fun streamSettings(config: VlessConfig): JSONObject {
        val stream = JSONObject()
            .put("network", config.network)
            .put("security", config.security)

        when (config.security) {
            "reality" -> {
                val reality = JSONObject()
                    .put("serverName", config.sni)
                    .put("fingerprint", config.fingerprint)
                    .put("publicKey", config.publicKey)
                    .put("shortId", config.shortId)

                if (config.spiderX.isNotBlank()) reality.put("spiderX", config.spiderX)

                stream.put("realitySettings", reality)
            }

            "tls" -> stream.put(
                "tlsSettings",
                JSONObject()
                    .put("serverName", config.sni)
                    .put("fingerprint", config.fingerprint)
            )
        }

        return stream
    }
}
