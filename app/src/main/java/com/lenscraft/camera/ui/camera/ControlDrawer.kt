package com.lenscraft.camera.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenscraft.camera.model.AspectRatioMode
import com.lenscraft.camera.model.BurstMode
import com.lenscraft.camera.model.CameraUiState
import com.lenscraft.camera.model.ColorAdjustments
import com.lenscraft.camera.model.CreativeEffects
import com.lenscraft.camera.model.DrawerTab
import com.lenscraft.camera.model.ExportConfig
import com.lenscraft.camera.model.ExportFormat
import com.lenscraft.camera.model.FilterPreset
import com.lenscraft.camera.model.FrameStyle
import com.lenscraft.camera.model.GridMode
import com.lenscraft.camera.model.LightLeakStyle
import com.lenscraft.camera.model.OverlayPosition
import com.lenscraft.camera.model.PhotographicStyle
import com.lenscraft.camera.model.PortraitConfig
import com.lenscraft.camera.model.ProDial
import com.lenscraft.camera.model.ProSettings
import com.lenscraft.camera.model.ProWhiteBalance
import com.lenscraft.camera.model.ScreenFlashTint
import com.lenscraft.camera.model.SelfieConfig
import com.lenscraft.camera.model.TimerMode
import com.lenscraft.camera.model.VideoBitrateProfile
import com.lenscraft.camera.model.VideoConfig
import com.lenscraft.camera.model.VideoFpsOption
import com.lenscraft.camera.model.VideoQualityOption
import com.lenscraft.camera.model.WatermarkConfig
import com.lenscraft.camera.ui.theme.LensAccent
import com.lenscraft.camera.ui.theme.LensDivider
import com.lenscraft.camera.ui.theme.LensSurface
import com.lenscraft.camera.ui.theme.LensSurfaceVariant
import com.lenscraft.camera.ui.theme.LensTextPrimary
import com.lenscraft.camera.ui.theme.LensTextSecondary
import kotlin.math.roundToInt

