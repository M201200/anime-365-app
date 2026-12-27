package io.github.m201200.anime365.core.auth

import io.github.m201200.anime365.core.api.AccessToken
import io.github.m201200.anime365.core.api.ApiAddress
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ApiResponse
import io.github.m201200.anime365.core.api.USER_AGENT
import io.github.m201200.anime365.core.api.apiCall
import io.github.m201200.anime365.core.api.apiJson
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

private val csrfPattern = Regex(""""csrf":("[^"]+")""")

@Serializable
class LoginRequest(val url: String, val code: String, val remaining: Int)

@Serializable
internal class LoginStatus(val status: String)

enum class LoginConfirmation { WAITING, CONFIRMED, EXPIRED }

internal interface SiteLoginApi {
    @GET("qrLogin/index")
    suspend fun page(): ResponseBody

    @FormUrlEncoded
    @POST("qrLogin/start")
    suspend fun start(@Field("csrf") csrf: String): LoginRequest

    @FormUrlEncoded
    @POST("qrLogin/status")
    suspend fun status(@Field("csrf") csrf: String): LoginStatus

    @GET("api/accessToken")
    suspend fun token(@Query("app") app: String): ApiResponse<AccessToken>
}

class BrowserLogin(private val address: ApiAddress) {
    private var api = createSiteLoginApi(address.current)
    private var csrf = ""

    suspend fun start(): LoginRequest {
        val current = address.current
        return try {
            start(current)
        } catch (failure: ApiException) {
            if (failure.kind != ApiErrorKind.NETWORK) throw failure
            start(withContext(Dispatchers.IO) { address.replace(current) } ?: throw failure)
        }
    }

    private suspend fun start(siteUrl: String): LoginRequest {
        api = createSiteLoginApi(siteUrl)
        val page = apiCall { ApiResponse(api.page().string()) }
        val quoted = csrfPattern.find(page)?.groupValues?.get(1) ?: throw ApiException(ApiErrorKind.UNEXPECTED)
        csrf = apiCall { ApiResponse(apiJson.decodeFromString<String>(quoted)) }
        return apiCall { ApiResponse(api.start(csrf)) }
    }

    suspend fun confirmation(): LoginConfirmation = when (apiCall { ApiResponse(api.status(csrf)) }.status) {
        "signedIn" -> LoginConfirmation.CONFIRMED
        "expired" -> LoginConfirmation.EXPIRED
        else -> LoginConfirmation.WAITING
    }

    suspend fun token(): String = apiCall { api.token(APP_ID) }.value
}

private class SessionCookies : CookieJar {
    private val cookies = ConcurrentHashMap<String, Cookie>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) = cookies.forEach {
        if (it.expiresAt > System.currentTimeMillis()) this.cookies[it.name] = it else this.cookies.remove(it.name)
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = cookies.values.filter { it.matches(url) }
}

private fun createSiteLoginApi(siteUrl: String): SiteLoginApi {
    val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .cookieJar(SessionCookies())
        .addInterceptor { it.proceed(it.request().newBuilder().header("User-Agent", USER_AGENT).build()) }
        .build()
    return Retrofit.Builder()
        .baseUrl(siteUrl)
        .client(client)
        .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()
}
