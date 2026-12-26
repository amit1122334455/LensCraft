package com.lenscraft.camera.model

import android.net.Uri
import androidx.camera.video.Quality

enum class CaptureMode(val label: String) {
    PORTRAIT("Portrait"),
    PHOTO("Photo"),
    VIDEO("Video"),
    PRO("Pro")
}

enum class AspectRatioMode(val label: String, val ratio: Float?) {
    FULL("Full", null),
    RATIO_4_3("4:3", 3f / 4f),
    RATIO_16_9("16:9", 9f / 16f),
    RATIO_1_1("1:1", 1f)
}

enum class GridMode(val label: String) {
    NONE("Off"),
    RULE_OF_THIRDS("3×3"),
    GOLDEN_RATIO("Golden"),
    SQUARE("Square"),
    CROSSHAIR("Center")
}

enum class TimerMode(val label: String, val seconds: Int) {
    OFF("Off", 0),
    S3("3s", 3),
    S5("5s", 5),
    S10("10s", 10)
}

enum class BurstMode(val label: String, val count: Int) {
    OFF("Off", 1),
    X3("3×", 3),
    X5("5×", 5)
}

enum class FlashModeOption(val label: String) {
    OFF("Off"),
    ON("On"),
    AUTO("Auto"),
    TORCH("Torch")
}

enum class FilterPreset(val label: String, val category: String) {
    NONE("Original", "Classic"),
    VIVID("Vivid", "Classic"),
    WARM("Warm", "Classic"),
    COOL("Cool", "Classic"),
    BW("B&W", "Classic"),
    NOIR("Noir", "Classic"),
    FADE("Fade", "Film"),
    VINTAGE("Vintage", "Film"),
    CINEMA("Cinema", "LUT"),
    PASTEL("Pastel", "Soft"),
    TEAL_ORANGE("Teal&Org", "LUT"),
    CYBERPUNK("Cyber", "LUT"),
    GOLDEN_HOUR("Golden", "LUT"),
    MOODY_GREEN("Moody", "LUT"),
    KODAK_400("Kodak", "Film"),
    FUJI_VELVET("Fuji", "Film"),
    TOKYO_NIGHT("Tokyo", "LUT"),
    PEACH_GLOW("Peach", "Soft"),
    AMBER_FILM("Amber", "Film"),
    EMERALD("Emerald", "LUT")
}

enum class LightLeakStyle(val label: String) {
    NONE("Off"),
    WARM_SUN("Sun"),
    SUNSET("Sunset"),
    NEON_PRISM("Neon"),
    RETRO_BURN("Burn")
}

enum class ScreenFlashTint(val label: String, val colorArgb: Int) {
    OFF("Off", 0x00000000),
    WHITE("White", 0xFFFFFFFF.toInt()),
    PEACH("Peach", 0xFFFFE5D4.toInt()),
    GOLD("Gold", 0xFFFFF0C2.toInt()),
    STUDIO("Cool", 0xFFE6F4FF.toInt())
}

data class ColorAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f
) {
    val isDefault: Boolean
        get() = brightness == 0f && contrast == 0f && saturation == 0f && warmth == 0f
}

data class CreativeEffects(
    val filterIntensity: Float = 1.0f,   // 0f .. 1f
    val filmGrain: Float = 0f,           // 0f .. 1f
    val vignette: Float = 0f,            // 0f .. 1f
    val lightLeak: LightLeakStyle = LightLeakStyle.NONE,
    val retroDateStamp: Boolean = false
)

data class SelfieConfig(
    val skinSmooth: Float = 0.25f,       // 0f .. 1f
    val radiantGlow: Float = 0.15f,      // 0f .. 1f
    val rosyTone: Float = 0.12f,         // 0f .. 1f
    val ringFlashTint: ScreenFlashTint = ScreenFlashTint.PEACH
)

data class PortraitConfig(
    val apertureFStop: Float = 2.0f,
    val focusX: Float = 0.5f,
    val focusY: Float = 0.44f,
    val skinSoftGlow: Boolean = true,
    val subtleVignette: Boolean = true
)

enum class ProWhiteBalance(val label: String, val kelvin: Int) {
    AUTO("AWB", 0),
    DAYLIGHT("Day", 5500),
    CLOUDY("Cloud", 6800),
    TUNGSTEN("Bulb", 3200),
    FLUORESCENT("Fluor", 4200)
}

enum class ProDial(val label: String) {
    EV("EV"),
    ISO("ISO"),
    SHUTTER("S"),
    WB("WB"),
    FOCUS("MF")
}

data class ProSettings(
    val activeDial: ProDial = ProDial.EV,
    val exposureIndex: Int = 0,
    val minExposureIndex: Int = -6,
    val maxExposureIndex: Int = 6,
    val exposureStepEv: Float = 0.33f,
    val manualExposure: Boolean = false,
    val iso: Int = 200,
    val shutterDenominator: Int = 125,
    val whiteBalance: ProWhiteBalance = ProWhiteBalance.AUTO,
    val manualFocus: Boolean = false,
    val focusDistance: Float = 0.5f,
    val maxFocusDiopters: Float = 8f,
    val showHistogram: Boolean = true,
    val showCrosshair: Boolean = true,
    val manualSensorSupported: Boolean = false
)

