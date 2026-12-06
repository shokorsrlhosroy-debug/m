package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmeraldAccent

@Composable
fun GitHubBrandIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = ForgeEmeraldAccent
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        // Code brackets </> matching GitHub badge aesthetic in reference screenshot
        val left = Path().apply {
            moveTo(w * 0.36f, h * 0.28f)
            lineTo(w * 0.14f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.72f)
        }
        val right = Path().apply {
            moveTo(w * 0.64f, h * 0.28f)
            lineTo(w * 0.86f, h * 0.50f)
            lineTo(w * 0.64f, h * 0.72f)
        }
        drawPath(left, color = tint, style = stroke)
        drawPath(right, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = Offset(w * 0.56f, h * 0.24f),
            end = Offset(w * 0.44f, h * 0.76f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun GeminiBrandIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = ForgeCyan
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, h * 0.08f)
            quadraticTo(cx, cy, w * 0.92f, cy)
            quadraticTo(cx, cy, cx, h * 0.92f)
            quadraticTo(cx, cy, w * 0.08f, cy)
            quadraticTo(cx, cy, cx, h * 0.08f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
fun GroqBrandIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = Color(0xFFF97316)
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.55f, h * 0.10f)
            lineTo(w * 0.20f, h * 0.55f)
            lineTo(w * 0.48f, h * 0.55f)
            lineTo(w * 0.42f, h * 0.90f)
            lineTo(w * 0.80f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
fun AiBotBadgeIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = ForgeEmeraldAccent
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Antenna
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.12f),
            end = Offset(w * 0.5f, h * 0.28f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
        drawCircle(color = tint, radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.12f))
        // Head rounded rect
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.28f),
            size = Size(w * 0.68f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        // Eyes cut out in dark
        val eyeColor = Color(0xFF103230)
        drawCircle(color = eyeColor, radius = w * 0.075f, center = Offset(w * 0.36f, h * 0.53f))
        drawCircle(color = eyeColor, radius = w * 0.075f, center = Offset(w * 0.64f, h * 0.53f))
    }
}
