package com.lenscraft.camera.ui.camera

import android.annotation.SuppressLint
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.util.Range
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lenscraft.camera.model.CaptureMode
import com.lenscraft.camera.model.ColorAdjustments
import com.lenscraft.camera.model.FilterPreset
import com.lenscraft.camera.model.FlashModeOption
import com.lenscraft.camera.model.ProSettings
import com.lenscraft.camera.model.ProWhiteBalance
import com.lenscraft.camera.model.SelfieConfig
import com.lenscraft.camera.model.VideoConfig
import com.lenscraft.camera.model.VideoFpsOption
import com.lenscraft.camera.model.VideoQualityOption
import com.lenscraft.camera.ui.theme.LensAccent
import com.lenscraft.camera.util.FilterMatrix
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class CameraControllerHandle(
    val camera: Camera?,
    val imageCapture: ImageCapture?,
    val videoCapture: VideoCapture<Recorder>?
)

@OptIn(ExperimentalCamera2Interop::class)
@SuppressLint("ClickableViewAccessibility")
@Composable
fun CameraPreview(
    captureMode: CaptureMode,
    useFrontCamera: Boolean,
    useUltraWideLens: Boolean,
    ultraWideCameraId: String?,
    flashMode: FlashModeOption,
    zoomRatio: Float,
    filterPreset: FilterPreset,
    filterIntensity: Float,
    adjustments: ColorAdjustments,
    selfieConfig: SelfieConfig,
    isComparingOriginal: Boolean,
    videoConfig: VideoConfig,
    proSettings: ProSettings,
    onControllerReady: (CameraControllerHandle) -> Unit,
    onZoomBoundsChanged: (Float, Float) -> Unit,
    onZoomChanged: (Float) -> Unit,
    onFlashAvailabilityChanged: (Boolean) -> Unit,
    onPortraitFocusTapped: (Float, Float) -> Unit,
    onProCapabilitiesChanged: (Int, Int, Float, Boolean, Float) -> Unit,
    onSupports60FpsChanged: (Boolean) -> Unit,
    onUltraWideInfoChanged: (Boolean, String?) -> Unit,
    onHistogramUpdated: (FloatArray) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var boundImageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var focusVisible by remember { mutableStateOf(false) }
    val currentMode by rememberUpdatedState(captureMode)
    val currentOnZoomChanged by rememberUpdatedState(onZoomChanged)
    val currentOnPortraitFocus by rememberUpdatedState(onPortraitFocusTapped)

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Apply live ColorMatrix filter, LUT intensity, selfie tone & color sliders directly on PreviewView
    LaunchedEffect(
        filterPreset,
        filterIntensity,
        adjustments,
        useFrontCamera,
        selfieConfig,
        isComparingOriginal,
        previewView
    ) {
        val isIdentity = isComparingOriginal || FilterMatrix.isIdentity(
            preset = filterPreset,
            adjustments = adjustments,
            filterIntensity = filterIntensity,
            applySelfieTone = useFrontCamera,
            selfieConfig = selfieConfig
        )
        if (isIdentity) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                previewView.setRenderEffect(null)
            }
            previewView.setLayerType(View.LAYER_TYPE_NONE, null)
        } else {
            val colorFilter = ColorMatrixColorFilter(
                FilterMatrix.buildColorMatrix(
                    preset = filterPreset,
                    adjustments = adjustments,
                    filterIntensity = filterIntensity,
                    applySelfieTone = useFrontCamera,
                    selfieConfig = selfieConfig
                )
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                previewView.setRenderEffect(RenderEffect.createColorFilterEffect(colorFilter))
                previewView.setLayerType(View.LAYER_TYPE_NONE, null)
            } else {
                val paint = Paint().apply { this.colorFilter = colorFilter }
                previewView.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
            }
        }
    }

    // Bind CameraX UseCases when mode, lens, or video quality/fps/bitrate/stabilization changes
    LaunchedEffect(
        captureMode,
        useFrontCamera,
        useUltraWideLens,
        ultraWideCameraId,
        videoConfig.quality,
        videoConfig.fps,
        videoConfig.bitrateProfile,
        videoConfig.stabilization
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull()
                ?: return@addListener

            // Discover any separate physical ultra-wide back camera ID for 0.5x support
            val detectedUltraWideId = runCatching {
                val backInfos = cameraProvider.availableCameraInfos.filter {
                    it.lensFacing == CameraSelector.LENS_FACING_BACK
                }
                val focalPairs = backInfos.mapNotNull { info ->
                    val c2 = Camera2CameraInfo.from(info)
                    val focals = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    val minFocal = focals?.minOrNull() ?: return@mapNotNull null
                    c2.cameraId to minFocal
                }
                if (focalPairs.size >= 2) {
                    val widest = focalPairs.minByOrNull { it.second }
                    val main = focalPairs.maxByOrNull { it.second }
                    if (widest != null && main != null && widest.second < main.second * 0.78f) widest.first else null
                } else null
            }.getOrNull()

            val selector = when {
                useFrontCamera -> CameraSelector.DEFAULT_FRONT_CAMERA
                useUltraWideLens && !ultraWideCameraId.isNullOrEmpty() -> CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                    .addCameraFilter { infos ->
                        infos.filter { Camera2CameraInfo.from(it).cameraId == ultraWideCameraId }
                    }
                    .build()
                else -> CameraSelector.DEFAULT_BACK_CAMERA
            }

            val previewBuilder = Preview.Builder()
            if (captureMode == CaptureMode.VIDEO && videoConfig.stabilization) {
                runCatching { previewBuilder.setPreviewStabilizationEnabled(true) }
            }
            if (captureMode == CaptureMode.VIDEO && videoConfig.fps == VideoFpsOption.FPS_60) {
                Camera2Interop.Extender(previewBuilder).setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                    Range(60, 60)
                )
            }
            val preview = previewBuilder.build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            runCatching {
                cameraProvider.unbindAll()

                if (captureMode == CaptureMode.VIDEO) {
                    val chosen = videoConfig.quality.quality
                    val qualitySelector = QualitySelector.fromOrderedList(
                        listOf(chosen, Quality.UHD, Quality.FHD, Quality.HD, Quality.SD),
                        FallbackStrategy.higherQualityOrLowerThan(chosen)
                    )
                    val baseBitrate = when (videoConfig.quality) {
                        VideoQualityOption.SD -> 6_000_000
                        VideoQualityOption.HD -> 14_000_000
                        VideoQualityOption.FHD -> if (videoConfig.fps == VideoFpsOption.FPS_60) 32_000_000 else 22_000_000
                        VideoQualityOption.UHD -> if (videoConfig.fps == VideoFpsOption.FPS_60) 68_000_000 else 46_000_000
                    }
                    val targetBitrate = (baseBitrate * videoConfig.bitrateProfile.multiplier).roundToInt()
                    val recorder = Recorder.Builder()
                        .setQualitySelector(qualitySelector)
                        .setTargetVideoEncodingBitRate(targetBitrate)
                        .build()

                    val vidCapture = VideoCapture.Builder(recorder).apply {
                        if (videoConfig.stabilization) {
                            runCatching { setVideoStabilizationEnabled(true) }
                        }
                    }.build()
                    // Try requested config (incl. 60fps/4K/stabilization); fall back safely if sensor rejects it
                    var activeVidCapture = vidCapture
                    val camera = runCatching {
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, vidCapture)
                    }.getOrElse {
                        val fallbackPreview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val fallbackRecorder = Recorder.Builder()
                            .setQualitySelector(
                                QualitySelector.fromOrderedList(
                                    listOf(Quality.FHD, Quality.HD, Quality.SD),
                                    FallbackStrategy.lowerQualityOrHigherThan(Quality.FHD)
                                )
                            )
                            .build()
                        activeVidCapture = VideoCapture.withOutput(fallbackRecorder)
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            fallbackPreview,
                            activeVidCapture
                        )
                    }

                    val minZ = camera.cameraInfo.zoomState.value?.minZoomRatio ?: 1f
                    onUltraWideInfoChanged(minZ <= 0.72f || detectedUltraWideId != null, detectedUltraWideId)

                    // Inspect device 60fps capability safely
                    val c2Info = Camera2CameraInfo.from(camera.cameraInfo)
                    val fpsRanges = c2Info.getCameraCharacteristic(
                        CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES
                    ) ?: emptyArray()
                    val can60 = fpsRanges.any { it.upper >= 60 }
                    onSupports60FpsChanged(can60)

                    // If 60fps requested and supported, apply via Camera2CameraControl
                    if (videoConfig.fps == VideoFpsOption.FPS_60 && can60) {
                        val range60 = fpsRanges.firstOrNull { it.lower == 60 && it.upper == 60 }
                            ?: fpsRanges.firstOrNull { it.upper >= 60 }
                        range60?.let { r ->
                            Camera2CameraControl.from(camera.cameraControl).setCaptureRequestOptions(
                                CaptureRequestOptions.Builder()
                                    .setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, r)
                                    .build()
                            )
                        }
                    }

                    boundCamera = camera
                    boundImageCapture = null
                    reportCameraCapabilities(
                        camera = camera,
                        onZoomBoundsChanged = onZoomBoundsChanged,
                        onFlashAvailabilityChanged = onFlashAvailabilityChanged,
                        onProCapabilitiesChanged = onProCapabilitiesChanged,
                        onSupports60FpsChanged = onSupports60FpsChanged
                    )
                    onControllerReady(CameraControllerHandle(camera, null, activeVidCapture))
                } else {
                    val imgCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setFlashMode(mapImageFlashMode(flashMode))
                        .build()

                    val camera = if (captureMode == CaptureMode.PRO) {
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        var lastEmit = 0L
                        analysis.setAnalyzer(analysisExecutor) { image ->
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 160L) {
                                lastEmit = now
                                val yPlane = image.planes[0].buffer
                                val bins = FloatArray(24)
                                val step = (yPlane.remaining() / 1600).coerceAtLeast(1)
                                var idx = yPlane.position()
                                val limit = yPlane.limit()
                                while (idx < limit) {
                                    val luma = yPlane.get(idx).toInt() and 0xFF
                                    val bin = ((luma * 23) / 255).coerceIn(0, 23)
                                    bins[bin] += 1f
                                    idx += step
                                }
                                onHistogramUpdated(bins)
                            }
                            image.close()
                        }

                        runCatching {
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                imgCapture,
                                analysis
                            )
                        }.getOrElse {
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                imgCapture
                            )
                        }
                    } else {
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            imgCapture
                        )
                    }

                    boundCamera = camera
                    boundImageCapture = imgCapture
                    val minZ = camera.cameraInfo.zoomState.value?.minZoomRatio ?: 1f
                    onUltraWideInfoChanged(minZ <= 0.72f || detectedUltraWideId != null, detectedUltraWideId)
                    reportCameraCapabilities(
                        camera = camera,
                        onZoomBoundsChanged = onZoomBoundsChanged,
                        onFlashAvailabilityChanged = onFlashAvailabilityChanged,
                        onProCapabilitiesChanged = onProCapabilitiesChanged,
                        onSupports60FpsChanged = onSupports60FpsChanged
                    )
                    onControllerReady(CameraControllerHandle(camera, imgCapture, null))
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Apply Pro Mode manual controls (EV, ISO, Shutter, White Balance, Manual Focus)
    LaunchedEffect(
        captureMode,
        proSettings.exposureIndex,
        proSettings.manualExposure,
        proSettings.iso,
        proSettings.shutterDenominator,
        proSettings.whiteBalance,
        proSettings.manualFocus,
        proSettings.focusDistance,
        boundCamera
    ) {
        val cam = boundCamera ?: return@LaunchedEffect
        val c2Control = Camera2CameraControl.from(cam.cameraControl)

        if (captureMode != CaptureMode.PRO) {
            cam.cameraControl.setExposureCompensationIndex(0)
            if (captureMode != CaptureMode.VIDEO) {
                runCatching { c2Control.clearCaptureRequestOptions() }
            }
            return@LaunchedEffect
        }

        // Standard CameraX EV works reliably on virtually all devices
        cam.cameraControl.setExposureCompensationIndex(proSettings.exposureIndex)

        val builder = CaptureRequestOptions.Builder()

        // White Balance preset
        val awbMode = when (proSettings.whiteBalance) {
            ProWhiteBalance.AUTO -> CaptureRequest.CONTROL_AWB_MODE_AUTO
            ProWhiteBalance.DAYLIGHT -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
            ProWhiteBalance.CLOUDY -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
            ProWhiteBalance.TUNGSTEN -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
            ProWhiteBalance.FLUORESCENT -> CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
        }
        builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, awbMode)

        // Manual ISO + Shutter Speed when sensor supports MANUAL_SENSOR
        if (proSettings.manualExposure && proSettings.manualSensorSupported) {
            val exposureNs = 1_000_000_000L / proSettings.shutterDenominator.coerceIn(15, 2000)
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, proSettings.iso)
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, exposureNs)
        } else {
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
        }

        // Manual Focus Distance
        if (proSettings.manualFocus) {
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
            builder.setCaptureRequestOption(
                CaptureRequest.LENS_FOCUS_DISTANCE,
                proSettings.focusDistance.coerceIn(0f, proSettings.maxFocusDiopters)
            )
        } else {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
            )
        }

        runCatching { c2Control.setCaptureRequestOptions(builder.build()) }
    }

    // Update flash / torch mode dynamically
    LaunchedEffect(flashMode, boundCamera, boundImageCapture) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(flashMode == FlashModeOption.TORCH)
        }
        boundImageCapture?.flashMode = mapImageFlashMode(flashMode)
    }

    // Update zoom ratio dynamically
    LaunchedEffect(zoomRatio, boundCamera) {
        boundCamera?.cameraControl?.setZoomRatio(zoomRatio)
    }

    // Auto-hide focus ring
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            focusVisible = true
            delay(1100L)
            focusVisible = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            boundCamera?.cameraControl?.enableTorch(false)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                var scaledDuringGesture = false
                val scaleDetector = ScaleGestureDetector(
                    ctx,
                    object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        override fun onScale(detector: ScaleGestureDetector): Boolean {
                            scaledDuringGesture = true
                            val cam = boundCamera ?: return false
                            val state = cam.cameraInfo.zoomState.value ?: return false
                            val cap = if (currentMode == CaptureMode.PORTRAIT) {
                                state.maxZoomRatio.coerceAtMost(2f)
                            } else {
                                state.maxZoomRatio
                            }
                            val next = (state.zoomRatio * detector.scaleFactor)
                                .coerceIn(state.minZoomRatio, cap.coerceAtLeast(state.minZoomRatio))
                            cam.cameraControl.setZoomRatio(next)
                            currentOnZoomChanged(next)
                            return true
                        }
                    }
                )

                previewView.setOnTouchListener { view, event ->
                    if (event.action == MotionEvent.ACTION_DOWN) scaledDuringGesture = false
                    scaleDetector.onTouchEvent(event)
                    if (!scaledDuringGesture && event.action == MotionEvent.ACTION_UP) {
                        val cam = boundCamera
                        if (cam != null) {
                            val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                            val action = FocusMeteringAction.Builder(
                                point,
                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                            )
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            cam.cameraControl.startFocusAndMetering(action)
                            focusPoint = Offset(event.x, event.y)
                            if (view.width > 0 && view.height > 0) {
                                currentOnPortraitFocus(event.x / view.width, event.y / view.height)
                            }
                        }
                    }
                    true
                }
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        val ringSizePx = with(density) { 64.dp.toPx() }
        val ringScale by animateFloatAsState(
            targetValue = if (focusVisible) 1f else 1.25f,
            label = "focusScale"
        )
        AnimatedVisibility(
            visible = focusVisible && focusPoint != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            focusPoint?.let { pt ->
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (pt.x - ringSizePx / 2f).roundToInt(),
                                (pt.y - ringSizePx / 2f).roundToInt()
                            )
                        }
                        .size(64.dp)
                        .scale(ringScale)
                        .border(1.5.dp, LensAccent, CircleShape)
                )
            }
        }
    }
}

