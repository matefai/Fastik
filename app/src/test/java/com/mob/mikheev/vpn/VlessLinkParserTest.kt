package com.mob.mikheev.vpn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VlessLinkParserTest {

    private val link =
        "vless://11111111-2222-3333-4444-555555555555@203.0.113.10:443" +
            "?type=tcp&security=reality&pbk=PUBKEY&fp=firefox&sni=example.com&sid=ab12" +
            "&flow=xtls-rprx-vision&spx=%2F#%D0%A2%D0%B5%D1%81%D1%82"

    @Test
    fun parsesAllFields() {
        val config = VlessLinkParser.parse(link).getOrThrow()

        assertEquals("Тест", config.name)
        assertEquals("203.0.113.10", config.address)
        assertEquals(443, config.port)
        assertEquals("11111111-2222-3333-4444-555555555555", config.uuid)
        assertEquals("xtls-rprx-vision", config.flow)
        assertEquals("tcp", config.network)
        assertEquals("reality", config.security)
        assertEquals("example.com", config.sni)
        assertEquals("firefox", config.fingerprint)
        assertEquals("PUBKEY", config.publicKey)
        assertEquals("ab12", config.shortId)
        assertEquals("/", config.spiderX)
    }

    @Test
    fun usesDefaultsWhenParamsMissing() {
        val plain = "vless://11111111-2222-3333-4444-555555555555@example.org:443"

        val config = VlessLinkParser.parse(plain).getOrThrow()

        assertEquals("none", config.security)
        assertEquals("tcp", config.network)
        assertEquals("example.org", config.sni)
        assertEquals("chrome", config.fingerprint)
        assertTrue(config.name.isEmpty())
    }

    @Test
    fun parsesIpv6Address() {
        val ipv6 = "vless://11111111-2222-3333-4444-555555555555@[2001:db8::1]:8443"

        val config = VlessLinkParser.parse(ipv6).getOrThrow()

        assertEquals("2001:db8::1", config.address)
        assertEquals(8443, config.port)
    }

    @Test
    fun rejectsWrongScheme() {
        assertTrue(VlessLinkParser.parse("ss://abc").isFailure)
    }

    @Test
    fun rejectsBrokenUuid() {
        assertTrue(VlessLinkParser.parse("vless://not-a-uuid@1.2.3.4:443").isFailure)
    }

    @Test
    fun rejectsRealityWithoutPublicKey() {
        val noKey = "vless://11111111-2222-3333-4444-555555555555@1.2.3.4:443?security=reality"

        assertTrue(VlessLinkParser.parse(noKey).isFailure)
    }

    @Test
    fun hidesSecretsInToString() {
        val text = VlessLinkParser.parse(link).getOrThrow().toString()

        assertTrue(!text.contains("11111111-2222-3333-4444-555555555555"))
        assertTrue(!text.contains("PUBKEY"))
    }
}
