package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiAddress
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.SavedAddress
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.core.api.WatchedMark
import io.github.m201200.anime365.core.api.apiAddresses
import io.github.m201200.anime365.core.api.apiCall
import io.github.m201200.anime365.core.api.createAnimeApi
import io.github.m201200.anime365.core.api.siteAddresses
import io.github.m201200.anime365.core.api.siteLink
import io.github.m201200.anime365.core.auth.BrowserLogin
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val USER = """{"data":{"isLogined":true,"id":1,"name":"Tester"}}"""
private const val PAGE = """<script>var config = {"csrf":"abc"};</script>"""
private const val LOGIN = """{"url":"https:\/\/example.com\/confirm","code":"012345","remaining":300}"""

private class FakeSite(private val probeCode: Int = 200) : Dispatcher() {
    val paths = CopyOnWriteArrayList<String>()

    override fun dispatch(request: RecordedRequest): MockResponse {
        val path = request.url.encodedPath
        paths += path
        return when (path) {
            "/api/series" -> MockResponse(code = probeCode, body = """{"data":[]}""")
            "/qrLogin/index" -> MockResponse(body = PAGE)
            "/qrLogin/start" -> MockResponse(body = LOGIN)
            else -> MockResponse(body = USER)
        }
    }
}

class ApiAddressTest {
    private val blocked = MockWebServer()
    private val broken = MockWebServer()
    private val working = MockWebServer()
    private val brokenSite = FakeSite(probeCode = 302)
    private val workingSite = FakeSite()
    private val saved = CopyOnWriteArrayList<SavedAddress>()
    private var time = System.currentTimeMillis()
    private var network: String? = "wifi"
    private val blockedUrl by lazy { blocked.url("/").toString() }
    private val brokenUrl by lazy { broken.url("/").toString() }
    private val workingUrl by lazy { working.url("/").toString() }

    @Before
    fun start() {
        broken.dispatcher = brokenSite
        working.dispatcher = workingSite
        listOf(blocked, broken, working).forEach(MockWebServer::start)
        blockedUrl
        blocked.close()
    }

    @After
    fun stop() = listOf(broken, working).forEach(MockWebServer::close)

    private fun address(saved: String = blockedUrl, slow: String? = null) = ApiAddress(
        addresses = listOf(blockedUrl, brokenUrl, workingUrl),
        slowAddress = slow,
        saved = SavedAddress(saved, time),
        save = this.saved::add,
        network = { network },
        now = { time },
    )

    private fun wait(duration: Duration) {
        time += duration.inWholeMilliseconds
    }

    private fun assertSearches(count: Int, address: ApiAddress) {
        repeat(2) { assertUserFails(address, ApiErrorKind.NETWORK) }
        assertEquals(count, brokenSite.paths.size)
    }

    private fun waitUntil(condition: () -> Boolean) {
        repeat(100) { if (!condition()) Thread.sleep(50) }
        assertTrue(condition())
    }

    private suspend fun user(address: ApiAddress) = apiCall<User> { createAnimeApi(address).user(TEST_TOKEN) }

    private fun assertUserFails(address: ApiAddress, kind: ApiErrorKind) {
        val error = assertThrows(ApiException::class.java) { runBlocking { user(address) } }
        assertEquals(kind, error.kind)
    }

    @Test
    fun blockedAddressIsReplacedByFirstOneThatAnswers() = runBlocking {
        val address = address()
        val api = createAnimeApi(address)
        repeat(2) { assertEquals("Tester", apiCall { api.user(TEST_TOKEN) }.name) }
        assertEquals(workingUrl, address.current)
        assertEquals(listOf(SavedAddress(workingUrl, time)), saved)
        assertEquals(listOf("/api/series", "/api/me", "/api/me"), workingSite.paths)
    }

    @Test
    fun parallelFailuresSearchOnce() = runBlocking {
        val address = address()
        List(5) { async(Dispatchers.IO) { user(address) } }.awaitAll()
        assertEquals(1, workingSite.paths.count { it == "/api/series" })
    }

    @Test
    fun pauseBetweenSearchesGrows() {
        working.dispatcher = FakeSite(probeCode = 503)
        val address = address()
        assertSearches(1, address)
        listOf(1.minutes, 5.minutes, 10.minutes, 10.minutes).forEachIndexed { index, pause ->
            wait(pause - 1.seconds)
            assertSearches(index + 1, address)
            wait(1.seconds)
            assertSearches(index + 2, address)
        }
        assertEquals(blockedUrl, address.current)
        assertEquals(emptyList<SavedAddress>(), saved)
    }

    @Test
    fun quietHourShortensPause() {
        working.dispatcher = FakeSite(probeCode = 503)
        val address = address()
        assertSearches(1, address)
        wait(1.minutes)
        assertSearches(2, address)
        wait(1.hours)
        assertSearches(3, address)
        wait(1.minutes)
        assertSearches(4, address)
    }

