package io.github.m201200.anime365.core.api

import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

const val SITE_URL = "https://smotret-anime.com/"
const val USER_AGENT = "Anime365Android/1.0"

internal val apiJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

fun createAnimeApi(baseUrl: String = "${SITE_URL}api/"): AnimeApi {
    val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder().header("User-Agent", USER_AGENT).build()
            val response = chain.proceed(request)
            if (request.method == "GET" && response.code >= 500) {
                response.close()
                chain.proceed(request)
            } else {
                response
            }
        }
        .build()
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()
}
