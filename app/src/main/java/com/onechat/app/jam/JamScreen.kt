package com.onechat.app.jam

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.onechat.app.ui.theme.OnechatPanel
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.onechatFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import java.util.concurrent.Executor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray

internal class JamState(context: Context, accountId: String) {
    private val preferences = context.getSharedPreferences("jam-$accountId", Context.MODE_PRIVATE)
    var player by mutableStateOf<MediaController?>(null)
    var revision by mutableIntStateOf(0)
    var error by mutableStateOf<String?>(null)
    var favorites by mutableStateOf(read("favorites"))
        private set
    var recents by mutableStateOf(read("recents"))
        private set

    var activeTrack by mutableStateOf<JamTrack?>(null)
        private set

    fun updatePlayer() {
        revision++
        activeTrack = player?.currentMediaItem?.mediaMetadata?.extras?.getString("onechat.jam")?.let(::parseJam)
        if (player?.isPlaying == true) {
            error = null
            recent()
        }
    }

    fun play(track: JamTrack, enqueue: Boolean = false) {
        val controller = player ?: return
        error = null
        val item = mediaItem(track)
        if (enqueue && controller.mediaItemCount > 0) {
            controller.addMediaItem(item)
        } else {
            val index = (0 until controller.mediaItemCount).firstOrNull {
                controller.getMediaItemAt(it).mediaId == item.mediaId
            }
            if (index == null) {
                // Play the selection immediately while preserving the rest of the queue.
                controller.addMediaItem(item)
                controller.seekToDefaultPosition(controller.mediaItemCount - 1)
            } else if (index != controller.currentMediaItemIndex) {
                controller.seekToDefaultPosition(index)
            }
            controller.prepare()
            controller.play()
        }
    }

    fun stop() {
        player?.clearMediaItems()
    }

    private fun recent() {
        val track = activeTrack ?: return
        if (recents.firstOrNull() == track) return
        recents = (listOf(track) + recents.filterNot { it.key == track.key }).take(40)
        write("recents", recents)
    }

    fun favorite(track: JamTrack) {
        favorites = if (favorites.any { it.key == track.key }) favorites.filterNot { it.key == track.key }
        else (listOf(track) + favorites).take(100)
        write("favorites", favorites)
    }

    private fun read(key: String): List<JamTrack> = runCatching {
        val entries = JSONArray(preferences.getString(key, "[]"))
        List(entries.length()) { entries.getString(it) }.mapNotNull(::parseJam)
    }.getOrDefault(emptyList())

    private fun write(key: String, entries: List<JamTrack>) {
        preferences.edit().putString(key, JSONArray(entries.map { it.share() }).toString()).apply()
    }

    private fun mediaItem(track: JamTrack): MediaItem = MediaItem.Builder()
        .setMediaId(track.key)
        .setUri(track.url)
        .apply { if (track.hls) setMimeType(MimeTypes.APPLICATION_M3U8) }
        .setMediaMetadata(MediaMetadata.Builder().setTitle(track.name).setArtist(track.artist)
            .setExtras(Bundle().apply { putString("onechat.jam", track.share()) }).build())
        .build()
}

@OptIn(UnstableApi::class)
@Composable
internal fun rememberJam(accountId: String): JamState {
    val context = LocalContext.current.applicationContext
    val state = remember(accountId) { JamState(context, accountId) }
    DisposableEffect(state) {
        val token = SessionToken(context, ComponentName(context, JamService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        var disposed = false
        val handler = Handler(Looper.getMainLooper())
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                state.updatePlayer()
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                state.error = "Playback interrupted. Tap Play to retry."
            }
        }
        future.addListener({
            if (!disposed) {
                val result = runCatching { future.get() }.getOrNull()
                state.player = result
                result?.addListener(listener)
                state.updatePlayer()
                if (result == null) state.error = "Could not connect to the audio player."
            }
        }, Executor { handler.post(it) })
        onDispose {
            disposed = true
            state.player?.removeListener(listener)
            state.player = null
            MediaController.releaseFuture(future)
        }
    }
    return state
}

