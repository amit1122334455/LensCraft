package com.lenscraft.camera.ui.gallery

import android.content.Intent
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.lenscraft.camera.model.CapturedMedia
import com.lenscraft.camera.model.ExportConfig
import com.lenscraft.camera.model.ExportFormat
import com.lenscraft.camera.ui.camera.OptionChip
import com.lenscraft.camera.ui.theme.LensAccent
import com.lenscraft.camera.ui.theme.LensBlack
import com.lenscraft.camera.ui.theme.LensDivider
import com.lenscraft.camera.ui.theme.LensRecordRed
import com.lenscraft.camera.ui.theme.LensSurface
import com.lenscraft.camera.ui.theme.LensSurfaceVariant
import com.lenscraft.camera.ui.theme.LensTextPrimary
import com.lenscraft.camera.ui.theme.LensTextSecondary
import com.lenscraft.camera.util.MediaRepository
import kotlin.math.roundToInt

@Composable
fun GalleryScreen(
    items: List<CapturedMedia>,
    isLoading: Boolean,
    defaultExportConfig: ExportConfig,
    onBack: () -> Unit,
    onDelete: (CapturedMedia, () -> Unit) -> Unit,
    onReExport: (CapturedMedia, ExportConfig, Int, (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedItem by remember { mutableStateOf<CapturedMedia?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LensBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to camera",
                        tint = LensTextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gallery", color = LensTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${items.size} item${if (items.size == 1) "" else "s"} in LensCraft",
                        color = LensTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            when {
                isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = LensAccent)
                }

                items.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No captures yet", color = LensTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        Text("Photos and videos you shoot appear here", color = LensTextSecondary, fontSize = 13.sp)
                    }
                }

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = 6.dp,
                        end = 6.dp,
                        top = 4.dp,
                        bottom = 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    items(items, key = { "${it.isVideo}_${it.id}" }) { media ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(LensSurfaceVariant)
                                .clickable { selectedItem = media }
                        ) {
                            AsyncImage(
                                model = media.uri,
                                contentDescription = media.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (media.isVideo) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Video",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        MediaRepository.formatDuration(media.durationMs),
                                        color = Color.White,
                                        fontSize = 10.sp
                                    )
                                }
                            } else {
                                val badge = when {
                                    media.mimeType.contains("png", true) -> "PNG"
                                    media.mimeType.contains("webp", true) -> "WEBP"
                                    else -> "JPG"
                                }
                                Text(
                                    text = badge,
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen viewer
        selectedItem?.let { media ->
            MediaViewerOverlay(
                media = media,
                defaultExportConfig = defaultExportConfig,
                onDismiss = { selectedItem = null },
                onDelete = {
                    onDelete(media) { selectedItem = null }
                },
                onReExport = { cfg, scale, done ->
                    onReExport(media, cfg, scale, done)
                }
            )
        }
    }
}

@Composable
private fun MediaViewerOverlay(
    media: CapturedMedia,
    defaultExportConfig: ExportConfig,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onReExport: (ExportConfig, Int, (Boolean) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var scale by remember(media.id) { mutableFloatStateOf(1f) }
    var offset by remember(media.id) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Content
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (media.isVideo) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(media.uri)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = media.uri,
                    contentDescription = media.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(media.id) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                offset = if (nextScale > 1f) offset + pan else Offset.Zero
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }
        }

        // Top info bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    media.displayName,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    if (media.width > 0 && media.height > 0) append("${media.width}×${media.height}  •  ")
                    append(MediaRepository.formatBytes(media.sizeBytes))
                }
                Text(meta, color = LensTextSecondary, fontSize = 11.sp)
            }
        }

        // Bottom actions bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.65f))
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ViewerAction("Share", Icons.Rounded.Share) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = media.mimeType
                    putExtra(Intent.EXTRA_STREAM, media.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share media"))
            }

            if (!media.isVideo) {
                ViewerAction("Export", Icons.Rounded.FileDownload, tint = LensAccent) {
                    showExportDialog = true
                }
            }

            ViewerAction("Delete", Icons.Rounded.DeleteOutline, tint = LensRecordRed) {
                showDeleteConfirm = true
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = LensSurface,
            title = { Text("Delete this item?", color = LensTextPrimary) },
            text = { Text("This removes ${media.displayName} from your device.", color = LensTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("Delete", color = LensRecordRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = LensTextPrimary)
                }
            }
        )
    }

    if (showExportDialog) {
        ReExportDialog(
            initialConfig = defaultExportConfig,
            onDismiss = { showExportDialog = false },
            onConfirm = { config, scalePct, done ->
                onReExport(config, scalePct) { ok ->
                    done(ok)
                    if (ok) showExportDialog = false
                }
            }
        )
    }
}

@Composable
private fun ViewerAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ReExportDialog(
    initialConfig: ExportConfig,
    onDismiss: () -> Unit,
    onConfirm: (ExportConfig, Int, (Boolean) -> Unit) -> Unit
) {
    var format by remember { mutableStateOf(initialConfig.format) }
    var quality by remember { mutableIntStateOf(initialConfig.quality) }
    var scalePct by remember { mutableIntStateOf(100) }
    var isExporting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        containerColor = LensSurface,
        title = { Text("Custom Export", color = LensTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Format", color = LensTextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { f ->
                        OptionChip(f.label, format == f) { format = f }
                    }
                }

                if (format != ExportFormat.PNG) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Quality", color = LensTextSecondary, fontSize = 12.sp)
                            Text("$quality%", color = LensAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Slider(
                            value = quality.toFloat(),
                            onValueChange = { quality = it.roundToInt() },
                            valueRange = 10f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = LensAccent,
                                activeTrackColor = LensAccent,
                                inactiveTrackColor = LensSurfaceVariant
                            )
                        )
                    }
                }

                Text("Scale", color = LensTextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100, 75, 50).forEach { pct ->
                        OptionChip("$pct%", scalePct == pct) { scalePct = pct }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isExporting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LensAccent,
                    contentColor = Color(0xFF042F2E)
                ),
                onClick = {
                    isExporting = true
                    onConfirm(ExportConfig(format, quality), scalePct) {
                        isExporting = false
                    }
                }
            ) {
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save Copy")
            }
        },
        dismissButton = {
            TextButton(enabled = !isExporting, onClick = onDismiss) {
                Text("Cancel", color = LensTextSecondary)
            }
        }
    )
}
