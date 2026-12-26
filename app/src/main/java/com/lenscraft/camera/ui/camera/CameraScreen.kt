package com.lenscraft.camera.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.HapticFeedbackConstants
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.lenscraft.camera.model.CameraUiState
import com.lenscraft.camera.model.CaptureMode
import com.lenscraft.camera.model.DrawerTab
import com.lenscraft.camera.model.FilterPreset
import com.lenscraft.camera.model.FlashModeOption
import com.lenscraft.camera.model.GridMode
import com.lenscraft.camera.model.ScreenFlashTint
import com.lenscraft.camera.model.TimerMode
import com.lenscraft.camera.model.VideoFpsOption
import com.lenscraft.camera.ui.theme.LensAccent
import com.lenscraft.camera.ui.theme.LensBlack
import com.lenscraft.camera.ui.theme.LensGlassBorder
import com.lenscraft.camera.ui.theme.LensRecordRed
import com.lenscraft.camera.ui.theme.LensSurfaceVariant
import com.lenscraft.camera.ui.theme.LensTechCyan
import com.lenscraft.camera.ui.theme.LensTextPrimary
import com.lenscraft.camera.ui.theme.LensTextSecondary
import com.lenscraft.camera.util.ImageProcessor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2

@SuppressLint("MissingPermission")
@Composable
fun CameraScreen(
    state: CameraUiState,
    viewModel: CameraViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()
    var controller by remember { mutableStateOf(CameraControllerHandle(null, null, null)) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var showFlashPulse by remember { mutableStateOf(false) }

    // Live Spirit Horizon Level using accelerometer
    DisposableEffect(state.showHorizonLevel) {
        if (!state.showHorizonLevel) return@DisposableEffect onDispose {}
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val ax = event.values[0]
                val ay = event.values[1]
                val roll = Math.toDegrees(atan2(ax.toDouble(), ay.toDouble())).toFloat()
                viewModel.setHorizonRoll(-roll)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        accel?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { sm.unregisterListener(listener) }
    }

    LaunchedEffect(state.shutterFlashTick) {
        if (state.shutterFlashTick > 0L) {
            showFlashPulse = true
            delay(110L)
            showFlashPulse = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { activeRecording?.stop(); activeRecording = null }
    }

    fun fireSingleShot(isLast: Boolean) {
        val imageCapture = controller.imageCapture ?: run {
            viewModel.showStatus("Camera not ready yet")
            return
        }
        val tempFile = File(context.cacheDir, "raw_${System.currentTimeMillis()}_${(0..999).random()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
        hostView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        viewModel.markShutterFlash()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    if (isLast) viewModel.setScreenFlashActive(false)
                    viewModel.processCapturedPhoto(tempFile, isLastInBurst = isLast)
                }
                override fun onError(exception: ImageCaptureException) {
                    tempFile.delete()
                    if (isLast) viewModel.setScreenFlashActive(false)
                    viewModel.onPhotoCaptureError(exception.message ?: "Error")
                }
            }
        )
    }

    fun capturePhotoOrBurst() {
        val count = state.burstMode.count
        val useRingFlash = state.useFrontCamera && state.selfieConfig.ringFlashTint != ScreenFlashTint.OFF
        scope.launch {
            if (useRingFlash) {
                viewModel.setScreenFlashActive(true)
                delay(280L) // give auto-exposure a beat to balance with the screen glow
            }
            for (i in 1..count) {
                fireSingleShot(isLast = i == count)
                if (i < count) delay(240L)
            }
        }
    }

    fun toggleVideoRecording() {
        val existing = activeRecording
        if (existing != null) { existing.stop(); activeRecording = null; return }
        val videoCapture = controller.videoCapture ?: run { viewModel.showStatus("Video recorder not ready"); return }

        val fps = state.videoConfig.fps.fps
        val name = "LC_VID_${state.videoConfig.quality.label}_${fps}fps_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, ImageProcessor.RELATIVE_VIDEO_DIR)
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "LensCraft").apply { mkdirs() }
                put(MediaStore.MediaColumns.DATA, File(dir, name).absolutePath)
            }
        }
        val mediaStoreOutput = MediaStoreOutputOptions.Builder(context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI).setContentValues(values).build()
        val hasAudioPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        var pending = videoCapture.output.prepareRecording(context, mediaStoreOutput)
        if (state.videoConfig.recordAudio && hasAudioPermission) pending = pending.withAudioEnabled()

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> viewModel.setRecordingState(true, 0L)
                is VideoRecordEvent.Status -> viewModel.setRecordingState(true, event.recordingStats.recordedDurationNanos / 1_000_000_000L)
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    if (!event.hasError()) viewModel.onVideoSaved(event.outputResults.outputUri)
                    else { viewModel.setRecordingState(false, 0L); viewModel.showStatus("Recording error (${event.error})") }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(LensBlack)) {
        // Viewfinder area
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val previewModifier = state.aspectRatio.ratio?.let { ratio ->
                Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(12.dp))
            } ?: Modifier.fillMaxSize()

            Box(modifier = previewModifier) {
                CameraPreview(
                    captureMode = state.captureMode,
                    useFrontCamera = state.useFrontCamera,
                    useUltraWideLens = state.useUltraWideLens,
                    ultraWideCameraId = state.ultraWideCameraId,
                    flashMode = state.flashMode,
                    zoomRatio = state.zoomRatio,
                    filterPreset = state.filterPreset,
                    filterIntensity = state.creative.filterIntensity,
                    adjustments = state.adjustments,
                    selfieConfig = state.selfieConfig,
                    isComparingOriginal = state.isComparingOriginal,
                    videoConfig = state.videoConfig,
                    proSettings = state.proSettings,
                    onControllerReady = { controller = it },
                    onZoomBoundsChanged = viewModel::setZoomBounds,
                    onZoomChanged = viewModel::setZoomRatio,
                    onFlashAvailabilityChanged = viewModel::setHasFlashUnit,
                    onPortraitFocusTapped = viewModel::setPortraitFocus,
                    onProCapabilitiesChanged = viewModel::setProCapabilities,
                    onSupports60FpsChanged = viewModel::setSupports60Fps,
                    onUltraWideInfoChanged = viewModel::setUltraWideInfo,
                    onHistogramUpdated = viewModel::updateHistogram,
                    modifier = Modifier.fillMaxSize()
                )

                if (!state.isComparingOriginal) {
                    if (state.captureMode == CaptureMode.PORTRAIT) {
                        PortraitDepthOverlay(config = state.portraitConfig)
                    }
                    CreativeEffectsOverlay(creative = state.creative)
                    FrameOverlay(frameStyle = state.frameStyle)
                    WatermarkPreviewOverlay(config = state.watermark, frameStyle = state.frameStyle)
                }

                GridOverlay(gridMode = state.gridMode)
                if (state.showHorizonLevel) {
                    HorizonLevelOverlay(rollDeg = state.horizonRollDeg)
                }

                if (state.captureMode == CaptureMode.PRO && state.proSettings.showHistogram) {
                    ProHistogramOverlay(
                        bins = state.histogramBins,
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp)
                    )
                }

                if (state.isComparingOriginal) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("ORIGINAL", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (showFlashPulse) {
                    Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.65f)))
                }
            }
        }

        // Top minimal HUD bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x9E14161A))
                    .border(0.6.dp, LensGlassBorder, CircleShape)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = viewModel::cycleFlashMode, modifier = Modifier.size(34.dp)) {
                    val icon = when (state.flashMode) {
                        FlashModeOption.OFF -> Icons.Rounded.FlashOff
                        FlashModeOption.ON -> Icons.Rounded.FlashOn
                        FlashModeOption.AUTO -> Icons.Rounded.FlashAuto
                        FlashModeOption.TORCH -> Icons.Rounded.FlashlightOn
                    }
                    Icon(icon, contentDescription = "Flash", tint = if (state.flashMode == FlashModeOption.OFF) LensTextPrimary else LensAccent, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = viewModel::cycleGridMode, modifier = Modifier.size(34.dp)) {
                    Icon(if (state.gridMode == GridMode.NONE) Icons.Rounded.GridOff else Icons.Rounded.GridOn, contentDescription = "Grid", tint = if (state.gridMode == GridMode.NONE) LensTextPrimary else LensAccent, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = viewModel::cycleTimerMode, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = if (state.timerMode == TimerMode.OFF) LensTextPrimary else LensAccent, modifier = Modifier.size(18.dp))
                }
            }

            if (state.isRecording) {
                Row(
                    modifier = Modifier.clip(CircleShape).background(LensRecordRed.copy(alpha = 0.92f)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                    Text("${formatSec(state.recordingDurationSec)} · ${state.videoConfig.fps.fps}p", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x9E14161A))
                        .border(0.6.dp, LensGlassBorder, CircleShape)
                        .clickable {
                            when (state.captureMode) {
                                CaptureMode.VIDEO -> {
                                    val nextFps = if (state.videoConfig.fps == VideoFpsOption.FPS_30 && state.videoConfig.supports60Fps) VideoFpsOption.FPS_60 else VideoFpsOption.FPS_30
                                    viewModel.setVideoConfig(state.videoConfig.copy(fps = nextFps))
                                    viewModel.showStatus("Video: ${state.videoConfig.quality.label} ${nextFps.label}", 1300L)
                                }
                                else -> viewModel.selectDrawerTab(DrawerTab.CAMERA)
                            }
                        }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.flagshipEnhance && state.captureMode != CaptureMode.VIDEO) {
                        Text("HDR+", color = LensTechCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(state.aspectRatio.label, color = LensTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    val tag = when (state.captureMode) {
                        CaptureMode.VIDEO -> "${state.videoConfig.quality.label} ${state.videoConfig.fps.fps}"
                        CaptureMode.PORTRAIT -> "f/${"%.1f".format(state.portraitConfig.apertureFStop)}"
                        else -> state.exportConfig.format.label
                    }
                    Text(tag, color = LensAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x9E14161A))
                    .border(0.6.dp, LensGlassBorder, CircleShape)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.setComparingOriginal(!state.isComparingOriginal) },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.Rounded.Compare, contentDescription = "Compare original", tint = if (state.isComparingOriginal) LensAccent else LensTextPrimary, modifier = Modifier.size(19.dp))
                }

                IconButton(onClick = { viewModel.toggleDrawer() }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Customize", tint = if (state.isDrawerOpen) LensAccent else LensTextPrimary, modifier = Modifier.size(19.dp))
                }
            }
        }

        // Screen Ring Flash overlay during low-light selfie capture
        if (state.isScreenFlashActive) {
            ScreenRingFlashOverlay(tint = state.selfieConfig.ringFlashTint)
        }

        if (state.countdownRemaining > 0) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)).clickable { viewModel.cancelCountdown() },
                contentAlignment = Alignment.Center
            ) {
                Text(state.countdownRemaining.toString(), color = Color.White, fontSize = 96.sp, fontWeight = FontWeight.Light)
            }
        }

        AnimatedVisibility(
            visible = state.statusMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars).padding(top = 60.dp)
        ) {
            state.statusMessage?.let { msg ->
                Box(Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.78f)).padding(horizontal = 14.dp, vertical = 7.dp)) {
                    Text(msg, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        // Bottom Controls
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(visible = state.isDrawerOpen, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                ControlDrawer(
                    state = state,
                    onSelectTab = viewModel::selectDrawerTab,
                    onClose = { viewModel.toggleDrawer(false) },
                    onSelectFilter = viewModel::setFilterPreset,
                    onRandomizeLook = viewModel::randomizeLook,
                    onCreativeChange = viewModel::setCreativeEffects,
                    onAdjustmentsChange = viewModel::setAdjustments,
                    onResetAdjustments = viewModel::resetAdjustments,
                    onSelfieChange = viewModel::setSelfieConfig,
                    onSelectFrame = viewModel::setFrameStyle,
                    onWatermarkChange = viewModel::setWatermark,
                    onSelectAspect = viewModel::setAspectRatio,
                    onSelectGrid = viewModel::setGridMode,
                    onSelectTimer = viewModel::setTimerMode,
                    onSelectBurst = viewModel::setBurstMode,
                    onHorizonLevelChange = viewModel::setShowHorizonLevel,
                    onMirrorFrontChange = viewModel::setMirrorFrontCamera,
                    onFlagshipEnhanceChange = viewModel::setFlagshipEnhance,
                    onPhotographicStyleChange = viewModel::setPhotographicStyle,
                    onPortraitConfigChange = viewModel::setPortraitConfig,
                    onExportConfigChange = viewModel::setExportConfig,
                    onVideoConfigChange = viewModel::setVideoConfig
                )
            }

            if (!state.isDrawerOpen && state.captureMode == CaptureMode.PRO) {
                ProControlsBar(pro = state.proSettings, onUpdate = viewModel::setProSettings, onReset = viewModel::resetProSettings)
            }

            if (!state.isDrawerOpen && state.captureMode == CaptureMode.PORTRAIT) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.56f)).padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("f/${"%.1f".format(state.portraitConfig.apertureFStop)}", color = LensAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(38.dp))
                    Slider(
                        value = state.portraitConfig.apertureFStop,
                        onValueChange = { viewModel.setPortraitConfig(state.portraitConfig.copy(apertureFStop = it)) },
                        valueRange = 1.4f..8.0f,
                        colors = SliderDefaults.colors(thumbColor = LensAccent, activeTrackColor = LensAccent, inactiveTrackColor = LensSurfaceVariant),
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                    Text("Bokeh", color = LensTextSecondary, fontSize = 10.sp)
                }
            }

            if (!state.isDrawerOpen) {
                Row(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val zoomSteps = if (state.captureMode == CaptureMode.PORTRAIT) {
                        listOf(1f, 1.5f, 2f).filter { it <= state.maxZoomRatio + 0.1f }
                    } else {
                        buildList {
                            if (!state.useFrontCamera) add(0.5f)
                            add(1f)
                            if (state.maxZoomRatio >= 1.9f) add(2f)
                            if (state.maxZoomRatio >= 2.9f) add(3f)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xA614161A))
                            .border(0.6.dp, LensGlassBorder, CircleShape)
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        zoomSteps.forEach { z ->
                            val active = if (z < 0.75f) {
                                state.useUltraWideLens || state.zoomRatio < 0.78f
                            } else {
                                !state.useUltraWideLens && abs(state.zoomRatio - z) < 0.22f
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) LensAccent.copy(alpha = 0.22f) else Color.Transparent)
                                    .clickable {
                                        if (z < 0.75f) viewModel.selectUltraWideLens(true)
                                        else viewModel.setZoomRatio(z)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                val label = when {
                                    z == 0.5f -> ".5"
                                    z % 1f == 0f -> "${z.toInt()}"
                                    else -> "$z"
                                } + if (active) "×" else ""
                                Text(label, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = if (active) LensAccent else Color.White)
                            }
                        }
                    }

                    if (state.captureMode == CaptureMode.VIDEO) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xA614161A))
                                .border(0.6.dp, if (state.videoConfig.fps == VideoFpsOption.FPS_60) LensAccent.copy(alpha = 0.35f) else LensGlassBorder, CircleShape)
                                .clickable(enabled = !state.isRecording) {
                                    val next = if (state.videoConfig.fps == VideoFpsOption.FPS_30 && state.videoConfig.supports60Fps) VideoFpsOption.FPS_60 else VideoFpsOption.FPS_30
                                    viewModel.setVideoConfig(state.videoConfig.copy(fps = next))
                                }.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text("${state.videoConfig.quality.label} · ${state.videoConfig.fps.fps}", color = if (state.videoConfig.fps == VideoFpsOption.FPS_60) LensAccent else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        if (state.useFrontCamera) {
                            Row(
                                modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.54f)).clickable { viewModel.selectDrawerTab(DrawerTab.SELFIE) }.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.FaceRetouchingNatural, contentDescription = "Selfie Studio", tint = LensAccent, modifier = Modifier.size(13.dp))
                                Text("Selfie", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Row(
                            modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.54f)).clickable { viewModel.selectDrawerTab(DrawerTab.FILTERS) }.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "LUTs", tint = if (state.filterPreset != FilterPreset.NONE) LensAccent else Color.White, modifier = Modifier.size(13.dp))
                            Text(state.filterPreset.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Mode Switcher (horizontally scrollable for narrow phones / large fonts)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.64f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CaptureMode.entries.forEach { mode ->
                    val selected = state.captureMode == mode
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(enabled = !state.isRecording) { viewModel.setCaptureMode(mode) }.padding(horizontal = 13.dp, vertical = 4.dp)) {
                        Text(mode.label.uppercase(), color = if (selected) LensAccent else LensTextSecondary, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, letterSpacing = 0.8.sp)
                        Spacer(Modifier.height(3.dp))
                        Box(Modifier.size(4.dp).clip(CircleShape).background(if (selected) LensAccent else Color.Transparent))
                    }
                }
            }

            // Shutter Deck
            Row(modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.64f)).padding(horizontal = 32.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(LensSurfaceVariant).border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp)).clickable { viewModel.openGallery() }, contentAlignment = Alignment.Center) {
                    if (state.latestMediaUri != null) AsyncImage(model = state.latestMediaUri, contentDescription = "Gallery", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Gallery", tint = LensTextPrimary, modifier = Modifier.size(22.dp))
                }

                Box(
                    modifier = Modifier.size(76.dp).clip(CircleShape).border(3.5.dp, Color.White, CircleShape).clickable {
                        if (state.captureMode == CaptureMode.VIDEO) {
                            if (state.isRecording) toggleVideoRecording() else viewModel.startCountdownOrTrigger { toggleVideoRecording() }
                        } else if (!state.isCapturing) {
                            viewModel.startCountdownOrTrigger { capturePhotoOrBurst() }
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        state.isCapturing -> CircularProgressIndicator(color = LensAccent, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                        state.captureMode == CaptureMode.VIDEO && state.isRecording -> Box(Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(LensRecordRed))
                        state.captureMode == CaptureMode.VIDEO -> Box(Modifier.size(60.dp).clip(CircleShape).background(LensRecordRed))
                        else -> Box(Modifier.size(62.dp).clip(CircleShape).background(Color.White))
                    }
                }

                Box(modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).clickable(enabled = !state.isRecording) { viewModel.toggleCamera() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

private fun formatSec(totalSeconds: Long): String = String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60)
