package io.github.m201200.anime365.core.api

import kotlinx.serialization.json.JsonObject
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

const val PAGE_SIZE = 50
const val MAX_PAGE_SIZE = 1000
const val MAX_PERSONAL_PAGE_SIZE = 100

private const val SERIES_LIST_FIELDS =
    "id,title,titles,titleLines,myAnimeListScore,worldArtScore,numberOfEpisodes,season,year,type,typeTitle,isAiring,isActive,posterUrl,posterUrlSmall,genres"

private const val TRANSLATION_FEED_FIELDS =
    "id,seriesId,episodeId,type,typeKind,typeLang,authorsSummary,title,addedDateTime,activeDateTime,isActive,episode,series"

private const val SERIES_TRANSLATION_FIELDS = "id,seriesId,episodeId,type,authorsSummary,qualityType,priority,isActive"

interface AnimeApi {
    @GET("login")
    suspend fun login(
        @Query("app") app: String,
        @Query("email") email: String,
        @Query("password") password: String,
    ): ApiResponse<AccessToken>

    @GET("me")
    suspend fun user(@Query("access_token") token: String): ApiResponse<User>

    @GET("series")
    suspend fun seriesList(
        @Query("query") query: String? = null,
        @Query("chips") chips: String? = null,
        @Query("id[]") ids: List<Int>? = null,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = PAGE_SIZE,
        @Query("fields") fields: String = SERIES_LIST_FIELDS,
        @Query("access_token") token: String? = null,
    ): ApiResponse<List<Series>>

    @GET("series/{id}")
    suspend fun series(@Path("id") id: Int): ApiResponse<Series>

    @GET("episodes/{id}")
    suspend fun episode(@Path("id") id: Int): ApiResponse<Episode>

    @GET("translations/")
    suspend fun translations(
        @Query("feed") feed: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = PAGE_SIZE,
        @Query("fields") fields: String = TRANSLATION_FEED_FIELDS,
    ): ApiResponse<List<Translation>>

    @GET("translations/")
    suspend fun seriesTranslations(
        @Query("seriesId") seriesId: Int,
        @Query("offset") offset: Int,
        @Query("limit") limit: Int = MAX_PAGE_SIZE,
        @Query("isActive") isActive: Int = 1,
        @Query("fields") fields: String = SERIES_TRANSLATION_FIELDS,
    ): ApiResponse<List<Translation>>

    @GET("translations/embed/{id}")
    suspend fun embed(@Path("id") translationId: Int, @Query("access_token") token: String): ApiResponse<Embed>

    @Streaming
    @GET
    suspend fun file(@Url url: String): ResponseBody

    @POST("translations/{id}/watched")
    suspend fun markWatched(
        @Path("id") translationId: Int,
        @Query("access_token") token: String,
    ): ApiResponse<WatchedMark>

    @GET("me/watch-next")
    suspend fun watchNext(
        @Query("access_token") token: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = PAGE_SIZE,
    ): ApiResponse<List<WatchNextItem>>

    @GET("me/anime-list")
    suspend fun listEntries(
        @Query("access_token") token: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = PAGE_SIZE,
    ): ApiResponse<List<ListEntry>>

    @GET("me/anime-list/{seriesId}")
    suspend fun listEntry(@Path("seriesId") seriesId: Int, @Query("access_token") token: String): ApiResponse<ListEntry>

    @POST("me/anime-list")
    suspend fun addListEntry(@Body entry: NewListEntry, @Query("access_token") token: String): ApiResponse<ListEntry>

    @PATCH("me/anime-list/{seriesId}")
    suspend fun changeListEntry(
        @Path("seriesId") seriesId: Int,
        @Body changes: JsonObject,
        @Query("access_token") token: String,
    ): ApiResponse<ListEntry>

    @DELETE("me/anime-list/{seriesId}")
    suspend fun removeListEntry(
        @Path("seriesId") seriesId: Int,
        @Query("access_token") token: String,
    ): ApiResponse<JsonObject>
}
