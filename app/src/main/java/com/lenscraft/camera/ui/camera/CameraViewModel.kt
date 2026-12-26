package com.lenscraft.camera.ui.camera

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lenscraft.camera.model.AspectRatioMode
import com.lenscraft.camera.model.BurstMode
import com.lenscraft.camera.model.CameraUiState
import com.lenscraft.camera.model.CaptureMode
import com.lenscraft.camera.model.ColorAdjustments
import com.lenscraft.camera.model.CreativeEffects
import com.lenscraft.camera.model.DrawerTab
import com.lenscraft.camera.model.ExportConfig
import com.lenscraft.camera.model.FilterPreset
import com.lenscraft.camera.model.FlashModeOption
import com.lenscraft.camera.model.FrameStyle
import com.lenscraft.camera.model.GridMode
import com.lenscraft.camera.model.LightLeakStyle
import com.lenscraft.camera.model.PhotographicStyle
import com.lenscraft.camera.model.PortraitConfig
import com.lenscraft.camera.model.ProSettings
import com.lenscraft.camera.model.ProWhiteBalance
import com.lenscraft.camera.model.SelfieConfig
import com.lenscraft.camera.model.TimerMode
import com.lenscraft.camera.model.VideoConfig
import com.lenscraft.camera.model.VideoFpsOption
import com.lenscraft.camera.model.WatermarkConfig
import com.lenscraft.camera.util.ImageProcessor
import com.lenscraft.camera.util.MediaRepository
import com.lenscraft.camera.util.PrefsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PrefsManager(application)
    private val _uiState = MutableStateFlow(prefs.loadInitialState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null
    private var statusJob: Job? = null

    init {
        refreshMedia()
    }

    private fun updateAndSave(transform: (CameraUiState) -> CameraUiState) {
        _uiState.update { current ->
            transform(current).also { prefs.save(it) }
        }
    }

    fun showStatus(message: String, durationMs: Long = 2200L) {
        statusJob?.cancel()
        _uiState.update { it.copy(statusMessage = message) }
        statusJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    fun setCaptureMode(mode: CaptureMode) {
        if (_uiState.value.isRecording) return
        _uiState.update { current ->
            val cappedZoom = if (mode == CaptureMode.PORTRAIT) current.zoomRatio.coerceAtMost(2f) else current.zoomRatio
            current.copy(
                captureMode = mode,
                zoomRatio = cappedZoom,
                useUltraWideLens = if (mode == CaptureMode.PORTRAIT) false else current.useUltraWideLens,
                flashMode = if (mode == CaptureMode.VIDEO &&
                    (current.flashMode == FlashModeOption.ON || current.flashMode == FlashModeOption.AUTO)
                ) FlashModeOption.OFF else current.flashMode
            )
        }
    }

    fun toggleCamera() {
        if (_uiState.value.isRecording) return
        _uiState.update {
            val nextFront = !it.useFrontCamera
            it.copy(
                useFrontCamera = nextFront,
                useUltraWideLens = false,
                zoomRatio = 1f,
                flashMode = FlashModeOption.OFF
            )
        }
        if (_uiState.value.useFrontCamera) {
            showStatus("Selfie Studio Ready ✨", 1400L)
        }
    }

    fun setMirrorFrontCamera(mirror: Boolean) {
        updateAndSave { it.copy(mirrorFrontCamera = mirror) }
    }

    fun setFlagshipEnhance(enabled: Boolean) {
        updateAndSave { it.copy(flagshipEnhance = enabled) }
        showStatus(if (enabled) "Photonic HDR+ ON" else "Natural raw output", 1400L)
    }

    fun setPhotographicStyle(style: PhotographicStyle) {
        updateAndSave { it.copy(photographicStyle = style) }
        showStatus("Style: ${style.label}", 1200L)
    }

    fun setUltraWideInfo(hasUltraWide: Boolean, cameraId: String?) {
        _uiState.update { it.copy(hasUltraWide = hasUltraWide, ultraWideCameraId = cameraId) }
    }

    fun selectUltraWideLens(useUltraWide: Boolean) {
        val current = _uiState.value
        if (current.useFrontCamera) return
        if (useUltraWide) {
            when {
                current.minZoomRatio <= 0.72f -> {
                    _uiState.update { it.copy(useUltraWideLens = false, zoomRatio = it.minZoomRatio) }
                    showStatus("0.5× Ultra-Wide", 1100L)
                }
                current.ultraWideCameraId != null -> {
                    _uiState.update { it.copy(useUltraWideLens = true, zoomRatio = 1f) }
                    showStatus("0.5× Ultra-Wide Lens", 1200L)
                }
                else -> showStatus("0.5× lens not exposed by this sensor", 1800L)
            }
        } else {
            _uiState.update { it.copy(useUltraWideLens = false) }
        }
    }

    fun setShowHorizonLevel(enabled: Boolean) {
        updateAndSave { it.copy(showHorizonLevel = enabled) }
    }

    fun setHorizonRoll(deg: Float) {
        _uiState.update { it.copy(horizonRollDeg = deg) }
    }

    fun setScreenFlashActive(active: Boolean) {
        _uiState.update { it.copy(isScreenFlashActive = active) }
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    fun setCreativeEffects(effects: CreativeEffects) {
        updateAndSave { it.copy(creative = effects) }
    }

    fun setSelfieConfig(config: SelfieConfig) {
        updateAndSave { it.copy(selfieConfig = config) }
    }

    fun randomizeLook() {
        val lutPool = FilterPreset.entries.filter { it != FilterPreset.NONE }
        val leakPool = LightLeakStyle.entries
        val framePool = listOf(FrameStyle.NONE, FrameStyle.THIN_WHITE, FrameStyle.POLAROID, FrameStyle.CINEMA_BARS, FrameStyle.DARK_MATTE, FrameStyle.NEON_ACCENT)
        val pickedLut = lutPool.random()
        val pickedLeak = if (Random.nextFloat() < 0.55f) leakPool.filter { it != LightLeakStyle.NONE }.random() else LightLeakStyle.NONE
        val pickedFrame = framePool.random()
        val pickedGrain = if (Random.nextFloat() < 0.5f) (0.15f + Random.nextFloat() * 0.35f) else 0f
        updateAndSave {
            it.copy(
                filterPreset = pickedLut,
                frameStyle = pickedFrame,
                creative = it.creative.copy(
                    filterIntensity = 0.72f + Random.nextFloat() * 0.28f,
                    lightLeak = pickedLeak,
                    filmGrain = pickedGrain
                )
            )
        }
        showStatus("✨ ${pickedLut.label} + ${pickedFrame.label}", 1800L)
    }

    fun setZoomBounds(minZoom: Float, maxZoom: Float) {
        _uiState.update {
            val effectiveMax = if (it.captureMode == CaptureMode.PORTRAIT) maxZoom.coerceAtMost(2f).coerceAtLeast(minZoom) else maxZoom.coerceAtLeast(minZoom)
            it.copy(minZoomRatio = minZoom, maxZoomRatio = maxZoom.coerceAtLeast(minZoom), zoomRatio = it.zoomRatio.coerceIn(minZoom, effectiveMax))
        }
    }

    fun setZoomRatio(ratio: Float) {
        _uiState.update {
            if (ratio < 0.75f && !it.useFrontCamera) {
                if (it.minZoomRatio <= 0.75f) {
                    return@update it.copy(useUltraWideLens = false, zoomRatio = ratio.coerceAtLeast(it.minZoomRatio))
                } else if (it.ultraWideCameraId != null) {
                    return@update it.copy(useUltraWideLens = true, zoomRatio = 1f)
                }
            }
            val cap = if (it.captureMode == CaptureMode.PORTRAIT) it.maxZoomRatio.coerceAtMost(2f) else it.maxZoomRatio
            it.copy(useUltraWideLens = false, zoomRatio = ratio.coerceIn(it.minZoomRatio, cap.coerceAtLeast(it.minZoomRatio)))
        }
    }

    fun setHasFlashUnit(hasFlash: Boolean) {
        _uiState.update { it.copy(hasFlashUnit = hasFlash, flashMode = if (!hasFlash) FlashModeOption.OFF else it.flashMode) }
    }

    fun cycleFlashMode() {
        val current = _uiState.value
        if (!current.hasFlashUnit) {
            showStatus("Use Selfie Ring Flash in Selfie tab")
            return
        }
        val next = if (current.captureMode == CaptureMode.VIDEO) {
            if (current.flashMode == FlashModeOption.TORCH) FlashModeOption.OFF else FlashModeOption.TORCH
        } else {
            when (current.flashMode) {
                FlashModeOption.OFF -> FlashModeOption.AUTO
                FlashModeOption.AUTO -> FlashModeOption.ON
                FlashModeOption.ON -> FlashModeOption.TORCH
                FlashModeOption.TORCH -> FlashModeOption.OFF
            }
        }
        _uiState.update { it.copy(flashMode = next) }
        showStatus("Flash: ${next.label}", 1200L)
    }

    fun setAspectRatio(mode: AspectRatioMode) = updateAndSave { it.copy(aspectRatio = mode) }
    fun setGridMode(mode: GridMode) = updateAndSave { it.copy(gridMode = mode) }
    fun setTimerMode(mode: TimerMode) = updateAndSave { it.copy(timerMode = mode) }
    fun setBurstMode(mode: BurstMode) = updateAndSave { it.copy(burstMode = mode) }

    fun cycleGridMode() {
        val all = GridMode.entries
        val next = all[(_uiState.value.gridMode.ordinal + 1) % all.size]
        setGridMode(next)
        showStatus("Grid: ${next.label}", 1100L)
    }

    fun cycleTimerMode() {
        val all = TimerMode.entries
        val next = all[(_uiState.value.timerMode.ordinal + 1) % all.size]
        setTimerMode(next)
        showStatus("Timer: ${next.label}", 1100L)
    }

    fun setFilterPreset(preset: FilterPreset) = updateAndSave { it.copy(filterPreset = preset) }
    fun setAdjustments(adjustments: ColorAdjustments) { _uiState.update { it.copy(adjustments = adjustments) } }
    fun resetAdjustments() { _uiState.update { it.copy(adjustments = ColorAdjustments()) }; showStatus("Adjustments reset", 1100L) }
    fun setPortraitConfig(config: PortraitConfig) = updateAndSave { it.copy(portraitConfig = config) }
    fun setPortraitFocus(normX: Float, normY: Float) {
        _uiState.update { it.copy(portraitConfig = it.portraitConfig.copy(focusX = normX.coerceIn(0.1f, 0.9f), focusY = normY.coerceIn(0.1f, 0.9f))) }
    }

    fun setProSettings(settings: ProSettings) = updateAndSave { it.copy(proSettings = settings) }
    fun setProCapabilities(minEv: Int, maxEv: Int, evStep: Float, manualSensor: Boolean, maxFocusDiopters: Float) {
        _uiState.update {
            it.copy(
                proSettings = it.proSettings.copy(
                    minExposureIndex = minEv,
                    maxExposureIndex = maxEv,
                    exposureStepEv = evStep,
                    exposureIndex = it.proSettings.exposureIndex.coerceIn(minEv, maxEv),
                    manualSensorSupported = manualSensor,
                    maxFocusDiopters = maxFocusDiopters.coerceAtLeast(1f)
                )
            )
        }
    }

    fun resetProSettings() {
        _uiState.update { current ->
            current.copy(
                proSettings = current.proSettings.copy(
                    exposureIndex = 0, manualExposure = false, iso = 200,
                    shutterDenominator = 125, whiteBalance = ProWhiteBalance.AUTO,
                    manualFocus = false, focusDistance = 0.5f
                )
            )
        }
        showStatus("Pro settings reset to Auto", 1400L)
    }

    fun updateHistogram(bins: FloatArray) { _uiState.update { it.copy(histogramBins = bins) } }
    fun setFrameStyle(style: FrameStyle) = updateAndSave { it.copy(frameStyle = style) }
    fun setWatermark(config: WatermarkConfig) = updateAndSave { it.copy(watermark = config) }
    fun setExportConfig(config: ExportConfig) = updateAndSave { it.copy(exportConfig = config) }

    fun setVideoConfig(config: VideoConfig) {
        if (_uiState.value.isRecording) { showStatus("Stop recording to change video settings"); return }
        updateAndSave { it.copy(videoConfig = config) }
    }

    fun setSupports60Fps(supported: Boolean) {
        _uiState.update {
            val nextFps = if (!supported && it.videoConfig.fps == VideoFpsOption.FPS_60) VideoFpsOption.FPS_30 else it.videoConfig.fps
            it.copy(videoConfig = it.videoConfig.copy(supports60Fps = supported, fps = nextFps))
        }
    }

    fun toggleDrawer(open: Boolean = !_uiState.value.isDrawerOpen) { _uiState.update { it.copy(isDrawerOpen = open) } }
    fun selectDrawerTab(tab: DrawerTab) { _uiState.update { it.copy(selectedDrawerTab = tab, isDrawerOpen = true) } }

    fun startCountdownOrTrigger(onTrigger: () -> Unit) {
        if (_uiState.value.countdownRemaining > 0) { cancelCountdown(); return }
        val seconds = _uiState.value.timerMode.seconds
        if (seconds <= 0) { onTrigger(); return }
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (s in seconds downTo 1) {
                _uiState.update { it.copy(countdownRemaining = s) }
                delay(1000L)
            }
            _uiState.update { it.copy(countdownRemaining = 0) }
            onTrigger()
        }
    }

    fun cancelCountdown() { countdownJob?.cancel(); countdownJob = null; _uiState.update { it.copy(countdownRemaining = 0) } }
    fun markShutterFlash() { _uiState.update { it.copy(shutterFlashTick = System.currentTimeMillis(), isCapturing = true) } }

    fun processCapturedPhoto(tempFile: File, isLastInBurst: Boolean = true) {
        val snapshot = _uiState.value
        val shouldMirror = snapshot.useFrontCamera && snapshot.mirrorFrontCamera
        viewModelScope.launch {
            val result = ImageProcessor.processAndSaveCapture(
                context = getApplication(),
                sourceFile = tempFile,
                mirrorHorizontally = shouldMirror,
                isFrontCamera = snapshot.useFrontCamera,
                captureMode = snapshot.captureMode,
                aspectRatio = snapshot.aspectRatio,
                flagshipEnhance = snapshot.flagshipEnhance,
                photographicStyle = snapshot.photographicStyle,
                portraitConfig = snapshot.portraitConfig,
                selfieConfig = snapshot.selfieConfig,
                preset = snapshot.filterPreset,
                adjustments = snapshot.adjustments,
                creative = snapshot.creative,
                frameStyle = snapshot.frameStyle,
                watermark = snapshot.watermark,
                exportConfig = snapshot.exportConfig
            )
            if (isLastInBurst) _uiState.update { it.copy(isCapturing = false) }
            result.onSuccess { uri ->
                _uiState.update { it.copy(latestMediaUri = uri) }
                if (isLastInBurst) {
                    val tag = if (snapshot.burstMode != BurstMode.OFF) "Burst ${snapshot.burstMode.label} saved!"
                    else "Saved ${snapshot.filterPreset.label} ${snapshot.exportConfig.format.label}"
                    showStatus(tag)
                    refreshMedia()
                }
            }.onFailure { err ->
                showStatus("Save failed: ${err.message ?: "error"}", 3000L)
            }
        }
    }

    fun onPhotoCaptureError(message: String) {
        _uiState.update { it.copy(isCapturing = false, isScreenFlashActive = false) }
        showStatus("Capture failed: $message", 3000L)
    }

    fun setRecordingState(recording: Boolean, durationSec: Long = 0L) {
        _uiState.update { it.copy(isRecording = recording, recordingDurationSec = durationSec) }
    }

    fun onVideoSaved(uri: Uri) {
        val fps = _uiState.value.videoConfig.fps.fps
        _uiState.update { it.copy(isRecording = false, recordingDurationSec = 0L, latestMediaUri = uri) }
        showStatus("Saved ${_uiState.value.videoConfig.quality.label} ${fps}fps video")
        refreshMedia()
    }

    fun openGallery() { _uiState.update { it.copy(showGallery = true, isDrawerOpen = false) }; refreshMedia() }
    fun closeGallery() { _uiState.update { it.copy(showGallery = false) } }

    fun refreshMedia() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMedia = true) }
            val items = MediaRepository.loadLensCraftMedia(getApplication())
            _uiState.update { it.copy(mediaList = items, isLoadingMedia = false, latestMediaUri = items.firstOrNull()?.uri ?: it.latestMediaUri) }
        }
    }

    fun deleteMediaItem(uri: Uri, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val ok = MediaRepository.deleteMedia(getApplication(), uri)
            if (ok) { refreshMedia(); showStatus("Deleted") } else showStatus("Could not delete item")
            onDone(ok)
        }
    }

    fun reExportMedia(sourceUri: Uri, exportConfig: ExportConfig, scalePercent: Int, onComplete: (Result<Pair<Uri, Long>>) -> Unit) {
        viewModelScope.launch {
            val result = ImageProcessor.reExportImage(getApplication(), sourceUri, exportConfig, scalePercent)
            result.onSuccess { (_, bytes) -> refreshMedia(); showStatus("Exported ${exportConfig.format.label} (${MediaRepository.formatBytes(bytes)})") }
                .onFailure { err -> showStatus("Export failed: ${err.message}", 3000L) }
            onComplete(result)
        }
    }
}
