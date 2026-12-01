package com.onechat.app.connect

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun AttachmentGallery(
    enabled: Boolean,
    onBrowse: () -> Unit,
    onCamera: () -> Unit,
    onSelect: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val supportsGallery = Build.VERSION.SDK_INT >= 29
    val permissions = remember {
        when {
            Build.VERSION.SDK_INT >= 34 -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
            Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    var revision by remember { mutableIntStateOf(0) }
    val requestAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        revision++
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) revision++
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val hasAccess = remember(revision) {
        supportsGallery && permissions.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    }
    val recent by produceState(emptyList<GalleryItem>(), hasAccess, revision) {
        value = if (hasAccess) withContext(Dispatchers.IO) { recentMedia(context.contentResolver) }
        else emptyList()
    }
    if (!hasAccess) {
        Column(
            modifier = Modifier.fillMaxWidth().height(172.dp).padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Text("Photos & videos", style = MaterialTheme.typography.titleMedium)
            if (supportsGallery) {
                Text(
                    "Allow access to show recent media here.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(enabled = enabled, onClick = { requestAccess.launch(permissions) }) { Text("Allow access") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(enabled = enabled, onClick = onBrowse) { Text("Browse photos") }
                TextButton(enabled = enabled, onClick = onCamera) { Text("Camera") }
            }
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Photos & videos", style = MaterialTheme.typography.titleSmall)
        OutlinedButton(enabled = enabled, onClick = { requestAccess.launch(permissions) }) { Text("Manage access") }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxWidth().height(160.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            GalleryTile("Camera", enabled, onCamera, icon = android.R.drawable.ic_menu_camera)
        }
        item {
            GalleryTile("Browse photos", enabled, onBrowse, icon = android.R.drawable.ic_menu_gallery)
        }
        items(recent, key = { it.uri }) { item ->
            val thumbnail by produceState<Bitmap?>(null, item.uri, revision) {
                value = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.loadThumbnail(item.uri, Size(240, 240), null) }.getOrNull()
                }
            }
            val label = if (item.video) "Video" else "Photo"
            GalleryTile(label, enabled, { onSelect(item.uri) }, thumbnail)
        }
    }
}

@Composable
private fun GalleryTile(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    thumbnail: Bitmap? = null,
    icon: Int? = null,
) {
    Box(
        Modifier.fillMaxWidth().aspectRatio(1.35f).clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (thumbnail != null) {
            Image(thumbnail.asImageBitmap(), contentDescription = label, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (icon != null) Icon(painterResource(icon), contentDescription = null)
                Text(label, Modifier.padding(5.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private data class GalleryItem(val uri: Uri, val added: Long, val video: Boolean)

private fun recentMedia(resolver: ContentResolver): List<GalleryItem> {
    val collections = listOf(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
    return collections.flatMapIndexed { index, collection ->
        runCatching {
            val columns = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED)
            resolver.query(collection, columns, null, null, "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(GalleryItem(ContentUris.withAppendedId(collection, cursor.getLong(0)), cursor.getLong(1), index == 1))
                    }
                }
            }.orEmpty()
        }.getOrDefault(emptyList())
    }.sortedByDescending { it.added }
}
