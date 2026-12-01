package com.onechat.app.connect

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.onechat.app.ui.theme.onechatFieldColors
import com.onechat.app.ui.theme.OnechatNotice
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.onechat.app.ui.theme.OnechatDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

private data class Place(val name: String, val address: String, val latitude: Double, val longitude: Double) {
    val label get() = if (address.isBlank()) name else "$name ($address)"
}

private class PlaceSearch {
    private val client = OkHttpClient.Builder().callTimeout(8, TimeUnit.SECONDS).followSslRedirects(false).build()

    fun find(query: String): List<Place> {
        val url = "https://photon.komoot.io/api/".toHttpUrl().newBuilder()
            .addQueryParameter("q", query).addQueryParameter("limit", "6").build()
        return client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Place search unavailable")
            val payload = response.body?.string() ?: throw IOException("Place search returned no data")
            val features = JSONObject(payload).getJSONArray("features")
            (0 until minOf(features.length(), 6)).mapNotNull { index ->
                val feature = features.optJSONObject(index) ?: return@mapNotNull null
                val coordinates = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
                val lon = coordinates.optDouble(0)
                val lat = coordinates.optDouble(1)
                if (lon !in -180.0..180.0 || lat !in -90.0..90.0) return@mapNotNull null
                val properties = feature.optJSONObject("properties") ?: return@mapNotNull null
                fun text(key: String) = properties.optString(key).takeUnless { properties.isNull(key) || it.isBlank() }
                val street = listOfNotNull(text("housenumber"), text("street")).joinToString(" ")
                val locality = text("city") ?: text("town") ?: text("village")
                val name = text("name") ?: street.takeIf(String::isNotBlank) ?: locality ?: text("country")
                    ?: return@mapNotNull null
                val address = listOfNotNull(street, locality, text("state"), text("country"))
                    .filter { it.isNotBlank() && it != name }.distinct().joinToString(", ")
                Place(name, address, lat, lon)
            }
        }
    }
}

@Composable
internal fun PlacePicker(onDismiss: () -> Unit, onUse: (String) -> Unit) {
    val service = remember { PlaceSearch() }
    val context = LocalContext.current
    var locating by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) locating = true
        else locationStatus = "Location access was declined. You can still search for a place."
    }
    var query by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf<String?>(null) }
    var searchAttempt by rememberSaveable { mutableStateOf(0) }
    var results by remember { mutableStateOf(emptyList<Place>()) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(search, searchAttempt) {
        val value = search ?: return@LaunchedEffect
        loading = true
        status = null
        results = emptyList()
        val result = withContext(Dispatchers.IO) { runCatching { service.find(value) } }
        results = result.getOrDefault(emptyList())
        status = if (result.isFailure) "Search unavailable. You can still share the place name."
        else if (results.isEmpty()) "No matching places." else null
        loading = false
    }
    fun use(label: String, target: String) {
        val url = "https://www.google.com/maps/search/".toHttpUrl().newBuilder()
            .addQueryParameter("api", "1").addQueryParameter("query", target).build()
        val name = label.lineSequence().map(String::trim).filter(String::isNotEmpty).joinToString(" ")
        onUse("Place: $name\n$url")
    }
    LaunchedEffect(locating) {
        if (!locating) return@LaunchedEffect
        locationStatus = null
        val location = try {
            withTimeoutOrNull(12_000) { currentLocation(context) }
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
        locating = false
        if (location == null) locationStatus = "Current location is unavailable. Check that location is on or search for a place."
        else use("Current location", "${location.latitude},${location.longitude}")
    }
    OnechatDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share a place") },
        text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(query, { query = it.take(200) }, label = { Text("Place or address") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), colors = onechatFieldColors())
                TextButton(enabled = !locating, onClick = {
                    if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        locating = true
                    } else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }) { Text(if (locating) "Finding location…" else "Use current location") }
                locationStatus?.let { OnechatNotice(it) }
                TextButton(onClick = { search = query.trim(); searchAttempt++ }, enabled = query.trim().length >= 2 && !loading) {
                    Text("Search")
                }
                if (loading) Text("Searching…")
                if (search == query.trim()) {
                    status?.let { OnechatNotice(it) }
                    results.forEach { place ->
                        TextButton(onClick = { use(place.label, "${place.latitude},${place.longitude}") }) {
                            Icon(Icons.Outlined.Place, contentDescription = null)
                            Text(place.label, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { use(query.trim(), query.trim()) }, enabled = query.isNotBlank()) {
                Text("Use typed place")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}


@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): Location? {
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    val providers = manager.getProviders(true)
    val provider = listOf(LocationManager.NETWORK_PROVIDER, "fused", LocationManager.GPS_PROVIDER)
        .firstOrNull { it in providers } ?: return null
    return suspendCancellableCoroutine { pending ->
        val cancellation = CancellationSignal()
        pending.invokeOnCancellation { cancellation.cancel() }
        LocationManagerCompat.getCurrentLocation(manager, provider, cancellation, ContextCompat.getMainExecutor(context)) {
            pending.resume(it)
        }
    }
}
