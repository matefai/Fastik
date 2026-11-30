package com.mob.mikheev.vpn

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XrayConfigBuilderTest {

    private val config = VlessConfig(
        name = "Test",
        address = "203.0.113.10",
        port = 443,
        uuid = "11111111-2222-3333-4444-555555555555",
        flow = "xtls-rprx-vision",
        network = "tcp",
        security = "reality",
        sni = "example.com",
        fingerprint = "firefox",
        publicKey = "PUBKEY",
        shortId = "ab12",
        spiderX = "/"
    )

    @Test
    fun buildsRealityOutbound() {
        val root = JSONObject(XrayConfigBuilder.build(config))
        val outbound = root.getJSONArray("outbounds").getJSONObject(0)

        assertEquals("vless", outbound.getString("protocol"))

        val server = outbound.getJSONObject("settings").getJSONArray("vnext").getJSONObject(0)
        assertEquals("203.0.113.10", server.getString("address"))
        assertEquals(443, server.getInt("port"))

        val user = server.getJSONArray("users").getJSONObject(0)
        assertEquals(config.uuid, user.getString("id"))
        assertEquals("none", user.getString("encryption"))
        assertEquals("xtls-rprx-vision", user.getString("flow"))

        val stream = outbound.getJSONObject("streamSettings")
        assertEquals("tcp", stream.getString("network"))
        assertEquals("reality", stream.getString("security"))

        val reality = stream.getJSONObject("realitySettings")
        assertEquals("example.com", reality.getString("serverName"))
        assertEquals("PUBKEY", reality.getString("publicKey"))
        assertEquals("ab12", reality.getString("shortId"))
    }

    @Test
    fun buildsTunInbound() {
        val root = JSONObject(XrayConfigBuilder.build(config))
        val inbound = root.getJSONArray("inbounds").getJSONObject(0)

        assertEquals("tun", inbound.getString("protocol"))
        assertEquals("xray0", inbound.getJSONObject("settings").getString("name"))
        assertTrue(inbound.getJSONObject("sniffing").getBoolean("enabled"))
    }

    @Test
    fun includesStatsCounters() {
        val root = JSONObject(XrayConfigBuilder.build(config))

        assertTrue(root.getJSONObject("policy").getJSONObject("system").getBoolean("statsOutboundUplink"))
    }

    @Test
    fun addsTlsSettingsForTlsSecurity() {
        val tlsConfig = config.copy(security = "tls", publicKey = "", shortId = "", flow = "")
        val root = JSONObject(XrayConfigBuilder.build(tlsConfig))
        val stream = root.getJSONArray("outbounds").getJSONObject(0).getJSONObject("streamSettings")

        assertEquals("tls", stream.getString("security"))
        assertEquals("example.com", stream.getJSONObject("tlsSettings").getString("serverName"))
    }

    @Test
    fun rejectsUnsupportedTransport() {
        val wsConfig = config.copy(network = "ws")

        assertTrue(runCatching { XrayConfigBuilder.build(wsConfig) }.isFailure)
    }
}
