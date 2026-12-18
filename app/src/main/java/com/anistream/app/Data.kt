package com.anistream.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

// ====== YAHAN APNI SUPABASE DETAILS DAALO ======
object Config {
    const val SUPABASE_URL = "https://cyftkgouolxcverswvpv.supabase.co"
    const val SUPABASE_KEY = "sb_publishable_Li6BRvLN87cvF8zghHQCxw_STmBDeGF"

    const val COL_ID = "id"
    const val COL_TITLE = "title"
    const val COL_POSTER = "poster_url"
}

    // anime table ke column ke naam (agar alag hain to yahan badlo)
    const val COL_ID = "id"
    const val COL_TITLE = "title"
    const val COL_POSTER = "poster_url"
}

data class Anime(
    val id: String, val title: String, val poster: String, val banner: String,
    val description: String, val genre: String, val language: String,
    val status: String, val episodes: Int
)

data class Episode(val id: String, val number: Int, val title: String)

data class Server(val url: String, val download: String, val quality: String, val language: String)

private fun JSONObject.str(k: String): String = if (isNull(k)) "" else optString(k)

object Api {
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun get(path: String): JSONArray {
        val c = URL(Config.SUPABASE_URL + "/rest/v1/" + path).openConnection() as HttpURLConnection
        c.setRequestProperty("apikey", Config.SUPABASE_KEY)
        c.setRequestProperty("Authorization", "Bearer " + Config.SUPABASE_KEY)
        c.connectTimeout = 15000
        c.readTimeout = 15000
        return try {
            JSONArray(c.inputStream.bufferedReader().readText())
        } finally {
            c.disconnect()
        }
    }

    suspend fun anime(): List<Anime> = withContext(Dispatchers.IO) {
        val arr = get("anime?select=*&order=created_at.desc")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Anime(
                id = o.str(Config.COL_ID), title = o.str(Config.COL_TITLE),
                poster = o.str(Config.COL_POSTER), banner = o.str("banner_url"),
                description = o.str("description"), genre = o.str("genre"),
                language = o.str("language"), status = o.str("status"),
                episodes = o.optInt("episodes", 0)
            )
        }
    }

    suspend fun episodes(animeId: String): List<Episode> = withContext(Dispatchers.IO) {
        val arr = get("episodes?anime_id=eq.${enc(animeId)}&order=episode_number.asc&select=*")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Episode(o.str("episode_id"), o.optInt("episode_number", i + 1), o.str("title"))
        }
    }

    suspend fun servers(episodeId: String): List<Server> = withContext(Dispatchers.IO) {
        val arr = get("video_servers?episode_id=eq.${enc(episodeId)}&select=*")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Server(o.str("video_url"), o.str("download_url"), o.str("quality"), o.str("language"))
        }
    }
}
