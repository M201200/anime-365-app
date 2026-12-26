package io.github.m201200.anime365.core.api

import java.io.IOException
import kotlinx.serialization.json.JsonElement
import retrofit2.HttpException

enum class ApiErrorKind { NETWORK, SERVER, ACCESS_DENIED, NOT_FOUND, REJECTED, UNEXPECTED }

class ApiException(val kind: ApiErrorKind, message: String = kind.name) : Exception(message)

suspend fun <T : Any> apiCall(request: suspend () -> ApiResponse<T>): T {
    val response = try {
        request()
    } catch (error: HttpException) {
        throw httpFailure(error)
    } catch (_: IOException) {
        throw ApiException(ApiErrorKind.NETWORK)
    } catch (_: IllegalArgumentException) {
        throw ApiException(ApiErrorKind.UNEXPECTED)
    } catch (_: NullPointerException) {
        throw ApiException(ApiErrorKind.UNEXPECTED)
    }
    response.error?.let { throw ApiException(errorKind(it.code), it.message) }
    return response.data ?: throw ApiException(ApiErrorKind.UNEXPECTED)
}

private fun httpFailure(failure: HttpException): ApiException {
    val body = try {
        failure.response()?.errorBody()?.string().orEmpty()
    } catch (_: IOException) {
        ""
    }
    val error = try {
        apiJson.decodeFromString<ApiResponse<JsonElement>>(body).error
    } catch (_: IllegalArgumentException) {
        null
    }
    val kind = errorKind(failure.code())
    return if (error == null) ApiException(kind) else ApiException(kind, error.message)
}

private fun errorKind(code: Int) = when (code) {
    401, 403 -> ApiErrorKind.ACCESS_DENIED
    404 -> ApiErrorKind.NOT_FOUND
    408, 429 -> ApiErrorKind.SERVER
    in 400..499 -> ApiErrorKind.REJECTED
    in 500..599 -> ApiErrorKind.SERVER
    else -> ApiErrorKind.UNEXPECTED
}
