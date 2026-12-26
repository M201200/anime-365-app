package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.auth.TokenStore
import java.security.ProviderException
import javax.crypto.KeyGenerator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AccountTest {
    @get:Rule
    val test = TestServer()

    @Test
    fun loginSendsCredentialsAndStoresToken() = runBlocking {
        test.reply("""{"data":{"access_token":"$TEST_TOKEN"}}""")
        test.replyFile("user")
        test.account.login("user+tag@example.com", "p&ss word")
        val url = test.request().url
        assertEquals("/api/login", url.encodedPath)
        assertEquals("app-16b8a00577ad03aa1f0a9f1a", url.queryParameter("app"))
        assertEquals("user+tag@example.com", url.queryParameter("email"))
        assertEquals("p&ss word", url.queryParameter("password"))
        assertEquals(TEST_TOKEN, test.request().url.queryParameter("access_token"))
        assertEquals(TEST_TOKEN, test.account.token())
        assertEquals(1, test.account.userId)
    }

    @Test
    fun tokenLoginStoresTokenWithItsUser() = runBlocking {
        test.replyFile("user")
        test.account.loginWithToken(TEST_TOKEN)
        assertEquals(TEST_TOKEN, test.request().url.queryParameter("access_token"))
        assertEquals(TEST_TOKEN, test.account.token())
        assertEquals(1, test.account.userId)
    }

    @Test
    fun rejectedTokenIsNotStored() {
        test.replyFile("guest")
        assertThrows(ApiException::class.java) { runBlocking { test.account.loginWithToken(TEST_TOKEN) } }
        assertNull(test.tokens.read())
    }

    @Test
    fun olderTokenGetsItsUserOnce() = runBlocking {
        assertNull(test.account.userId)
        test.tokens.write(TEST_TOKEN)
        assertEquals(0, test.account.userId)
        test.replyFile("user")
        test.account.identify()
        test.account.identify()
        assertEquals(1, test.account.userId)
        assertEquals(TEST_TOKEN, test.account.token())
        assertEquals(1, test.server.requestCount)
    }

    @Test
    fun failedLoginStoresNothing() {
        test.replyError(403)
        assertThrows(ApiException::class.java) { runBlocking { test.account.login("a", "b") } }
        assertNull(test.tokens.read())
    }

    @Test
    fun userIsReadWithStoredToken() = runBlocking {
        test.tokens.write(TEST_TOKEN)
        test.replyFile("user")
        assertEquals("Tester", test.account.user()?.name)
        assertEquals(TEST_TOKEN, test.request().url.queryParameter("access_token"))
        assertEquals(TEST_TOKEN, test.tokens.read())
    }

    @Test
    fun userIsNullWithoutToken() = runBlocking {
        assertNull(test.account.user())
        assertEquals(0, test.server.requestCount)
    }

    @Test
    fun revokedTokenIsRemoved() = runBlocking {
        test.tokens.write(TEST_TOKEN)
        test.replyFile("guest")
        assertNull(test.account.user())
        assertNull(test.tokens.read())
    }

    @Test
    fun serverErrorKeepsToken() {
        test.tokens.write(TEST_TOKEN)
        test.reply("", 500)
        test.reply("", 500)
        assertThrows(ApiException::class.java) { runBlocking { test.account.user() } }
        assertEquals(TEST_TOKEN, test.tokens.read())
    }

    @Test
    fun tokenFileIsUnreadable() {
        test.tokens.write(TEST_TOKEN)
        assertFalse(test.tokenFile.readBytes().toString(Charsets.ISO_8859_1).contains("secret"))
    }

    @Test
    fun tokenEncryptedWithAnotherKeyIsDiscarded() {
        test.tokens.write(TEST_TOKEN)
        val otherKey = KeyGenerator.getInstance("AES").generateKey()
        assertNull(TokenStore(test.tokenFile) { otherKey }.read())
        assertFalse(test.tokenFile.exists())
    }

    @Test
    fun damagedTokenFileIsDiscarded() {
        test.tokenFile.writeBytes(byteArrayOf(1, 2, 3))
        assertNull(test.tokens.read())
        assertFalse(test.tokenFile.exists())
    }

    private fun storeWithFailures(count: Int): TokenStore {
        val key = KeyGenerator.getInstance("AES").generateKey()
        TokenStore(test.tokenFile) { key }.write(TEST_TOKEN)
        var failures = 0
        return TokenStore(test.tokenFile) { if (failures++ < count) throw ProviderException() else key }
    }

    @Test
    fun oneKeyFailureIsRetried() {
        assertEquals(TEST_TOKEN, storeWithFailures(1).read())
    }

    @Test
    fun keyFailureKeepsTheTokenForTheNextStart() {
        val store = storeWithFailures(2)
        repeat(2) { assertNull(store.read()) }
        assertTrue(test.tokenFile.exists())
        store.write("new")
        assertEquals("new", store.read())
    }

    @Test
    fun brokenKeyIsReplacedWhenSigningIn() {
        val newKey = KeyGenerator.getInstance("AES").generateKey()
        var isBroken = true
        val store = TokenStore(test.tokenFile, deleteKey = { isBroken = false }) {
            if (isBroken) throw ProviderException() else newKey
        }
        store.write(TEST_TOKEN)
        assertEquals(TEST_TOKEN, TokenStore(test.tokenFile) { newKey }.read())
    }

    @Test
    fun unsavedTokenIsAnErrorAndKeepsTheOldOne() {
        val store = storeWithFailures(2)
        assertThrows(ApiException::class.java) { store.write("new") }
        assertEquals(TEST_TOKEN, store.read())
    }
}