@Composable
fun ControlDrawer(
    state: CameraUiState,
    onSelectTab: (DrawerTab) -> Unit,
    onClose: () -> Unit,
    onSelectFilter: (FilterPreset) -> Unit,
    onRandomizeLook: () -> Unit,
    onCreativeChange: (CreativeEffects) -> Unit,
    onAdjustmentsChange: (ColorAdjustments) -> Unit,
    onResetAdjustments: () -> Unit,
    onSelfieChange: (SelfieConfig) -> Unit,
    onSelectFrame: (FrameStyle) -> Unit,
    onWatermarkChange: (WatermarkConfig) -> Unit,
    onSelectAspect: (AspectRatioMode) -> Unit,
    onSelectGrid: (GridMode) -> Unit,
    onSelectTimer: (TimerMode) -> Unit,
    onSelectBurst: (BurstMode) -> Unit,
    onHorizonLevelChange: (Boolean) -> Unit,
    onMirrorFrontChange: (Boolean) -> Unit,
    onFlagshipEnhanceChange: (Boolean) -> Unit,
    onPhotographicStyleChange: (PhotographicStyle) -> Unit,
    onPortraitConfigChange: (PortraitConfig) -> Unit,
    onExportConfigChange: (ExportConfig) -> Unit,
    onVideoConfigChange: (VideoConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(LensSurface.copy(alpha = 0.96f))
            .border(1.dp, LensDivider.copy(alpha = 0.7f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .padding(top = 8.dp, bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(LensTextSecondary.copy(alpha = 0.45f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DrawerTab.entries.forEach { tab ->
                    val selected = tab == state.selectedDrawerTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) LensAccent.copy(alpha = 0.18f) else Color.Transparent)
                            .border(1.dp, if (selected) LensAccent else Color.Transparent, RoundedCornerShape(16.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) LensAccent else LensTextSecondary
                        )
                    }
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close controls", tint = LensTextSecondary)
            }
        }

        HorizontalDivider(color = LensDivider.copy(alpha = 0.5f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 128.dp, max = 300.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            when (state.selectedDrawerTab) {
                DrawerTab.FILTERS -> FiltersSection(
                    selected = state.filterPreset,
                    creative = state.creative,
                    onSelect = onSelectFilter,
                    onRandomize = onRandomizeLook,
                    onCreativeChange = onCreativeChange
                )
                DrawerTab.ADJUST -> AdjustmentsSection(
                    adjustments = state.adjustments,
                    creative = state.creative,
                    onChange = onAdjustmentsChange,
                    onCreativeChange = onCreativeChange,
                    onReset = onResetAdjustments
                )
                DrawerTab.SELFIE -> SelfieStudioSection(
                    selfie = state.selfieConfig,
                    mirrorFront = state.mirrorFrontCamera,
                    onSelfieChange = onSelfieChange,
                    onMirrorChange = onMirrorFrontChange
                )
                DrawerTab.FRAME -> FrameAndTextSection(
                    frameStyle = state.frameStyle,
                    watermark = state.watermark,
                    retroDate = state.creative.retroDateStamp,
                    onSelectFrame = onSelectFrame,
                    onWatermarkChange = onWatermarkChange,
                    onRetroDateChange = { onCreativeChange(state.creative.copy(retroDateStamp = it)) }
                )
                DrawerTab.CAMERA -> CameraControlsSection(
                    state = state,
                    onSelectAspect = onSelectAspect,
                    onSelectGrid = onSelectGrid,
                    onSelectTimer = onSelectTimer,
                    onSelectBurst = onSelectBurst,
                    onHorizonLevelChange = onHorizonLevelChange,
                    onMirrorFrontChange = onMirrorFrontChange,
                    onFlagshipEnhanceChange = onFlagshipEnhanceChange,
                    onPhotographicStyleChange = onPhotographicStyleChange,
                    onPortraitConfigChange = onPortraitConfigChange
                )
                DrawerTab.EXPORT -> ExportAndVideoSection(
                    exportConfig = state.exportConfig,
                    videoConfig = state.videoConfig,
                    onExportConfigChange = onExportConfigChange,
                    onVideoConfigChange = onVideoConfigChange
                )
            }
        }
    }
}

@Composable
fun ProControlsBar(
    pro: ProSettings,
    onUpdate: (ProSettings) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isoSteps = listOf(50, 100, 200, 400, 800, 1600, 3200)
    val shutterSteps = listOf(15, 30, 60, 125, 250, 500, 1000, 2000)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.68f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (pro.activeDial) {
            ProDial.EV -> {
                val evVal = pro.exposureIndex * pro.exposureStepEv
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (evVal > 0f) "+${"%.1f".format(evVal)}" else "${"%.1f".format(evVal)}",
                        color = LensAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(38.dp)
                    )
                    Slider(
                        value = pro.exposureIndex.toFloat(),
                        onValueChange = { onUpdate(pro.copy(exposureIndex = it.roundToInt(), manualExposure = false)) },
                        valueRange = pro.minExposureIndex.toFloat()..pro.maxExposureIndex.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = LensAccent, activeTrackColor = LensAccent, inactiveTrackColor = LensSurfaceVariant),
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                }
            }
            ProDial.ISO -> Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OptionChip("Auto", !pro.manualExposure) { onUpdate(pro.copy(manualExposure = false)) }
                isoSteps.forEach { v -> OptionChip(v.toString(), pro.manualExposure && pro.iso == v) { onUpdate(pro.copy(manualExposure = true, iso = v)) } }
            }
            ProDial.SHUTTER -> Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OptionChip("Auto", !pro.manualExposure) { onUpdate(pro.copy(manualExposure = false)) }
                shutterSteps.forEach { denom -> OptionChip("1/$denom", pro.manualExposure && pro.shutterDenominator == denom) { onUpdate(pro.copy(manualExposure = true, shutterDenominator = denom)) } }
            }
            ProDial.WB -> Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProWhiteBalance.entries.forEach { wb ->
                    val label = if (wb.kelvin > 0) "${wb.label} ${wb.kelvin}K" else wb.label
                    OptionChip(label, pro.whiteBalance == wb) { onUpdate(pro.copy(whiteBalance = wb)) }
                }
            }
            ProDial.FOCUS -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OptionChip("AF", !pro.manualFocus) { onUpdate(pro.copy(manualFocus = false)) }
                Slider(
                    value = pro.focusDistance,
                    onValueChange = { onUpdate(pro.copy(manualFocus = true, focusDistance = it)) },
                    valueRange = 0f..pro.maxFocusDiopters,
                    colors = SliderDefaults.colors(thumbColor = LensAccent, activeTrackColor = LensAccent, inactiveTrackColor = LensSurfaceVariant),
                    modifier = Modifier.weight(1f).height(26.dp)
                )
                Text(if (pro.manualFocus) "${"%.1f".format(pro.focusDistance)}D" else "Auto", color = LensAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(34.dp))
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            ProDial.entries.forEach { dial ->
                val selected = pro.activeDial == dial
                val valueText = when (dial) {
                    ProDial.EV -> { val ev = pro.exposureIndex * pro.exposureStepEv; if (ev > 0f) "+${"%.1f".format(ev)}" else "${"%.1f".format(ev)}" }
                    ProDial.ISO -> if (pro.manualExposure) "${pro.iso}" else "Auto"
                    ProDial.SHUTTER -> if (pro.manualExposure) "1/${pro.shutterDenominator}" else "Auto"
                    ProDial.WB -> pro.whiteBalance.label
                    ProDial.FOCUS -> if (pro.manualFocus) "MF" else "AF"
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (selected) LensAccent.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { onUpdate(pro.copy(activeDial = dial)) }.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(dial.label, fontSize = 9.sp, color = LensTextSecondary, fontWeight = FontWeight.Bold)
                    Text(valueText, fontSize = 11.sp, color = if (selected) LensAccent else LensTextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
            IconButton(onClick = onReset, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset Pro", tint = LensTextSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun FiltersSection(
    selected: FilterPreset,
    creative: CreativeEffects,
    onSelect: (FilterPreset) -> Unit,
    onRandomize: () -> Unit,
    onCreativeChange: (CreativeEffects) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("20 Cinema LUTs & Filters", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(LensAccent.copy(alpha = 0.16f))
                    .border(1.dp, LensAccent, RoundedCornerShape(12.dp))
                    .clickable(onClick = onRandomize)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Casino, contentDescription = null, tint = LensAccent, modifier = Modifier.size(13.dp))
                Text("Surprise", color = LensAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterPreset.entries.forEach { preset ->
                val isSelected = preset == selected
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onSelect(preset) }) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(presetSwatch(preset))
                            .border(if (isSelected) 2.5.dp else 1.dp, if (isSelected) LensAccent else LensDivider, RoundedCornerShape(14.dp))
                    ) {
                        if (preset.category == "LUT") {
                            Text(
                                "LUT",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(preset.label, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal, color = if (isSelected) LensAccent else LensTextSecondary)
                }
            }
        }

        if (selected != FilterPreset.NONE) {
            LabeledSlider("LUT Intensity", creative.filterIntensity * 100f, 0f..100f, unit = "%") {
                onCreativeChange(creative.copy(filterIntensity = it / 100f))
            }
        }

        Text("Light Leak Overlay", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightLeakStyle.entries.forEach { leak ->
                OptionChip(leak.label, creative.lightLeak == leak) { onCreativeChange(creative.copy(lightLeak = leak)) }
            }
        }
    }
}

private fun presetSwatch(preset: FilterPreset): Brush = when (preset) {
    FilterPreset.NONE -> Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF94A3B8)))
    FilterPreset.VIVID -> Brush.linearGradient(listOf(Color(0xFF06B6D4), Color(0xFFF43F5E)))
    FilterPreset.WARM -> Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFEA580C)))
    FilterPreset.COOL -> Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF67E8F9)))
    FilterPreset.BW -> Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFFE5E7EB)))
    FilterPreset.NOIR -> Brush.linearGradient(listOf(Color(0xFF09090B), Color(0xFF52525B)))
    FilterPreset.FADE -> Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFFCBD5E1)))
    FilterPreset.VINTAGE -> Brush.linearGradient(listOf(Color(0xFF78350F), Color(0xFFD6B88D)))
    FilterPreset.CINEMA -> Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFFFB923C)))
    FilterPreset.PASTEL -> Brush.linearGradient(listOf(Color(0xFFF9A8D4), Color(0xFFBFDBFE)))
    FilterPreset.TEAL_ORANGE -> Brush.linearGradient(listOf(Color(0xFF0D9488), Color(0xFFF97316)))
    FilterPreset.CYBERPUNK -> Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF6366F1)))
    FilterPreset.GOLDEN_HOUR -> Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706)))
    FilterPreset.MOODY_GREEN -> Brush.linearGradient(listOf(Color(0xFF14532D), Color(0xFF4D7C0F)))
    FilterPreset.KODAK_400 -> Brush.linearGradient(listOf(Color(0xFFCA8A04), Color(0xFFFEF08A)))
    FilterPreset.FUJI_VELVET -> Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF38BDF8)))
    FilterPreset.TOKYO_NIGHT -> Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF818CF8)))
    FilterPreset.PEACH_GLOW -> Brush.linearGradient(listOf(Color(0xFFFDBA74), Color(0xFFFDA4AF)))
    FilterPreset.AMBER_FILM -> Brush.linearGradient(listOf(Color(0xFF92400E), Color(0xFFF59E0B)))
    FilterPreset.EMERALD -> Brush.linearGradient(listOf(Color(0xFF047857), Color(0xFF6EE7B7)))
}

