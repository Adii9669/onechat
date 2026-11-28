package com.onechat.app.jam

import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

internal data class JamTrack(val id: String, val name: String, val url: String, val provider: String, val artist: String = "", val hls: Boolean = false) {
    val key get() = "$provider:$id"

    fun share() = "[onechat:jam]" + JSONObject()
        .put("id", id).put("name", name).put("url", url).put("urlResolved", url)
        .put("provider", provider).put("artist", artist).put("codec", if (hls) "HLS" else "")
}

internal fun parseJam(text: String): JamTrack? {
    if (!text.startsWith("[onechat:jam]")) return null
    return runCatching {
        val json = JSONObject(text.removePrefix("[onechat:jam]"))
        val provider = json.optString("provider").ifBlank { "radio" }
        if (provider !in setOf("radio", "audius")) return null
        val id = json.getString("id").takeIf { it.isNotBlank() } ?: return null
        val name = json.getString("name").takeIf { it.isNotBlank() } ?: return null
        val url = httpsStream(json.optString("urlResolved")) ?: httpsStream(json.optString("url")) ?: return null
        JamTrack(id, name, url, provider, json.optString("artist"), json.optString("codec").equals("HLS", true))
    }.getOrNull()
}

private fun httpsStream(value: String) = value.toHttpUrlOrNull()?.takeIf {
    it.isHttps && it.username.isEmpty() && it.password.isEmpty()
}?.toString()

internal class JamCatalog {
    private val client = OkHttpClient.Builder().callTimeout(5, TimeUnit.SECONDS).followSslRedirects(false).build()
    private val defaults = listOf("de1", "nl1", "at1").map { "$it.api.radio-browser.info" }

    fun radio(query: String): List<JamTrack> {
        val discovered = runCatching {
            JSONArray(fetch("https://${defaults.first()}/json/servers")).objects {
                it.optString("name").takeIf { host -> Regex("[a-z0-9-]+\\.api\\.radio-browser\\.info").matches(host) }
            }
        }.getOrDefault(emptyList())
        for (host in (discovered + defaults).distinct().take(5)) {
            val url = "https://$host/json/stations/search".toHttpUrl().newBuilder()
                .addQueryParameter("hidebroken", "true").addQueryParameter("order", "votes")
                .addQueryParameter("reverse", "true").addQueryParameter("limit", "30").apply {
                    if (query.isNotBlank()) addQueryParameter("name", query)
                }.build()
            val stations = runCatching {
                JSONArray(fetch(url.toString())).objects {
                    val id = it.optString("stationuuid")
                    val name = it.optString("name").trim()
                    val stream = httpsStream(it.optString("url_resolved")) ?: httpsStream(it.optString("url"))
                    if (id.isBlank() || name.isBlank() || stream == null) null
                    else JamTrack(id, name, stream, "radio", hls = it.optInt("hls") == 1)
                }
            }.getOrNull() ?: continue
            if (stations.isNotEmpty() || query.isNotBlank()) return stations.distinctBy { it.key }
        }
        return fallbackRadio.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
    }

    fun audius(query: String): List<JamTrack> {
        val path = if (query.isBlank()) "trending" else "search"
        val url = "https://api.audius.co/v1/tracks/$path".toHttpUrl().newBuilder()
            .addQueryParameter("app_name", "Onechat").addQueryParameter("limit", "30").apply {
                if (query.isNotBlank()) addQueryParameter("query", query)
            }.build()
        return JSONObject(fetch(url.toString())).getJSONArray("data").objects {
            val id = it.optString("id")
            val title = it.optString("title")
            if (id.isBlank() || title.isBlank() || !it.optBoolean("is_streamable", true) || it.optBoolean("is_delete")) null
            else {
                val stream = "https://api.audius.co/v1/tracks".toHttpUrl().newBuilder()
                    .addPathSegment(id).addPathSegment("stream").addQueryParameter("app_name", "Onechat").build()
                JamTrack(id, title, stream.toString(), "audius", it.optJSONObject("user")?.optString("name").orEmpty())
            }
        }.distinctBy { it.key }
    }

    private fun fetch(url: String): String {
        val request = Request.Builder().url(url).header("User-Agent", "Onechat-Jam/1.0").build()
        return client.newCall(request).execute().use {
            if (!it.isSuccessful) throw IOException("Music catalog unavailable.")
            it.body?.string() ?: throw IOException("Music catalog returned no data.")
        }
    }

    private fun <T : Any> JSONArray.objects(map: (JSONObject) -> T?): List<T> =
        (0 until length()).mapNotNull { optJSONObject(it)?.let(map) }
}

private val fallbackRadio = listOf(
    JamTrack("default-lofi-1", "Lofi 24/7 Chill Beats", "https://stream.zeno.fm/f3wvbbqmdg8uv", "radio", hls = false),
    JamTrack("default-somafm-groovesalad", "SomaFM: Groove Salad", "https://ice1.somafm.com/groovesalad-128-mp3", "radio", hls = false),
    JamTrack("default-somafm-defcon", "SomaFM: DEF CON Radio", "https://ice1.somafm.com/defcon-128-mp3", "radio", hls = false),
    JamTrack("default-nightwave-plaza", "Nightwave Plaza", "https://radio.plaza.one/mp3", "radio", hls = false),
    JamTrack("default-somafm-spacestation", "SomaFM: Space Station", "https://ice1.somafm.com/spacestation-128-mp3", "radio", hls = false),
    JamTrack("default-somafm-indiepop", "SomaFM: Indie Pop Rocks!", "https://ice1.somafm.com/indiepop-128-mp3", "radio", hls = false),
    JamTrack("default-somafm-secretagent", "SomaFM: Secret Agent", "https://ice1.somafm.com/secretagent-128-mp3", "radio", hls = false),
    JamTrack("default-somafm-illinois", "SomaFM: Illinois Street Lounge", "https://ice1.somafm.com/illstreet-128-mp3", "radio", hls = false),
    JamTrack("default-swiss-jazz", "Radio Swiss Jazz", "https://stream.srg-ssr.ch/m/rsj/mp3_128", "radio", hls = false),
    JamTrack("default-swiss-classic", "Radio Swiss Classic", "https://stream.srg-ssr.ch/m/rsc_de/mp3_128", "radio", hls = false),
    JamTrack("default-dancewave", "Dance Wave Retro!", "https://dancewave.online/dance.mp3", "radio", hls = false),
    JamTrack("default-radio-city-hindi", "Radio City Hindi", "https://stream.zeno.fm/v22nwt2pn08uv", "radio", hls = false),
    JamTrack("default-mirchi-top20", "Mirchi Top 20", "https://stream.zeno.fm/f3wvbbqmdg8uv", "radio", hls = false),
    JamTrack("default-retro-bollywood", "Retro Bollywood Classic", "https://stream.zeno.fm/7k9w9w3804zuv", "radio", hls = false),
    JamTrack("default-punjabi-hits", "Non-Stop Punjabi Hits", "https://stream.zeno.fm/0tqvhq3804zuv", "radio", hls = false),
    JamTrack("default-poptron", "SomaFM: PopTron", "https://ice1.somafm.com/poptron-128-mp3", "radio", hls = false),
)