    @Test
    fun newNetworkShortensPause() {
        working.dispatcher = FakeSite(probeCode = 503)
        val address = address()
        assertSearches(1, address)
        wait(1.minutes)
        assertSearches(2, address)
        network = "mobile"
        assertSearches(2, address)
        wait(1.minutes)
        assertSearches(3, address)
    }

    @Test
    fun slowAddressIsNotAskedWhenAnotherAnswers() = runBlocking {
        assertEquals("Tester", user(address(slow = brokenUrl)).name)
        assertEquals(emptyList<String>(), brokenSite.paths)
    }

    @Test
    fun slowAddressIsUsedWhenOthersAreSilent() = runBlocking {
        val address = address(slow = workingUrl)
        assertEquals("Tester", user(address).name)
        assertEquals(workingUrl, address.current)
    }

    @Test
    fun slowAddressIsLeftAfterDay() = runBlocking {
        broken.dispatcher = FakeSite()
        val address = address(workingUrl, slow = workingUrl)
        wait(1.days - 1.seconds)
        user(address)
        assertEquals(emptyList<SavedAddress>(), saved)
        wait(1.seconds)
        user(address)
        waitUntil { address.current == brokenUrl && saved.size == 2 }
        assertEquals(listOf(workingUrl, brokenUrl), saved.map { it.address })
    }

    @Test
    fun othersAreCheckedOnceDayFromSlowAddress() = runBlocking {
        val address = address(workingUrl, slow = workingUrl)
        repeat(2) {
            wait(1.days)
            repeat(3) { user(address) }
            waitUntil { brokenSite.paths.size == it + 1 }
        }
        assertEquals(workingUrl, address.current)
        assertEquals(List(6) { "/api/me" }, workingSite.paths)
    }

    @Test
    fun silentAddressDoesNotDelayOthers() = runBlocking {
        broken.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) =
                MockResponse.Builder().headersDelay(5, TimeUnit.SECONDS).body(USER).build()
        }
        val address = address()
        val duration = measureTime { user(address) }
        assertEquals(workingUrl, address.current)
        assertTrue(duration < 4.seconds)
    }

    @Test
    fun missingInternetStartsNoSearch() {
        network = null
        val address = address()
        assertUserFails(address, ApiErrorKind.NETWORK)
        assertEquals(0, brokenSite.paths.size + workingSite.paths.size)
        network = "wifi"
        assertEquals("Tester", runBlocking { user(address) }.name)
    }

    @Test
    fun changeIsNotRepeatedAtNewAddress() {
        val address = address()
        val error = assertThrows(ApiException::class.java) {
            runBlocking { apiCall<WatchedMark> { createAnimeApi(address).markWatched(1, TEST_TOKEN) } }
        }
        assertEquals(ApiErrorKind.NETWORK, error.kind)
        assertEquals(listOf("/api/series"), workingSite.paths)
        assertEquals(workingUrl, address.current)
    }

    @Test
    fun serverErrorKeepsAddress() {
        broken.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse(code = 502)
        }
        val address = address(brokenUrl)
        assertUserFails(address, ApiErrorKind.SERVER)
        assertEquals(brokenUrl, address.current)
        assertEquals(0, workingSite.paths.size)
    }

    @Test
    fun brokenOffAnswerIsReplaced() = runBlocking {
        broken.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse.Builder()
                .addHeader("Content-Type", "application/json")
                .body(USER)
                .onResponseBody(SocketEffect.CloseSocket())
                .build()
        }
        val address = address(brokenUrl)
        assertEquals("Tester", user(address).name)
        assertEquals(workingUrl, address.current)
    }

    @Test
    fun browserLoginStartsAtNewAddress() = runBlocking {
        val address = address()
        assertEquals("012345", BrowserLogin(address).start().code)
        assertEquals(workingUrl, address.current)
        assertEquals(listOf("/api/series", "/qrLogin/index", "/qrLogin/start"), workingSite.paths)
    }

    @Test
    fun unknownSavedAddressIsIgnored() {
        val saved = SavedAddress("https://example.com/", 0)
        assertEquals(siteAddresses.first(), ApiAddress(siteAddresses, saved = saved).current)
    }

    @Test
    fun redirectingAddressIsOnlyForLinks() {
        val redirecting = "https://smotretanime.co/"
        assertEquals(listOf(redirecting), siteAddresses - apiAddresses.toSet())
        assertEquals(apiAddresses.first(), ApiAddress(apiAddresses, saved = SavedAddress(redirecting, 0)).current)
    }

    @Test
    fun onlySiteLinksAreMoved() {
        val chosen = "https://smotret-anime.org/"
        siteAddresses.forEach {
            assertEquals("${chosen}qrLogin/confirm?token=a%2Bb", siteLink("${it}qrLogin/confirm?token=a%2Bb", chosen))
        }
        listOf("https://shikimori.one/animes/1", "https://smotret-anime.example/", "not a link").forEach {
            assertEquals(it, siteLink(it, chosen))
        }
    }
}
