package com.lenscraft.camera.ui.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenscraft.camera.model.CreativeEffects
import com.lenscraft.camera.model.FrameStyle
import com.lenscraft.camera.model.GridMode
import com.lenscraft.camera.model.LightLeakStyle
import com.lenscraft.camera.model.OverlayPosition
import com.lenscraft.camera.model.PortraitConfig
import com.lenscraft.camera.model.ScreenFlashTint
import com.lenscraft.camera.model.WatermarkConfig
import com.lenscraft.camera.ui.theme.LensAccent
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun GridOverlay(gridMode: GridMode, modifier: Modifier = Modifier) {
    if (gridMode == GridMode.NONE) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val lineColor = Color.White.copy(alpha = 0.4f)
        val stroke = 1.dp.toPx()
        when (gridMode) {
            GridMode.NONE -> Unit
            GridMode.RULE_OF_THIRDS -> for (i in 1..2) {
                drawLine(lineColor, Offset(size.width * i / 3f, 0f), Offset(size.width * i / 3f, size.height), stroke)
                drawLine(lineColor, Offset(0f, size.height * i / 3f), Offset(size.width, size.height * i / 3f), stroke)
            }
            GridMode.GOLDEN_RATIO -> {
                val phi = 0.382f
                drawLine(lineColor, Offset(size.width * phi, 0f), Offset(size.width * phi, size.height), stroke)
                drawLine(lineColor, Offset(size.width * (1f - phi), 0f), Offset(size.width * (1f - phi), size.height), stroke)
                drawLine(lineColor, Offset(0f, size.height * phi), Offset(size.width, size.height * phi), stroke)
                drawLine(lineColor, Offset(0f, size.height * (1f - phi)), Offset(size.width, size.height * (1f - phi)), stroke)
            }
            GridMode.SQUARE -> {
                val side = min(size.width, size.height)
                drawRect(lineColor.copy(alpha = 0.7f), Offset((size.width - side) / 2f, (size.height - side) / 2f), Size(side, side), style = Stroke(stroke * 1.4f))
            }
            GridMode.CROSSHAIR -> {
                val cx = size.width / 2f; val cy = size.height / 2f; val arm = 18.dp.toPx()
                drawLine(lineColor.copy(alpha = 0.85f), Offset(cx - arm, cy), Offset(cx + arm, cy), stroke * 1.6f)
                drawLine(lineColor.copy(alpha = 0.85f), Offset(cx, cy - arm), Offset(cx, cy + arm), stroke * 1.6f)
                drawCircle(lineColor.copy(alpha = 0.5f), radius = 26.dp.toPx(), center = Offset(cx, cy), style = Stroke(stroke))
            }
        }
    }
}

/** Live Spirit Horizon Level that turns mint-green when perfectly straight. */
@Composable
fun HorizonLevelOverlay(rollDeg: Float, modifier: Modifier = Modifier) {
    val isLevel = abs(rollDeg) <= 1.5f
    val color = if (isLevel) LensAccent else Color.White.copy(alpha = 0.55f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val halfSpan = 56.dp.toPx()
        // Static reference ticks
        drawLine(color.copy(alpha = 0.45f), Offset(cx - halfSpan - 12.dp.toPx(), cy), Offset(cx - halfSpan + 2.dp.toPx(), cy), 1.5.dp.toPx())
        drawLine(color.copy(alpha = 0.45f), Offset(cx + halfSpan - 2.dp.toPx(), cy), Offset(cx + halfSpan + 12.dp.toPx(), cy), 1.5.dp.toPx())
        // Tilting bubble line
        rotate(degrees = rollDeg.coerceIn(-25f, 25f), pivot = Offset(cx, cy)) {
            drawLine(color, Offset(cx - halfSpan + 8.dp.toPx(), cy), Offset(cx + halfSpan - 8.dp.toPx(), cy), if (isLevel) 2.5.dp.toPx() else 1.5.dp.toPx())
        }
    }
}

