package io.github.m201200.anime365.core.api

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

private const val ADDRESS = "address"
private const val CHECKED_AT = "checked_at"
private const val SLOW_ADDRESS_DELAY_MS = 3_000L
private val searchPausesMs = listOf(1L, 5L, 10L).map(TimeUnit.MINUTES::toMillis)
private val searchesMemoryMs = TimeUnit.HOURS.toMillis(1)
private val fastCheckPauseMs = TimeUnit.DAYS.toMillis(1)

data class SavedAddress(val address: String, val checkedAt: Long)

class ApiAddress(
    private val addresses: List<String>,
    private val slowAddress: String? = null,
    saved: SavedAddress? = null,
    private val save: (SavedAddress) -> Unit = {},
    private val network: () -> Any? = { true },
    private val now: () -> Long = System::currentTimeMillis,
) {
    constructor(context: Context) : this(
        addresses = apiAddresses,
        slowAddress = SLOW_SITE_ADDRESS,
        saved = savedAddress(context),
        save = { save(context, it) },
        network = { network(context) },
    )

    @Volatile
    var current: String = saved?.address.takeIf { it in addresses } ?: addresses.first()
        private set

    private val checkedAt = AtomicLong(saved?.checkedAt ?: 0)
    private var searches = 0
    private var searchedAt = 0L
    private var searchedNetwork: Any? = null

    private val client by lazy {
        OkHttpClient.Builder()
            .callTimeout(8, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }

    internal fun owns(url: HttpUrl): Boolean = url.isIn(addresses)

    @Synchronized
    internal fun replace(failed: String): String? {
        if (current != failed) return current
        val currentNetwork = network() ?: return null
        val sinceSearch = now() - searchedAt
        if (currentNetwork != searchedNetwork || sinceSearch !in 0 until searchesMemoryMs) searches = 0
        val pause = searchPausesMs[(searches - 1).coerceIn(searchPausesMs.indices)]
        if (sinceSearch in 0 until pause) return null
        searches++
        searchedAt = now()
        searchedNetwork = currentNetwork
        return firstToAnswer(addresses - failed)?.also(::use)
    }

    internal fun leaveSlow() {
        if (current != slowAddress) return
        val last = checkedAt.get()
        val time = now()
        if (time - last in 0 until fastCheckPauseMs || !checkedAt.compareAndSet(last, time)) return
        save(SavedAddress(slowAddress, time))
        thread { firstToAnswer(addresses - slowAddress)?.let(::use) }
    }

    private fun use(address: String) {
        val time = now()
        checkedAt.set(time)
        current = address
        save(SavedAddress(address, time))
    }

    private fun firstToAnswer(candidates: List<String>): String? {
        if (candidates.isEmpty()) return null
        val threads = Executors.newFixedThreadPool(candidates.size)
        return try {
            threads.invokeAny(candidates.map { Callable { check(it) } })
        } catch (_: ExecutionException) {
            null
        } finally {
            threads.shutdownNow()
        }
    }

    private fun check(address: String): String {
        if (address == slowAddress) Thread.sleep(SLOW_ADDRESS_DELAY_MS)
        val request = Request.Builder().url("${address}api/series?limit=20").header("User-Agent", USER_AGENT).build()
        client.newCall(request).execute().use {
            if (it.code != 200 || "\"data\"" !in it.body.string()) throw IOException()
        }
        return address
    }
}

private fun storage(context: Context) = context.getSharedPreferences("api_address", Context.MODE_PRIVATE)

private fun savedAddress(context: Context): SavedAddress? {
    val storage = storage(context)
    return storage.getString(ADDRESS, null)?.let { SavedAddress(it, storage.getLong(CHECKED_AT, 0)) }
}

private fun save(context: Context, saved: SavedAddress) =
    storage(context).edit().putString(ADDRESS, saved.address).putLong(CHECKED_AT, saved.checkedAt).apply()

private fun network(context: Context): Network? {
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    return connectivity.activeNetwork?.takeIf {
        connectivity.getNetworkCapabilities(it)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
}