@Composable
private fun AdjustmentsSection(
    adjustments: ColorAdjustments,
    creative: CreativeEffects,
    onChange: (ColorAdjustments) -> Unit,
    onCreativeChange: (CreativeEffects) -> Unit,
    onReset: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Color Tuning & Film Effects", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            TextButton(onClick = onReset, enabled = !adjustments.isDefault) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset", fontSize = 12.sp)
            }
        }
        LabeledSlider("Brightness", adjustments.brightness, -100f..100f) { onChange(adjustments.copy(brightness = it)) }
        LabeledSlider("Contrast", adjustments.contrast, -100f..100f) { onChange(adjustments.copy(contrast = it)) }
        LabeledSlider("Saturation", adjustments.saturation, -100f..100f) { onChange(adjustments.copy(saturation = it)) }
        LabeledSlider("Warmth", adjustments.warmth, -100f..100f) { onChange(adjustments.copy(warmth = it)) }
        HorizontalDivider(color = LensDivider.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 4.dp))
        LabeledSlider("Film Grain", creative.filmGrain * 100f, 0f..100f, unit = "%") { onCreativeChange(creative.copy(filmGrain = it / 100f)) }
        LabeledSlider("Vignette", creative.vignette * 100f, 0f..100f, unit = "%") { onCreativeChange(creative.copy(vignette = it / 100f)) }
    }
}