/** Live Creative Overlays: Light Leak, Vignette & Retro Quartz Date Stamp. */
@Composable
fun CreativeEffectsOverlay(creative: CreativeEffects, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (creative.lightLeak != LightLeakStyle.NONE) {
            val brush = when (creative.lightLeak) {
                LightLeakStyle.NONE -> null
                LightLeakStyle.WARM_SUN -> Brush.radialGradient(
                    colors = listOf(Color(0x88FFBE5A), Color(0x38FF6E28), Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.14f),
                    radius = max(size.width, size.height) * 0.65f
                )
                LightLeakStyle.SUNSET -> Brush.linearGradient(
                    colors = listOf(Color(0x80FF5A78), Color(0x35FFA53C), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                LightLeakStyle.NEON_PRISM -> Brush.linearGradient(
                    colors = listOf(Color(0x705EEAD4), Color.Transparent, Color(0x75EC4899)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height * 0.85f)
                )
                LightLeakStyle.RETRO_BURN -> Brush.radialGradient(
                    colors = listOf(Color(0xA0FF5014), Color(0x45FFA028), Color.Transparent),
                    center = Offset(size.width * 0.94f, size.height * 0.86f),
                    radius = max(size.width, size.height) * 0.58f
                )
            }
            brush?.let { drawRect(brush = it, blendMode = BlendMode.Screen) }
        }

        if (creative.vignette > 0.02f) {
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = creative.vignette.coerceIn(0f, 1f) * 0.68f)
                    ),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = max(size.width, size.height) * 0.68f
                )
            )
        }
    }

    if (creative.retroDateStamp) {
        val text = remember { SimpleDateFormat("''yy MM dd", Locale.US).format(Date()) }
        Box(modifier = modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.BottomEnd) {
            Text(
                text = text,
                style = TextStyle(
                    color = Color(0xFFFFC454),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    shadow = Shadow(color = Color(0xDDFF4400), offset = Offset.Zero, blurRadius = 8f)
                )
            )
        }
    }
}

/** Bright soft glowing frame for low-light front selfies. */
@Composable
fun ScreenRingFlashOverlay(tint: ScreenFlashTint, modifier: Modifier = Modifier) {
    if (tint == ScreenFlashTint.OFF) return
    val base = Color(tint.colorArgb)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(base.copy(alpha = 0.86f))
            .border(28.dp, base)
    )
}

@Composable
fun PortraitDepthOverlay(config: PortraitConfig, modifier: Modifier = Modifier) {
    val strength = ((8.0f - config.apertureFStop) / (8.0f - 1.4f)).coerceIn(0.1f, 1f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = config.focusX * size.width
        val cy = config.focusY * size.height
        val radius = min(size.width, size.height) * (0.38f + (1f - strength) * 0.14f)
        if (config.subtleVignette) {
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.30f * strength)
                    ),
                    center = Offset(cx, cy),
                    radius = max(size.width, size.height) * 0.68f
                )
            )
        }
        drawOval(
            color = LensAccent.copy(alpha = 0.32f),
            topLeft = Offset(cx - radius * 0.65f, cy - radius * 0.82f),
            size = Size(radius * 1.3f, radius * 1.64f),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
fun ProHistogramOverlay(bins: FloatArray, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(104.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.56f))
            .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (bins.isEmpty()) return@Canvas
            val maxVal = bins.maxOrNull()?.coerceAtLeast(0.01f) ?: 1f
            val stepX = size.width / (bins.size - 1).coerceAtLeast(1)
            val path = Path().apply {
                moveTo(0f, size.height)
                bins.forEachIndexed { idx, v -> lineTo(idx * stepX, size.height - (v / maxVal).coerceIn(0f, 1f) * size.height) }
                lineTo(size.width, size.height); close()
            }
            drawPath(path, Brush.verticalGradient(listOf(LensAccent.copy(alpha = 0.72f), Color.White.copy(alpha = 0.18f))))
        }
    }
}

