package com.lenscraft.camera.util

import android.graphics.ColorMatrix
import com.lenscraft.camera.model.ColorAdjustments
import com.lenscraft.camera.model.FilterPreset
import com.lenscraft.camera.model.SelfieConfig

object FilterMatrix {

    private val IDENTITY = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    /**
     * Builds a combined [ColorMatrix] from preset LUT (blended by [filterIntensity]),
     * manual [ColorAdjustments], and optional Selfie radiant/rosy tuning.
     */
    fun buildColorMatrix(
        preset: FilterPreset,
        adjustments: ColorAdjustments,
        filterIntensity: Float = 1f,
        applySelfieTone: Boolean = false,
        selfieConfig: SelfieConfig = SelfieConfig()
    ): ColorMatrix {
        val result = ColorMatrix()

        // 1. Blended LUT preset
        if (preset != FilterPreset.NONE && filterIntensity > 0.01f) {
            result.postConcat(blendWithIdentity(presetMatrix(preset), filterIntensity.coerceIn(0f, 1f)))
        }

        // 2. Selfie radiant glow + warm rosy skin tone (front camera)
        if (applySelfieTone) {
            if (selfieConfig.radiantGlow > 0.01f) {
                val lift = selfieConfig.radiantGlow * 16f
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1f, 0f, 0f, 0f, lift,
                            0f, 1f, 0f, 0f, lift,
                            0f, 0f, 1f, 0f, lift * 0.96f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            if (selfieConfig.rosyTone > 0.01f) {
                val rBoost = 1f + selfieConfig.rosyTone * 0.09f
                val bShift = -selfieConfig.rosyTone * 4f
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            rBoost, 0f, 0f, 0f, selfieConfig.rosyTone * 7f,
                            0f, 1f + selfieConfig.rosyTone * 0.02f, 0f, 0f, 0f,
                            0f, 0f, 1f, 0f, bShift,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }

        // 3. Manual saturation (-100..+100 -> 0..2)
        if (adjustments.saturation != 0f) {
            val sat = (1f + adjustments.saturation / 100f).coerceIn(0f, 2f)
            result.postConcat(ColorMatrix().apply { setSaturation(sat) })
        }

        // 4. Manual warmth
        if (adjustments.warmth != 0f) {
            val w = (adjustments.warmth / 100f).coerceIn(-1f, 1f)
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f + w * 0.22f, 0f, 0f, 0f, w * 18f,
                        0f, 1f + w * 0.04f, 0f, 0f, w * 4f,
                        0f, 0f, 1f - w * 0.22f, 0f, -w * 18f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        // 5. Manual contrast
        if (adjustments.contrast != 0f) {
            val c = (1f + adjustments.contrast / 133f).coerceIn(0.4f, 1.85f)
            result.postConcat(contrastScale(c, 0f))
        }

        // 6. Manual brightness
        if (adjustments.brightness != 0f) {
            val b = (adjustments.brightness * 0.9f).coerceIn(-90f, 90f)
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, b,
                        0f, 1f, 0f, 0f, b,
                        0f, 0f, 1f, 0f, b,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        return result
    }

    fun isIdentity(
        preset: FilterPreset,
        adjustments: ColorAdjustments,
        filterIntensity: Float = 1f,
        applySelfieTone: Boolean = false,
        selfieConfig: SelfieConfig = SelfieConfig()
    ): Boolean {
        val noLut = preset == FilterPreset.NONE || filterIntensity <= 0.01f
        val noSelfie = !applySelfieTone || (selfieConfig.radiantGlow <= 0.01f && selfieConfig.rosyTone <= 0.01f)
        return noLut && adjustments.isDefault && noSelfie
    }

    private fun blendWithIdentity(target: ColorMatrix, amount: Float): ColorMatrix {
        val arr = target.array
        val out = FloatArray(20)
        for (i in 0 until 20) {
            out[i] = IDENTITY[i] + (arr[i] - IDENTITY[i]) * amount
        }
        return ColorMatrix(out)
    }

    private fun presetMatrix(preset: FilterPreset): ColorMatrix {
        return when (preset) {
            FilterPreset.NONE -> ColorMatrix()

            FilterPreset.VIVID -> ColorMatrix().apply {
                setSaturation(1.42f)
                postConcat(contrastScale(1.12f, 4f))
            }

            FilterPreset.WARM -> ColorMatrix(
                floatArrayOf(
                    1.12f, 0f, 0f, 0f, 12f,
                    0f, 1.03f, 0f, 0f, 4f,
                    0f, 0f, 0.86f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )

            FilterPreset.COOL -> ColorMatrix(
                floatArrayOf(
                    0.88f, 0f, 0f, 0f, -6f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 1.15f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )

            FilterPreset.BW -> ColorMatrix().apply { setSaturation(0f) }

            FilterPreset.NOIR -> ColorMatrix().apply {
                setSaturation(0f)
                postConcat(contrastScale(1.4f, -10f))
            }

            FilterPreset.FADE -> ColorMatrix(
                floatArrayOf(
                    0.92f, 0f, 0f, 0f, 22f,
                    0f, 0.92f, 0f, 0f, 20f,
                    0f, 0f, 0.90f, 0f, 26f,
                    0f, 0f, 0f, 1f, 0f
                )
            )

            FilterPreset.VINTAGE -> ColorMatrix(
                floatArrayOf(
                    0.61f, 0.50f, 0.12f, 0f, 10f,
                    0.23f, 0.80f, 0.11f, 0f, 6f,
                    0.18f, 0.35f, 0.44f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )

            FilterPreset.CINEMA -> ColorMatrix(
                floatArrayOf(
                    1.08f, 0.04f, -0.02f, 0f, -6f,
                    0.02f, 1.00f, 0.02f, 0f, 0f,
                    -0.06f, 0.08f, 1.12f, 0f, 8f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.14f, -4f)) }

            FilterPreset.PASTEL -> ColorMatrix().apply {
                setSaturation(0.78f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.02f, 0f, 0f, 0f, 20f,
                            0f, 1.00f, 0f, 0f, 16f,
                            0f, 0f, 1.04f, 0f, 24f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }

            FilterPreset.TEAL_ORANGE -> ColorMatrix(
                floatArrayOf(
                    1.18f, 0.04f, -0.10f, 0f, 8f,
                    -0.04f, 1.02f, 0.06f, 0f, 2f,
                    -0.12f, 0.14f, 1.16f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.12f, -4f)) }

            FilterPreset.CYBERPUNK -> ColorMatrix(
                floatArrayOf(
                    1.20f, -0.05f, 0.18f, 0f, 6f,
                    -0.08f, 0.94f, 0.14f, 0f, -4f,
                    0.12f, 0.06f, 1.32f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.18f, -4f)) }

            FilterPreset.GOLDEN_HOUR -> ColorMatrix(
                floatArrayOf(
                    1.18f, 0.06f, 0f, 0f, 18f,
                    0.02f, 1.06f, -0.02f, 0f, 8f,
                    0f, -0.06f, 0.80f, 0f, -12f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.06f, 2f)) }

            FilterPreset.MOODY_GREEN -> ColorMatrix(
                floatArrayOf(
                    0.86f, 0.08f, 0f, 0f, -6f,
                    0.04f, 1.04f, 0.02f, 0f, 4f,
                    0f, 0.08f, 0.90f, 0f, -4f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.16f, -10f)) }

            FilterPreset.KODAK_400 -> ColorMatrix(
                floatArrayOf(
                    1.12f, 0.04f, -0.02f, 0f, 14f,
                    0.02f, 1.04f, 0.02f, 0f, 10f,
                    -0.04f, 0.02f, 0.92f, 0f, 8f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.08f, 4f)) }

            FilterPreset.FUJI_VELVET -> ColorMatrix(
                floatArrayOf(
                    0.96f, 0.02f, 0.04f, 0f, 6f,
                    0.02f, 1.12f, 0.02f, 0f, 6f,
                    0.02f, 0.06f, 1.08f, 0f, 8f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.14f, -2f)) }

            FilterPreset.TOKYO_NIGHT -> ColorMatrix(
                floatArrayOf(
                    0.92f, 0f, 0.14f, 0f, -8f,
                    -0.02f, 1.04f, 0.08f, 0f, 0f,
                    0.10f, 0.12f, 1.24f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.20f, -8f)) }

            FilterPreset.PEACH_GLOW -> ColorMatrix(
                floatArrayOf(
                    1.10f, 0.04f, 0f, 0f, 18f,
                    0.02f, 1.00f, 0.02f, 0f, 10f,
                    0.02f, 0f, 0.96f, 0f, 8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )

            FilterPreset.AMBER_FILM -> ColorMatrix(
                floatArrayOf(
                    1.20f, 0.08f, -0.04f, 0f, 10f,
                    0.04f, 1.00f, -0.04f, 0f, 2f,
                    -0.04f, -0.08f, 0.78f, 0f, -14f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.14f, -6f)) }

            FilterPreset.EMERALD -> ColorMatrix(
                floatArrayOf(
                    0.88f, 0.04f, 0f, 0f, -4f,
                    0.06f, 1.16f, 0.04f, 0f, 4f,
                    0.02f, 0.10f, 1.02f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f
                )
            ).apply { postConcat(contrastScale(1.12f, -2f)) }
        }
    }

    private fun contrastScale(c: Float, brightness: Float): ColorMatrix {
        val t = (-0.5f * c + 0.5f) * 255f + brightness
        return ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
}
