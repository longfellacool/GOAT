package org.imdtv.iptvtv.data.source

import java.net.InetAddress
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

const val GOAT_SERVER_HOST = "ezpz928.com"
const val GOAT_SERVER_IP = "152.233.94.39"
const val GOAT_SERVER_PORT = 826
const val GOAT_SERVER_URL = "http://ezpz928.com:826"

/** Used only by GOAT. Keep the hostname in HTTP requests; change only address lookup. */
class GoatServerDns(private val fallback: Dns = Dns.SYSTEM) : Dns {
    override fun lookup(hostname: String): List<InetAddress> =
        if (hostname.equals(GOAT_SERVER_HOST, ignoreCase = true)) {
            listOf(InetAddress.getByAddress(GOAT_SERVER_HOST, GOAT_SERVER_IP.split('.').map { it.toInt().toByte() }.toByteArray()))
        } else fallback.lookup(hostname)
}

/** Existing unrelated playlist addresses remain editable. */
fun isGoatServer(url: String): Boolean = url.trim().toHttpUrlOrNull()?.let {
    it.port == GOAT_SERVER_PORT && (it.host == GOAT_SERVER_HOST || it.host == GOAT_SERVER_IP)
} == true

/** Media requests to this host need the same DNS mapping as the Xtream login. */
fun usesGoatDns(url: String): Boolean = url.toHttpUrlOrNull()?.host == GOAT_SERVER_HOST