@Composable
fun FrameOverlay(frameStyle: FrameStyle, modifier: Modifier = Modifier) {
    if (frameStyle == FrameStyle.NONE) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val minSide = min(size.width, size.height)
        when (frameStyle) {
            FrameStyle.NONE -> Unit
            FrameStyle.THIN_WHITE -> { val b = minSide * 0.032f; drawFrameBorders(Color.White, b, b, b, b) }
            FrameStyle.POLAROID -> drawFrameBorders(Color(0xFFF7F5F0), minSide * 0.055f, minSide * 0.055f, minSide * 0.055f, minSide * 0.22f)
            FrameStyle.CINEMA_BARS -> {
                val barH = size.height * 0.11f
                drawRect(Color.Black, Offset.Zero, Size(size.width, barH))
                drawRect(Color.Black, Offset(0f, size.height - barH), Size(size.width, barH))
            }
            FrameStyle.DARK_MATTE -> { val b = minSide * 0.05f; drawFrameBorders(Color(0xFF111318), b, b, b, b) }
            FrameStyle.NEON_ACCENT -> {
                val b = minSide * 0.024f; drawFrameBorders(Color(0xFF0A0B0E), b, b, b, b)
                val inset = b * 0.55f
                drawRect(Color(0xFFB8B1A6), Offset(inset, inset), Size(size.width - inset * 2f, size.height - inset * 2f), style = Stroke((minSide * 0.008f).coerceAtLeast(2.dp.toPx())))
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFrameBorders(color: Color, left: Float, top: Float, right: Float, bottom: Float) {
    drawRect(color, Offset.Zero, Size(size.width, top))
    drawRect(color, Offset(0f, size.height - bottom), Size(size.width, bottom))
    drawRect(color, Offset.Zero, Size(left, size.height))
    drawRect(color, Offset(size.width - right, 0f), Size(right, size.height))
}

@Composable
fun WatermarkPreviewOverlay(config: WatermarkConfig, frameStyle: FrameStyle, modifier: Modifier = Modifier) {
    var timestampText by remember(config.timestampFormat) { mutableStateOf("") }
    LaunchedEffect(config.showTimestamp, config.timestampFormat) {
        if (!config.showTimestamp) return@LaunchedEffect
        while (true) {
            timestampText = runCatching { SimpleDateFormat(config.timestampFormat, Locale.getDefault()).format(Date()) }
                .getOrElse { SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(Date()) }
            delay(15_000L)
        }
    }
    val lines = buildList {
        if (config.customText.isNotBlank()) add(config.customText.trim())
        if (config.showWatermark && config.watermarkText.isNotBlank()) add(config.watermarkText.trim())
        if (config.showTimestamp && timestampText.isNotBlank()) add(timestampText)
    }
    if (lines.isEmpty()) return

    val alignment = when (config.position) {
        OverlayPosition.TOP_LEFT -> Alignment.TopStart
        OverlayPosition.TOP_RIGHT -> Alignment.TopEnd
        OverlayPosition.BOTTOM_LEFT -> Alignment.BottomStart
        OverlayPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
        OverlayPosition.CENTER -> Alignment.Center
    }
    val horizontalAlignment = when (config.position) {
        OverlayPosition.TOP_LEFT, OverlayPosition.BOTTOM_LEFT -> Alignment.Start
        OverlayPosition.TOP_RIGHT, OverlayPosition.BOTTOM_RIGHT -> Alignment.End
        OverlayPosition.CENTER -> Alignment.CenterHorizontally
    }
    val textAlign = when (config.position) {
        OverlayPosition.TOP_LEFT, OverlayPosition.BOTTOM_LEFT -> TextAlign.Start
        OverlayPosition.TOP_RIGHT, OverlayPosition.BOTTOM_RIGHT -> TextAlign.End
        OverlayPosition.CENTER -> TextAlign.Center
    }
    val resolvedColor = if (frameStyle == FrameStyle.POLAROID && config.textColorArgb == 0xFFFFFFFF.toInt()) Color(0xFF22252A) else Color(config.textColorArgb)

    Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = alignment) {
        Column(horizontalAlignment = horizontalAlignment) {
            lines.forEach { line ->
                Text(
                    text = line,
                    style = TextStyle(
                        color = resolvedColor.copy(alpha = config.textOpacity.coerceIn(0.1f, 1f)),
                        fontSize = config.textSizeSp.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = textAlign,
                        shadow = if (frameStyle == FrameStyle.POLAROID) null else Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1.5f), 4f)
                    )
                )
            }
        }
    }
}
