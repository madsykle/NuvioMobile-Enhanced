package com.nuvio.app.features.serializd

import com.nuvio.app.core.network.createApiHttpClient
import com.nuvio.app.core.network.readBoundedResponseBody
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.*
import kotlinx.serialization.json.*

internal class SerializdApiException(val status: Int) : Exception("Serializd request failed ($status)")

internal class SerializdApi {
    private val client = createApiHttpClient()
    private val json = Json { ignoreUnknownKeys = true }
    suspend fun request(path: String, token: String? = null, body: JsonObject? = null, expectObject: Boolean = true): JsonObject {
        return client.prepareRequest("https://serializd.onrender.com/api$path") {
            method = if (body == null) HttpMethod.Get else HttpMethod.Post
            header("Origin", "https://www.serializd.com")
            header("Referer", "https://www.serializd.com/")
            header("X-Requested-With", "serializd_vercel")
            token?.let { header("Authorization", "Bearer $it") }
            if (body != null) { contentType(ContentType.Application.Json); setBody(body.toString()) }
        }.execute { response ->
            if (response.status.value !in 200..299) throw SerializdApiException(response.status.value)
            val text = readBoundedResponseBody(response.bodyAsChannel(), response.contentLength())
            if (expectObject) json.parseToJsonElement(text).jsonObject else buildJsonObject {}
        }
    }
    suspend fun markWatched(token: String, showId: Long, season: Int, episode: Int, checkAccount: () -> Unit) {
        checkAccount()
        val show = request("/show/$showId", token)
        val seasonId = show["seasons"]?.jsonArray?.firstOrNull {
            it.jsonObject["seasonNumber"]?.jsonPrimitive?.intOrNull == season
        }?.jsonObject?.get("id")?.jsonPrimitive?.longOrNull ?: error("Season was not found on Serializd")
        checkAccount()
        val detail = request("/show/$showId/season/$season", token)
        require(detail["episodes"]?.jsonArray?.any {
            it.jsonObject["episodeNumber"]?.jsonPrimitive?.intOrNull == episode
        } == true) { "Episode was not found on Serializd" }
        checkAccount()
        request("/episode_log/add", token, buildJsonObject {
            put("show_id", showId); put("season_id", seasonId)
            putJsonArray("episode_numbers") { add(episode) }
        }, expectObject = false)
    }
}
