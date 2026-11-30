package com.mob.mikheev.vpn

import java.net.URLDecoder

object VlessLinkParser {

    private const val SCHEME = "vless://"

    private val uuidRegex = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )

    fun parse(link: String): Result<VlessConfig> = runCatching {
        parseOrThrow(link.trim())
    }

    private fun parseOrThrow(link: String): VlessConfig {
        require(link.startsWith(SCHEME, ignoreCase = true)) { "Ссылка должна начинаться с vless://" }

        val withoutScheme = link.substring(SCHEME.length)

        val hashIndex = withoutScheme.indexOf('#')
        val name = if (hashIndex >= 0) decode(withoutScheme.substring(hashIndex + 1)) else ""
        val beforeHash = if (hashIndex >= 0) withoutScheme.substring(0, hashIndex) else withoutScheme

        val queryIndex = beforeHash.indexOf('?')
        val authority = if (queryIndex >= 0) beforeHash.substring(0, queryIndex) else beforeHash
        val query = if (queryIndex >= 0) beforeHash.substring(queryIndex + 1) else ""

        val atIndex = authority.lastIndexOf('@')
        require(atIndex > 0) { "В ссылке нет UUID или адреса сервера" }

        val uuid = authority.substring(0, atIndex)
        require(uuidRegex.matches(uuid)) { "Неверный формат UUID" }

        val hostPort = authority.substring(atIndex + 1)
        val host: String
        val portText: String

        if (hostPort.startsWith("[")) {
            val end = hostPort.indexOf(']')
            require(end > 0) { "Неверная запись IPv6-адреса" }
            host = hostPort.substring(1, end)
            portText = hostPort.substring(end + 1).removePrefix(":")
        } else {
            val colon = hostPort.lastIndexOf(':')
            require(colon > 0) { "В ссылке нет порта" }
            host = hostPort.substring(0, colon)
            portText = hostPort.substring(colon + 1)
        }

        val port = portText.toIntOrNull()
        require(port != null && port in 1..65535) { "Порт должен быть числом от 1 до 65535" }
        require(host.isNotBlank()) { "Пустой адрес сервера" }

        val params = parseQuery(query)
        val security = params["security"]?.lowercase() ?: "none"
        val network = params["type"]?.lowercase() ?: "tcp"
        val publicKey = params["pbk"].orEmpty()

        require(security in setOf("reality", "tls", "none")) { "Защита $security не поддерживается" }
        if (security == "reality") {
            require(publicKey.isNotBlank()) { "Для reality нужен параметр pbk" }
        }

        return VlessConfig(
            name = name,
            address = host,
            port = port,
            uuid = uuid,
            flow = params["flow"].orEmpty(),
            network = network,
            security = security,
            sni = params["sni"] ?: host,
            fingerprint = params["fp"] ?: "chrome",
            publicKey = publicKey,
            shortId = params["sid"].orEmpty(),
            spiderX = params["spx"].orEmpty()
        )
    }

    private fun parseQuery(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()

        return query.split('&')
            .filter { it.isNotBlank() }
            .associate { pair ->
                val eq = pair.indexOf('=')
                if (eq < 0) pair.lowercase() to ""
                else pair.substring(0, eq).lowercase() to decode(pair.substring(eq + 1))
            }
    }

    private fun decode(value: String): String =
        URLDecoder.decode(value, Charsets.UTF_8.name())
}
