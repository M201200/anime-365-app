package io.github.m201200.anime365.core.api

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

const val SITE_URL = "https://smotret-anime.com/"
internal const val REDIRECTING_SITE_ADDRESS = "https://smotretanime.co/"
internal const val SLOW_SITE_ADDRESS = "https://smotret-anime.app/"

val siteAddresses = listOf(
    "https://smotret-anime.co/",
    REDIRECTING_SITE_ADDRESS,
    SITE_URL,
    "https://smotret-anime.org/",
    SLOW_SITE_ADDRESS,
)
internal val apiAddresses = siteAddresses - REDIRECTING_SITE_ADDRESS

fun siteName(address: String): String = address.toHttpUrl().host

fun siteLink(link: String, address: String): String {
    val url = link.toHttpUrlOrNull() ?: return link
    return if (url.isIn(siteAddresses)) url.movedTo(address).toString() else link
}

internal fun HttpUrl.isIn(addresses: List<String>): Boolean =
    addresses.any { address -> address.toHttpUrl().let { it.host == host && it.port == port } }

internal fun HttpUrl.movedTo(address: String): HttpUrl {
    val target = address.toHttpUrl()
    return newBuilder().scheme(target.scheme).host(target.host).port(target.port).build()
}