@Composable
private fun SelfieStudioSection(
    selfie: SelfieConfig,
    mirrorFront: Boolean,
    onSelfieChange: (SelfieConfig) -> Unit,
    onMirrorChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Selfie Studio (Active on Front Camera)", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        LabeledSlider("Skin Smoothness", selfie.skinSmooth * 100f, 0f..100f, unit = "%") { onSelfieChange(selfie.copy(skinSmooth = it / 100f)) }
        LabeledSlider("Radiant Glow", selfie.radiantGlow * 100f, 0f..100f, unit = "%") { onSelfieChange(selfie.copy(radiantGlow = it / 100f)) }
        LabeledSlider("Rosy Warm Tone", selfie.rosyTone * 100f, 0f..100f, unit = "%") { onSelfieChange(selfie.copy(rosyTone = it / 100f)) }

        Text("Screen Ring Flash (Low Light Selfies)", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScreenFlashTint.entries.forEach { tint ->
                OptionChip(tint.label, selfie.ringFlashTint == tint) { onSelfieChange(selfie.copy(ringFlashTint = tint)) }
            }
        }
        SwitchRow("Mirror Selfie", mirrorFront, onMirrorChange)
    }
}

@Composable
private fun FrameAndTextSection(
    frameStyle: FrameStyle,
    watermark: WatermarkConfig,
    retroDate: Boolean,
    onSelectFrame: (FrameStyle) -> Unit,
    onWatermarkChange: (WatermarkConfig) -> Unit,
    onRetroDateChange: (Boolean) -> Unit
) {
    val swatches = listOf(0xFFFFFFFF.toInt() to Color.White, 0xFFB8B1A6.toInt() to LensAccent, 0xFFD8C9A3.toInt() to Color(0xFFD8C9A3), 0xFFD65C56.toInt() to Color(0xFFD65C56), 0xFF14161A.toInt() to Color(0xFF14161A))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Frame Border", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FrameStyle.entries.forEach { style -> OptionChip(style.label, style == frameStyle) { onSelectFrame(style) } }
        }
        SwitchRow("Retro Orange Film Date ('26 12 26)", retroDate, onRetroDateChange)
        HorizontalDivider(color = LensDivider.copy(alpha = 0.5f))
        SwitchRow("Date & Time Stamp", watermark.showTimestamp) { onWatermarkChange(watermark.copy(showTimestamp = it)) }
        if (watermark.showTimestamp) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("yyyy.MM.dd HH:mm", "dd MMM yyyy", "yyyy/MM/dd", "HH:mm:ss").forEach { fmt ->
                    OptionChip(fmt, watermark.timestampFormat == fmt) { onWatermarkChange(watermark.copy(timestampFormat = fmt)) }
                }
            }
        }
        SwitchRow("Watermark Badge", watermark.showWatermark) { onWatermarkChange(watermark.copy(showWatermark = it)) }
        if (watermark.showWatermark) {
            CompactTextField(watermark.watermarkText, "Watermark text") { onWatermarkChange(watermark.copy(watermarkText = it.take(36))) }
        }
        CompactTextField(watermark.customText, "Custom caption / overlay text") { onWatermarkChange(watermark.copy(customText = it.take(48))) }
        Text("Overlay Position", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OverlayPosition.entries.forEach { pos -> OptionChip(pos.label, watermark.position == pos) { onWatermarkChange(watermark.copy(position = pos)) } }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Color", color = LensTextSecondary, fontSize = 12.sp)
            swatches.forEach { (argb, color) ->
                val selected = watermark.textColorArgb == argb
                Box(Modifier.size(26.dp).clip(CircleShape).background(color).border(if (selected) 2.5.dp else 1.dp, if (selected) LensAccent else LensDivider, CircleShape).clickable { onWatermarkChange(watermark.copy(textColorArgb = argb)) })
            }
        }
        LabeledSlider("Text Size", watermark.textSizeSp, 10f..28f, unit = "sp") { onWatermarkChange(watermark.copy(textSizeSp = it)) }
        LabeledSlider("Opacity", watermark.textOpacity * 100f, 20f..100f, unit = "%") { onWatermarkChange(watermark.copy(textOpacity = it / 100f)) }
    }
}

