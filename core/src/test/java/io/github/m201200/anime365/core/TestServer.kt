package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiAddress
import io.github.m201200.anime365.core.api.createAnimeApi
import io.github.m201200.anime365.core.auth.Account
import io.github.m201200.anime365.core.auth.TokenStore
import java.io.File
import java.util.concurrent.TimeUnit
import javax.crypto.KeyGenerator
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.rules.ExternalResource
import org.junit.rules.TemporaryFolder

const val TEST_TOKEN = "v2.secret-token"

class TestServer : ExternalResource() {
    private val folder = TemporaryFolder()
    val server = MockWebServer()
    val tokenFile by lazy { File(folder.root, "token") }
    val tokens by lazy {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        TokenStore(tokenFile) { key }
    }
    val apiAddress by lazy { ApiAddress(listOf(server.url("/").toString())) }
    val api by lazy { createAnimeApi(apiAddress) }
    val account by lazy { Account(api, tokens) }

    override fun before() {
        folder.create()
        server.start()
    }

    override fun after() {
        server.close()
        folder.delete()
    }

    fun reply(body: String, code: Int = 200) {
        server.enqueue(MockResponse(code = code, body = body))
    }

    fun replyFile(name: String, code: Int = 200) {
        reply(checkNotNull(javaClass.getResource("/$name.json")).readText(), code)
    }

    fun replyError(code: Int, status: Int = 200) {
        reply("""{"error":{"code":$code,"message":"Message $code"}}""", status)
    }

    fun request(): RecordedRequest = checkNotNull(server.takeRequest(2, TimeUnit.SECONDS))
}