enum class FrameStyle(val label: String) {
    NONE("None"),
    THIN_WHITE("Clean"),
    POLAROID("Polaroid"),
    CINEMA_BARS("Cinema"),
    DARK_MATTE("Matte"),
    NEON_ACCENT("Mint")
}

enum class OverlayPosition(val label: String) {
    BOTTOM_LEFT("Bottom L"),
    BOTTOM_RIGHT("Bottom R"),
    TOP_LEFT("Top L"),
    TOP_RIGHT("Top R"),
    CENTER("Center")
}

data class WatermarkConfig(
    val showTimestamp: Boolean = false,
    val timestampFormat: String = "yyyy.MM.dd HH:mm",
    val showWatermark: Boolean = false,
    val watermarkText: String = "Shot on LensCraft",
    val customText: String = "",
    val position: OverlayPosition = OverlayPosition.BOTTOM_RIGHT,
    val textColorArgb: Int = 0xFFFFFFFF.toInt(),
    val textSizeSp: Float = 14f,
    val textOpacity: Float = 0.9f
)

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WebP", "webp", "image/webp")
}

data class ExportConfig(
    val format: ExportFormat = ExportFormat.JPEG,
    val quality: Int = 96
)

enum class VideoQualityOption(val label: String, val quality: Quality) {
    SD("480p", Quality.SD),
    HD("720p", Quality.HD),
    FHD("1080p", Quality.FHD),
    UHD("4K", Quality.UHD)
}

enum class VideoFpsOption(val label: String, val fps: Int) {
    FPS_30("30 fps", 30),
    FPS_60("60 fps", 60)
}

enum class VideoBitrateProfile(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.65f),
    STANDARD("Standard", 1.0f),
    HIGH("High", 1.5f)
}

enum class PhotographicStyle(val label: String) {
    STANDARD("Standard"),
    RICH_CONTRAST("Rich"),
    VIBRANT("Vibrant"),
    WARM("Warm"),
    COOL("Cool")
}

data class VideoConfig(
    val quality: VideoQualityOption = VideoQualityOption.UHD,
    val fps: VideoFpsOption = VideoFpsOption.FPS_60,
    val bitrateProfile: VideoBitrateProfile = VideoBitrateProfile.STANDARD,
    val recordAudio: Boolean = true,
    val stabilization: Boolean = true,
    val supports60Fps: Boolean = true
)

enum class DrawerTab(val label: String) {
    FILTERS("LUTs"),
    ADJUST("Adjust"),
    SELFIE("Selfie"),
    FRAME("Frame"),
    CAMERA("Camera"),
    EXPORT("Output")
}

data class CapturedMedia(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0
)

data class CameraUiState(
    val captureMode: CaptureMode = CaptureMode.PHOTO,
    val useFrontCamera: Boolean = false,
    val mirrorFrontCamera: Boolean = true,
    val zoomRatio: Float = 1f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 8f,
    val aspectRatio: AspectRatioMode = AspectRatioMode.RATIO_4_3,
    val gridMode: GridMode = GridMode.RULE_OF_THIRDS,
    val timerMode: TimerMode = TimerMode.OFF,
    val burstMode: BurstMode = BurstMode.OFF,
    val flashMode: FlashModeOption = FlashModeOption.OFF,
    val hasFlashUnit: Boolean = true,
    val hasUltraWide: Boolean = false,
    val ultraWideCameraId: String? = null,
    val useUltraWideLens: Boolean = false,
    val flagshipEnhance: Boolean = true,
    val photographicStyle: PhotographicStyle = PhotographicStyle.STANDARD,
    val showHorizonLevel: Boolean = true,
    val horizonRollDeg: Float = 0f,
    val isScreenFlashActive: Boolean = false,
    val isComparingOriginal: Boolean = false,
    val filterPreset: FilterPreset = FilterPreset.NONE,
    val adjustments: ColorAdjustments = ColorAdjustments(),
    val creative: CreativeEffects = CreativeEffects(),
    val selfieConfig: SelfieConfig = SelfieConfig(),
    val portraitConfig: PortraitConfig = PortraitConfig(),
    val proSettings: ProSettings = ProSettings(),
    val histogramBins: FloatArray = FloatArray(24),
    val frameStyle: FrameStyle = FrameStyle.NONE,
    val watermark: WatermarkConfig = WatermarkConfig(),
    val exportConfig: ExportConfig = ExportConfig(),
    val videoConfig: VideoConfig = VideoConfig(),
    val isDrawerOpen: Boolean = false,
    val selectedDrawerTab: DrawerTab = DrawerTab.FILTERS,
    val countdownRemaining: Int = 0,
    val isCapturing: Boolean = false,
    val isRecording: Boolean = false,
    val recordingDurationSec: Long = 0L,
    val shutterFlashTick: Long = 0L,
    val latestMediaUri: Uri? = null,
    val statusMessage: String? = null,
    val showGallery: Boolean = false,
    val mediaList: List<CapturedMedia> = emptyList(),
    val isLoadingMedia: Boolean = false
)
