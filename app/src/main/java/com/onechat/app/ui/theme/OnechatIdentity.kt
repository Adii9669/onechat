package com.onechat.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun OnechatMark(size: Dp = 40.dp, fill: Color = OcAccent, ink: Color = Color.White) {
    val shape = RoundedCornerShape(size * .28f)
    Box(
        Modifier.size(size).background(fill, shape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * .58f)) {
            val w = this.size.width
            val h = this.size.height
            drawRoundRect(ink, Offset(0f, h * .14f), Size(w, h * .66f), CornerRadius(w * .2f))
            val tail = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * .18f, h * .66f)
                lineTo(w * .18f, h * .97f)
                lineTo(w * .48f, h * .74f)
                close()
            }
            drawPath(tail, ink)
            repeat(3) { i -> drawCircle(fill, w * .055f, Offset(w * (.29f + .21f * i), h * .46f)) }
        }
    }
}

@Composable
internal fun OnechatAvatar(name: String, channel: Boolean = false, size: Dp = 44.dp) {
    val initials = name.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        .take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "?" }
    val tint = OcAccentHover
    val background = if (channel) Color(0xFF272039) else Color(0xFF1E2025)
    val shape = CircleShape
    Box(
        Modifier.size(size).background(background, shape).border(1.dp, tint.copy(alpha = .18f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (channel) "#" else initials, color = tint, style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
internal fun OnechatPanel(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}