@OptIn(ExperimentalCamera2Interop::class)
private fun reportCameraCapabilities(
    camera: Camera,
    onZoomBoundsChanged: (Float, Float) -> Unit,
    onFlashAvailabilityChanged: (Boolean) -> Unit,
    onProCapabilitiesChanged: (Int, Int, Float, Boolean, Float) -> Unit,
    onSupports60FpsChanged: (Boolean) -> Unit
) {
    onFlashAvailabilityChanged(camera.cameraInfo.hasFlashUnit())
    camera.cameraInfo.zoomState.value?.let {
        onZoomBoundsChanged(it.minZoomRatio, it.maxZoomRatio)
    }

    val expState = camera.cameraInfo.exposureState
    val minEv = expState.exposureCompensationRange.lower
    val maxEv = expState.exposureCompensationRange.upper
    val evStep = expState.exposureCompensationStep.toFloat().let { if (it <= 0f) 0.33f else it }

    val c2Info = Camera2CameraInfo.from(camera.cameraInfo)
    val caps = c2Info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        ?: intArrayOf()
    val hasManualSensor = caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)
    val minFocusDist = c2Info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
        ?: 8f

    val fpsRanges = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
        ?: emptyArray()
    onSupports60FpsChanged(fpsRanges.any { it.upper >= 60 })

    onProCapabilitiesChanged(minEv, maxEv, evStep, hasManualSensor, minFocusDist)
}

private fun mapImageFlashMode(option: FlashModeOption): Int {
    return when (option) {
        FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
        FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
        FlashModeOption.OFF, FlashModeOption.TORCH -> ImageCapture.FLASH_MODE_OFF
    }
}
