package com.lenscraft.camera.util

import android.content.Context
import com.lenscraft.camera.model.AspectRatioMode
import com.lenscraft.camera.model.BurstMode
import com.lenscraft.camera.model.CameraUiState
import com.lenscraft.camera.model.CreativeEffects
import com.lenscraft.camera.model.ExportConfig
import com.lenscraft.camera.model.ExportFormat
import com.lenscraft.camera.model.FilterPreset
import com.lenscraft.camera.model.FrameStyle
import com.lenscraft.camera.model.GridMode
import com.lenscraft.camera.model.LightLeakStyle
import com.lenscraft.camera.model.OverlayPosition
import com.lenscraft.camera.model.PhotographicStyle
import com.lenscraft.camera.model.PortraitConfig
import com.lenscraft.camera.model.ProSettings
import com.lenscraft.camera.model.ScreenFlashTint
import com.lenscraft.camera.model.SelfieConfig
import com.lenscraft.camera.model.TimerMode
import com.lenscraft.camera.model.VideoBitrateProfile
import com.lenscraft.camera.model.VideoConfig
import com.lenscraft.camera.model.VideoFpsOption
import com.lenscraft.camera.model.VideoQualityOption
import com.lenscraft.camera.model.WatermarkConfig

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("lenscraft_prefs", Context.MODE_PRIVATE)

    fun loadInitialState(): CameraUiState {
        return CameraUiState(
            mirrorFrontCamera = prefs.getBoolean("mirror_front", true),
            flagshipEnhance = prefs.getBoolean("flagship_enhance", true),
            photographicStyle = enumOrDefault("photo_style", PhotographicStyle.STANDARD),
            showHorizonLevel = prefs.getBoolean("show_level", true),
            aspectRatio = enumOrDefault("aspect", AspectRatioMode.RATIO_4_3),
            gridMode = enumOrDefault("grid", GridMode.RULE_OF_THIRDS),
            timerMode = enumOrDefault("timer", TimerMode.OFF),
            burstMode = enumOrDefault("burst", BurstMode.OFF),
            filterPreset = enumOrDefault("filter", FilterPreset.NONE),
            frameStyle = enumOrDefault("frame", FrameStyle.NONE),
            creative = CreativeEffects(
                filterIntensity = prefs.getFloat("cr_intensity", 1f).coerceIn(0f, 1f),
                filmGrain = prefs.getFloat("cr_grain", 0f).coerceIn(0f, 1f),
                vignette = prefs.getFloat("cr_vig", 0f).coerceIn(0f, 1f),
                lightLeak = enumOrDefault("cr_leak", LightLeakStyle.NONE),
                retroDateStamp = prefs.getBoolean("cr_retro_date", false)
            ),
            selfieConfig = SelfieConfig(
                skinSmooth = prefs.getFloat("sf_smooth", 0.25f).coerceIn(0f, 1f),
                radiantGlow = prefs.getFloat("sf_glow", 0.15f).coerceIn(0f, 1f),
                rosyTone = prefs.getFloat("sf_rosy", 0.12f).coerceIn(0f, 1f),
                ringFlashTint = enumOrDefault("sf_flash", ScreenFlashTint.PEACH)
            ),
            portraitConfig = PortraitConfig(
                apertureFStop = prefs.getFloat("portrait_f", 2.0f).coerceIn(1.4f, 8.0f),
                skinSoftGlow = prefs.getBoolean("portrait_glow", true),
                subtleVignette = prefs.getBoolean("portrait_vig", true)
            ),
            proSettings = ProSettings(
                showHistogram = prefs.getBoolean("pro_hist", true),
                showCrosshair = prefs.getBoolean("pro_cross", true)
            ),
            watermark = WatermarkConfig(
                showTimestamp = prefs.getBoolean("wm_ts", false),
                timestampFormat = prefs.getString("wm_ts_fmt", "yyyy.MM.dd HH:mm") ?: "yyyy.MM.dd HH:mm",
                showWatermark = prefs.getBoolean("wm_show", false),
                watermarkText = prefs.getString("wm_text", "Shot on LensCraft") ?: "Shot on LensCraft",
                customText = prefs.getString("wm_custom", "") ?: "",
                position = enumOrDefault("wm_pos", OverlayPosition.BOTTOM_RIGHT),
                textColorArgb = prefs.getInt("wm_color", 0xFFFFFFFF.toInt()),
                textSizeSp = prefs.getFloat("wm_size", 14f),
                textOpacity = prefs.getFloat("wm_opacity", 0.9f)
            ),
            exportConfig = ExportConfig(
                format = enumOrDefault("exp_fmt", ExportFormat.JPEG),
                quality = prefs.getInt("exp_q", 96)
            ),
            videoConfig = VideoConfig(
                quality = enumOrDefault("vid_q", VideoQualityOption.UHD),
                fps = enumOrDefault("vid_fps", VideoFpsOption.FPS_60),
                bitrateProfile = enumOrDefault("vid_br", VideoBitrateProfile.STANDARD),
                recordAudio = prefs.getBoolean("vid_audio", true),
                stabilization = prefs.getBoolean("vid_stab", true)
            )
        )
    }

    fun save(state: CameraUiState) {
        prefs.edit()
            .putBoolean("mirror_front", state.mirrorFrontCamera)
            .putBoolean("flagship_enhance", state.flagshipEnhance)
            .putString("photo_style", state.photographicStyle.name)
            .putBoolean("show_level", state.showHorizonLevel)
            .putString("aspect", state.aspectRatio.name)
            .putString("grid", state.gridMode.name)
            .putString("timer", state.timerMode.name)
            .putString("burst", state.burstMode.name)
            .putString("filter", state.filterPreset.name)
            .putString("frame", state.frameStyle.name)
            .putFloat("cr_intensity", state.creative.filterIntensity)
            .putFloat("cr_grain", state.creative.filmGrain)
            .putFloat("cr_vig", state.creative.vignette)
            .putString("cr_leak", state.creative.lightLeak.name)
            .putBoolean("cr_retro_date", state.creative.retroDateStamp)
            .putFloat("sf_smooth", state.selfieConfig.skinSmooth)
            .putFloat("sf_glow", state.selfieConfig.radiantGlow)
            .putFloat("sf_rosy", state.selfieConfig.rosyTone)
            .putString("sf_flash", state.selfieConfig.ringFlashTint.name)
            .putFloat("portrait_f", state.portraitConfig.apertureFStop)
            .putBoolean("portrait_glow", state.portraitConfig.skinSoftGlow)
            .putBoolean("portrait_vig", state.portraitConfig.subtleVignette)
            .putBoolean("pro_hist", state.proSettings.showHistogram)
            .putBoolean("pro_cross", state.proSettings.showCrosshair)
            .putBoolean("wm_ts", state.watermark.showTimestamp)
            .putString("wm_ts_fmt", state.watermark.timestampFormat)
            .putBoolean("wm_show", state.watermark.showWatermark)
            .putString("wm_text", state.watermark.watermarkText)
            .putString("wm_custom", state.watermark.customText)
            .putString("wm_pos", state.watermark.position.name)
            .putInt("wm_color", state.watermark.textColorArgb)
            .putFloat("wm_size", state.watermark.textSizeSp)
            .putFloat("wm_opacity", state.watermark.textOpacity)
            .putString("exp_fmt", state.exportConfig.format.name)
            .putInt("exp_q", state.exportConfig.quality)
            .putString("vid_q", state.videoConfig.quality.name)
            .putString("vid_fps", state.videoConfig.fps.name)
            .putString("vid_br", state.videoConfig.bitrateProfile.name)
            .putBoolean("vid_audio", state.videoConfig.recordAudio)
            .putBoolean("vid_stab", state.videoConfig.stabilization)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(key: String, default: T): T {
        val raw = prefs.getString(key, null) ?: return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
