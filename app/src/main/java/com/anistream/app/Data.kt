
package com.anistream.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.io.IOException

// ==============================
// SUPABASE CONFIG
// ==============================

object Config {
    const val SUPABASE_URL = "https://gmacsiymybvfcxydvkla.supabase.co"

    const val SUPABASE_KEY =
        "sb_publishable_Li6BRvLN87cvF8zghHQCxw_STmBDeGF"

    // Anime table columns
    const val TABLE_ANIME = "anime"
    const val COL_ID = "anime_id"
    const val COL_TITLE = "title"
    const val COL_POSTER = "thumbnail_url"
    const val COL_BANNER = "banner_url"
    const val COL_DESCRIPTION = "description"
    const val COL_GENRE = "genre"
    const val COL_LANGUAGE = "language"
    const val COL_STATUS = "status"
}

// ==============================
// DATA MODELS
// ==============================

data class Anime(
    val id: String,
    val title: String,
    val poster: String,
    val banner: String,
    val description: String,
    val genre: String,
    val language: String,
    val status: String,
    val episodes: Int
)

data class Episode(
    val id: String,
    val animeName: String,
    val number: Int,
    val title: String
)

data class Server(
    val url: String,
    val download: String,
    val quality: String,
    val language: String
)

// ==============================
// JSON HELPERS
// ==============================

private fun JSONObject.str(key: String): String {
    return if (isNull(key)) "" else optString(key, "")
}

// ==============================
// SUPABASE API
// ==============================

object Api {

    private fun enc(value: String): String {
        return URLEncoder.encode(value, "UTF-8")
    }

    private fun get(path: String): JSONArray {

        val baseUrl = Config.SUPABASE_URL.trim().trimEnd('/')

        val connection =
            URL("$baseUrl/rest/v1/$path")
                .openConnection() as HttpURLConnection

        connection.requestMethod = "GET"

        connection.setRequestProperty(
            "apikey",
            Config.SUPABASE_KEY
        )

        connection.setRequestProperty(
            "Authorization",
            "Bearer ${Config.SUPABASE_KEY}"
        )

        connection.setRequestProperty(
            "Accept",
            "application/json"
        )

        connection.connectTimeout = 20000
        connection.readTimeout = 20000

        return try {

            val responseCode = connection.responseCode

            val responseText =
                if (responseCode in 200..299) {
                    connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }
                } else {
                    connection.errorStream
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: "No error details returned"
                }

            if (responseCode !in 200..299) {
                throw IOException(
                    "Supabase HTTP $responseCode: $responseText"
                )
            }

            JSONArray(responseText)

        } catch (e: Exception) {

            throw IOException(
                "Supabase request failed: ${e.message}",
                e
            )

        } finally {
            connection.disconnect()
        }
    }

    // ==============================
    // GET ANIME
    // ==============================

    suspend fun anime(): List<Anime> =
        withContext(Dispatchers.IO) {

            val arr = get(
                "${Config.TABLE_ANIME}?select=*&order=created_at.desc"
            )

            (0 until arr.length()).map { index ->

                val obj = arr.getJSONObject(index)

                Anime(
                    id = obj.str(Config.COL_ID),
                    title = obj.str(Config.COL_TITLE),
                    poster = obj.str(Config.COL_POSTER),
                    banner = obj.str(Config.COL_BANNER),
                    description = obj.str(Config.COL_DESCRIPTION),
                    genre = obj.str(Config.COL_GENRE),
                    language = obj.str(Config.COL_LANGUAGE),
                    status = obj.str(Config.COL_STATUS),
                    episodes = obj.optInt("episodes", 0)
                )
            }
        }

    // ==============================
    // GET EPISODES
    // ==============================

    suspend fun episodes(animeId: String, animeTitle: String): List<Episode> =
        withContext(Dispatchers.IO) {

            val arr = get(
                "episodes?anime_id=eq.${enc(animeId)}" +
                "&order=episode_number.asc&select=*"
            )

            (0 until arr.length()).map { index ->

                val obj = arr.getJSONObject(index)

                Episode(
                    id = obj.str("episode_id").ifBlank { obj.str("id") },
                    animeName = obj.str("anime_title").ifBlank { animeTitle },
                    number = obj.optInt("episode_number", index + 1),
                    title = obj.str("episode_title").ifBlank {
                        obj.str("title").ifBlank { "Episode ${index + 1}" }
                    }
                )
            }
        }

    // ==============================
    // GET EPISODE LINKS
    // public.episode_links columns:
    // anime_name, episode_number, quality, stream_url, download_url
    // ==============================

    private fun parseServers(arr: JSONArray): List<Server> =
        (0 until arr.length()).map { index ->
            val obj = arr.getJSONObject(index)
            Server(
                url = obj.str("video_url").ifBlank { obj.str("stream_url") },
                download = obj.str("download_url"),
                quality = obj.str("quality").ifBlank { "Default" },
                language = obj.str("language").ifBlank { "Hindi" }
            )
        }.filter { it.url.isNotBlank() }

    // Website wala table: video_servers (episode_id se). Na mile to episode_links try karo.
    suspend fun servers(episodeId: String, animeName: String, episodeNumber: Int): List<Server> =
        withContext(Dispatchers.IO) {
            var result: List<Server> = emptyList()
            try {
                if (episodeId.isNotBlank()) {
                    result = parseServers(
                        get("video_servers?episode_id=eq.${enc(episodeId)}&select=*")
                    )
                }
            } catch (_: Exception) { }
            if (result.isEmpty()) {
                result = parseServers(
                    get(
                        "episode_links?anime_name=eq.${enc(animeName)}" +
                        "&episode_number=eq.$episodeNumber&select=*"
                    )
                )
            }
            result
        }
}
