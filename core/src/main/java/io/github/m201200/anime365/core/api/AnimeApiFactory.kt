package io.github.m201200.anime365.core.api

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

const val USER_AGENT = "Anime365Android/1.0"
private const val OVERLOADED = 503
private const val REPEAT_DELAY_MS = 1_000L

internal val apiJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

fun createAnimeApi(address: ApiAddress): AnimeApi {
    val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder().header("User-Agent", USER_AGENT).build()
            if (address.owns(request.url)) chain.sendToSite(request, address) else chain.send(request)
        }
        .build()
    return Retrofit.Builder()
        .baseUrl("${address.current}api/")
        .client(client)
        .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()
}

private fun Interceptor.Chain.sendToSite(request: Request, address: ApiAddress): Response {
    val current = address.current
    return try {
        send(request.newBuilder().url(request.url.movedTo(current)).build()).also { address.leaveSlow() }
    } catch (failure: IOException) {
        val other = if (call().isCanceled()) null else address.replace(current)
        if (other == null || request.method != "GET") throw failure
        send(request.newBuilder().url(request.url.movedTo(other)).build())
    }
}

private fun Interceptor.Chain.send(request: Request): Response {
    var response = proceed(request)
    if (request.method == "GET" && response.code >= 500 && response.code != OVERLOADED) {
        response.close()
        Thread.sleep(REPEAT_DELAY_MS)
        response = proceed(request)
    }
    val type = response.body.contentType()
    if (type?.subtype != "json") return response
    return response.newBuilder().body(response.body.bytes().toResponseBody(type)).build()
}