@Composable
private fun CameraControlsSection(
    state: CameraUiState,
    onSelectAspect: (AspectRatioMode) -> Unit,
    onSelectGrid: (GridMode) -> Unit,
    onSelectTimer: (TimerMode) -> Unit,
    onSelectBurst: (BurstMode) -> Unit,
    onHorizonLevelChange: (Boolean) -> Unit,
    onMirrorFrontChange: (Boolean) -> Unit,
    onFlagshipEnhanceChange: (Boolean) -> Unit,
    onPhotographicStyleChange: (PhotographicStyle) -> Unit,
    onPortraitConfigChange: (PortraitConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SwitchRow("Photonic HDR+ Engine (Filmic Tone & Denoise)", state.flagshipEnhance, onFlagshipEnhanceChange)
        if (state.flagshipEnhance) {
            Text("Photographic Style", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotographicStyle.entries.forEach { style ->
                    OptionChip(style.label, state.photographicStyle == style) { onPhotographicStyleChange(style) }
                }
            }
        }
        SwitchRow("Spirit Horizon Level", state.showHorizonLevel, onHorizonLevelChange)
        HorizontalDivider(color = LensDivider.copy(alpha = 0.5f))
        Text("Burst Mode", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BurstMode.entries.forEach { b -> OptionChip(b.label, state.burstMode == b) { onSelectBurst(b) } }
        }
        Text("Aspect Ratio", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AspectRatioMode.entries.forEach { mode -> OptionChip(mode.label, state.aspectRatio == mode) { onSelectAspect(mode) } }
        }
        Text("Composition Grid", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GridMode.entries.forEach { mode -> OptionChip(mode.label, state.gridMode == mode) { onSelectGrid(mode) } }
        }
        Text("Self Timer", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimerMode.entries.forEach { mode -> OptionChip(mode.label, state.timerMode == mode) { onSelectTimer(mode) } }
        }
        SwitchRow("Mirror Front Camera", state.mirrorFrontCamera, onMirrorFrontChange)
        HorizontalDivider(color = LensDivider.copy(alpha = 0.5f))
        Text("Portrait Depth & Look", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        SwitchRow("Soft Skin Glow", state.portraitConfig.skinSoftGlow) { onPortraitConfigChange(state.portraitConfig.copy(skinSoftGlow = it)) }
        SwitchRow("Optical Edge Vignette", state.portraitConfig.subtleVignette) { onPortraitConfigChange(state.portraitConfig.copy(subtleVignette = it)) }
    }
}

@Composable
private fun ExportAndVideoSection(
    exportConfig: ExportConfig,
    videoConfig: VideoConfig,
    onExportConfigChange: (ExportConfig) -> Unit,
    onVideoConfigChange: (VideoConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Photo Format", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExportFormat.entries.forEach { format -> OptionChip(format.label, exportConfig.format == format) { onExportConfigChange(exportConfig.copy(format = format)) } }
        }
        if (exportConfig.format != ExportFormat.PNG) {
            LabeledSlider("Photo Quality", exportConfig.quality.toFloat(), 10f..100f, unit = "%") { onExportConfigChange(exportConfig.copy(quality = it.roundToInt())) }
        } else {
            Text("PNG is lossless — quality slider applies to JPEG and WebP.", color = LensTextSecondary, fontSize = 11.sp)
        }
        HorizontalDivider(color = LensDivider.copy(alpha = 0.5f))
        Text("Video Quality (MP4)", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VideoQualityOption.entries.forEach { q -> OptionChip(q.label, videoConfig.quality == q) { onVideoConfigChange(videoConfig.copy(quality = q)) } }
        }
        Text("Frame Rate", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VideoFpsOption.entries.forEach { fps ->
                val enabled = fps == VideoFpsOption.FPS_30 || videoConfig.supports60Fps
                OptionChip(if (!enabled) "${fps.label} (N/A)" else fps.label, videoConfig.fps == fps) { if (enabled) onVideoConfigChange(videoConfig.copy(fps = fps)) }
            }
        }
        Text("Video Bitrate Profile", color = LensTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VideoBitrateProfile.entries.forEach { profile -> OptionChip(profile.label, videoConfig.bitrateProfile == profile) { onVideoConfigChange(videoConfig.copy(bitrateProfile = profile)) } }
        }
        SwitchRow("Optical Video Stabilization", videoConfig.stabilization) { onVideoConfigChange(videoConfig.copy(stabilization = it)) }
        SwitchRow("Record Audio", videoConfig.recordAudio) { onVideoConfigChange(videoConfig.copy(recordAudio = it)) }
    }
}

@Composable
fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) LensAccent.copy(alpha = 0.2f) else LensSurfaceVariant)
            .border(1.dp, if (selected) LensAccent else LensDivider, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = if (selected) LensAccent else LensTextPrimary)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = LensTextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF042F2E), checkedTrackColor = LensAccent, uncheckedThumbColor = LensTextSecondary, uncheckedTrackColor = LensSurfaceVariant)
        )
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String = "", onValueChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = LensTextPrimary, fontSize = 12.sp)
            val display = if (value > 0 && range.start < 0f) "+${value.roundToInt()}$unit" else "${value.roundToInt()}$unit"
            Text(display, color = LensAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = LensAccent, activeTrackColor = LensAccent, inactiveTrackColor = LensSurfaceVariant), modifier = Modifier.height(30.dp))
    }
}

@Composable
private fun CompactTextField(value: String, label: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label, fontSize = 12.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LensAccent, unfocusedBorderColor = LensDivider, focusedLabelColor = LensAccent, unfocusedLabelColor = LensTextSecondary, focusedTextColor = LensTextPrimary, unfocusedTextColor = LensTextPrimary)
    )
}
