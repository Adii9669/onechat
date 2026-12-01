package com.onechat.app.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun FullScreenEditor(
    title: String,
    action: String,
    canSubmit: Boolean,
    busy: Boolean,
    onClose: () -> Unit,
    onSubmit: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = { if (!busy) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val entrance = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(visibleState = entrance, enter = slideInVertically { it }) {
            Surface(Modifier.fillMaxSize(), color = OcBgSidebar) {
                Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onClose, enabled = !busy) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close editor")
                        }
                        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        Button(onClick = onSubmit, enabled = canSubmit && !busy, shape = MaterialTheme.shapes.medium) {
                            Text(action)
                        }
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else HorizontalDivider()
                    content()
                }
            }
        }
    }
}