@Composable
internal fun JamScreen(jam: JamState, modifier: Modifier = Modifier) {
    val catalog = remember { JamCatalog() }
    var source by rememberSaveable { mutableStateOf("Radio") }
    var query by rememberSaveable { mutableStateOf("") }
    var requestedQuery by rememberSaveable { mutableStateOf("") }
    var refresh by rememberSaveable { mutableIntStateOf(0) }
    var catalogTracks by remember { mutableStateOf(emptyList<JamTrack>()) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    val discover = source == "Radio" || source == "Audius"
    LaunchedEffect(source, requestedQuery, refresh) {
        catalogTracks = emptyList()
        notice = null
        if (!discover) return@LaunchedEffect
        busy = true
        val results = withContext(Dispatchers.IO) {
            runCatching {
                if (source == "Radio") catalog.radio(requestedQuery) else catalog.audius(requestedQuery)
            }
        }
        catalogTracks = results.getOrDefault(emptyList())
        if (results.isFailure) notice = "Could not load music. Try searching again."
        busy = false
    }
    val tracks = when (source) {
        "Favorites" -> jam.favorites
        "Recents" -> jam.recents
        else -> catalogTracks
    }
    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (name in listOf("Radio", "Audius", "Favorites", "Recents", "Queue")) {
                FilterChip(selected = source == name, onClick = { source = name }, label = { Text(name) })
            }
        }
        if (discover) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    query, { query = it }, label = { Text("Search $source") }, singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = onechatFieldColors(),
                )
                TextButton(onClick = { requestedQuery = query.trim(); refresh++ }, enabled = !busy) { Text("Search") }
            }
            if (busy) Text("Loading…", Modifier.padding(8.dp))
            notice?.let { OnechatNotice(it, Modifier.padding(vertical = 8.dp)) }
        }
        if (source == "Queue") {
            JamQueue(jam)
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (tracks.isEmpty() && !(discover && busy)) item {
                    OnechatPanel { Text("No tracks to show.", style = MaterialTheme.typography.bodyMedium) }
                }
                items(tracks, key = { it.key }) { track ->
                    OnechatPanel {
                        Text(track.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (track.artist.isNotBlank()) Text(
                            track.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { jam.play(track) }, enabled = jam.player != null) { Text("Play") }
                            TextButton(onClick = { jam.play(track, enqueue = true) }, enabled = jam.player != null) { Text("Queue") }
                            TextButton(onClick = { jam.favorite(track) }) {
                                Text(if (jam.favorites.any { it.key == track.key }) "Unfavorite" else "Favorite")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JamQueue(jam: JamState) {
    val controller = jam.player
    val entries = remember(controller, jam.revision) {
        List(controller?.mediaItemCount ?: 0) { controller?.getMediaItemAt(it) }
    }
    LazyColumn(
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (entries.isEmpty()) item { OnechatPanel { Text("The queue is empty.") } }
        items(entries.size) { index ->
            val item = entries[index]
            OnechatPanel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(item?.mediaMetadata?.title?.toString().orEmpty(), Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = {
                        controller?.seekToDefaultPosition(index)
                        controller?.prepare()
                        controller?.play()
                    }) { Text("Play") }
                    TextButton(onClick = { controller?.removeMediaItem(index) }) { Text("Remove") }
                }
            }
        }
    }
}

@Composable
internal fun JamMiniPlayer(jam: JamState) {
    val controller = jam.player ?: return
    val track = jam.activeTrack
    if (track == null) {
        jam.error?.let { Text(it, Modifier.padding(8.dp)) }
        return
    }
    val state = remember(controller, jam.revision) {
        Triple(controller.isPlaying, controller.duration, controller.isCurrentMediaItemSeekable)
    }
    var position by remember(controller, track.key) { mutableLongStateOf(controller.currentPosition) }
    var seek by remember(track.key) { mutableStateOf<Float?>(null) }
    LaunchedEffect(controller, track.key) {
        while (true) {
            position = controller.currentPosition
            delay(500)
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, end = 12.dp)) {
            Text(track.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { controller.seekToPreviousMediaItem() }, enabled = controller.hasPreviousMediaItem()) { Text("Prev") }
                TextButton(onClick = {
                    if (state.first) controller.pause()
                    else {
                        if (controller.playbackState == Player.STATE_IDLE) controller.prepare()
                        controller.play()
                    }
                }) { Text(if (state.first) "Pause" else "Play") }
                TextButton(onClick = { controller.seekToNextMediaItem() }, enabled = controller.hasNextMediaItem()) { Text("Next") }
                TextButton(onClick = jam::stop) { Text("Stop") }
            }
            if (state.third && state.second > 0) {
                Slider(
                    value = seek ?: (position.toDouble() / state.second).toFloat().coerceIn(0f, 1f),
                    onValueChange = { seek = it },
                    onValueChangeFinished = {
                        seek?.let { controller.seekTo((it * state.second).toLong()) }
                        seek = null
                    },
                )
            }
            jam.error?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
        }
    }
}
