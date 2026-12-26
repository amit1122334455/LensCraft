package com.lenscraft.camera.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.lenscraft.camera.model.AspectRatioMode
import com.lenscraft.camera.model.CaptureMode
import com.lenscraft.camera.model.ColorAdjustments
import com.lenscraft.camera.model.CreativeEffects
import com.lenscraft.camera.model.ExportConfig
import com.lenscraft.camera.model.ExportFormat
import com.lenscraft.camera.model.FilterPreset
import com.lenscraft.camera.model.FrameStyle
import com.lenscraft.camera.model.LightLeakStyle
import com.lenscraft.camera.model.OverlayPosition
import com.lenscraft.camera.model.PhotographicStyle
import com.lenscraft.camera.model.PortraitConfig
import com.lenscraft.camera.model.SelfieConfig
import com.lenscraft.camera.model.WatermarkConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

object ImageProcessor {

    const val RELATIVE_IMAGE_DIR = "Pictures/LensCraft"
    const val RELATIVE_VIDEO_DIR = "Movies/LensCraft"

    suspend fun processAndSaveCapture(
        context: Context,
        sourceFile: File,
        mirrorHorizontally: Boolean,
        isFrontCamera: Boolean,
        captureMode: CaptureMode,
        aspectRatio: AspectRatioMode,
        flagshipEnhance: Boolean,
        photographicStyle: PhotographicStyle = PhotographicStyle.STANDARD,
        portraitConfig: PortraitConfig,
        selfieConfig: SelfieConfig,
        preset: FilterPreset,
        adjustments: ColorAdjustments,
        creative: CreativeEffects,
        frameStyle: FrameStyle,
        watermark: WatermarkConfig,
        exportConfig: ExportConfig
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBitmap = decodeOrientedBitmap(sourceFile, mirrorHorizontally)
                ?: error("Failed to decode captured photo")

            val cropped = cropToAspect(rawBitmap, aspectRatio)
            if (cropped !== rawBitmap) rawBitmap.recycle()

            // 1. Flagship Photonic Filmic Pipeline (highlight roll-off, shadow denoise, micro-clarity & skin-protected vibrance)
            val enhanced = if (flagshipEnhance) {
                applyFlagshipEnhance(cropped, photographicStyle).also {
                    if (it !== cropped) cropped.recycle()
                }
            } else {
                cropped
            }

            // 2. Selfie gentle skin smoothing (front camera)
            val smoothed = if (isFrontCamera && selfieConfig.skinSmooth > 0.05f) {
                applySelfieSkinSmooth(enhanced, selfieConfig.skinSmooth).also {
                    if (it !== enhanced) enhanced.recycle()
                }
            } else {
                enhanced
            }

            // 3. Portrait bokeh depth blur
            val portraited = if (captureMode == CaptureMode.PORTRAIT) {
                applyPortraitBokeh(smoothed, portraitConfig).also {
                    if (it !== smoothed) smoothed.recycle()
                }
            } else {
                smoothed
            }

            // 4. Blended LUT + Selfie tone + manual color sliders
            val filtered = applyColorMatrix(
                source = portraited,
                preset = preset,
                adjustments = adjustments,
                filterIntensity = creative.filterIntensity,
                applySelfieTone = isFrontCamera,
                selfieConfig = selfieConfig
            )
            if (filtered !== portraited) portraited.recycle()

            // 5. Creative overlays: light leak, vignette, film grain
            applyCreativeEffects(filtered, creative)

            // 6. Frame border
            val framed = applyFrame(filtered, frameStyle)
            if (framed !== filtered) filtered.recycle()

            // 7. Retro quartz film date stamp (optional)
            if (creative.retroDateStamp) {
                drawRetroDateStamp(framed)
            }

            // 8. Watermark, timestamp & custom caption
            drawWatermarkAndText(framed, watermark, frameStyle)

            val prefix = when {
                captureMode == CaptureMode.PORTRAIT -> "LC_PORTRAIT"
                isFrontCamera -> "LC_SELFIE"
                captureMode == CaptureMode.PRO -> "LC_PRO"
                else -> "LC"
            }
            val uri = saveBitmapToMediaStore(context, framed, exportConfig, prefix)
            framed.recycle()
            sourceFile.delete()
            uri
        }
    }

    suspend fun reExportImage(
        context: Context,
        sourceUri: Uri,
        exportConfig: ExportConfig,
        scalePercent: Int = 100
    ): Result<Pair<Uri, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: error("Could not read image")

            val scale = scalePercent.coerceIn(25, 100) / 100f
            val finalBitmap = if (scale < 0.99f) {
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val savedUri = saveBitmapToMediaStore(context, finalBitmap, exportConfig, "LC_EXP")
            finalBitmap.recycle()

            val sizeBytes = queryFileSize(context, savedUri)
            savedUri to sizeBytes
        }
    }

    /** Subtle soft-focus blend for flattering front-camera skin smoothing. */
    private fun applySelfieSkinSmooth(source: Bitmap, amount: Float): Bitmap {
        val w = source.width
        val h = source.height
        val out = source.copy(Bitmap.Config.ARGB_8888, true)

        val smallW = (w / 6).coerceAtLeast(24)
        val smallH = (h / 6).coerceAtLeast(24)
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        fastBoxBlur(small, radius = 2 + (amount * 2f).roundToInt())
        val soft = Bitmap.createScaledBitmap(small, w, h, true)
        small.recycle()

        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (amount.coerceIn(0f, 1f) * 105f).roundToInt()
        }
        canvas.drawBitmap(soft, 0f, 0f, paint)
        soft.recycle()
        return out
    }

    private fun applyCreativeEffects(bitmap: Bitmap, creative: CreativeEffects) {
        val w = bitmap.width
        val h = bitmap.height
        val canvas = Canvas(bitmap)

        // Light Leak
        if (creative.lightLeak != LightLeakStyle.NONE) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            }
            when (creative.lightLeak) {
                LightLeakStyle.NONE -> Unit
                LightLeakStyle.WARM_SUN -> {
                    paint.shader = RadialGradient(
                        w * 0.08f, h * 0.14f, max(w, h) * 0.65f,
                        intArrayOf(Color.argb(150, 255, 190, 90), Color.argb(70, 255, 110, 40), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                }
                LightLeakStyle.SUNSET -> {
                    paint.shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        intArrayOf(Color.argb(135, 255, 90, 120), Color.argb(55, 255, 165, 60), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.42f, 0.85f), Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                }
                LightLeakStyle.NEON_PRISM -> {
                    paint.shader = LinearGradient(
                        0f, 0f, w.toFloat(), h * 0.8f,
                        intArrayOf(Color.argb(120, 94, 234, 212), Color.TRANSPARENT, Color.argb(125, 236, 72, 153)),
                        floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                }
                LightLeakStyle.RETRO_BURN -> {
                    paint.shader = RadialGradient(
                        w * 0.94f, h * 0.86f, max(w, h) * 0.58f,
                        intArrayOf(Color.argb(175, 255, 80, 20), Color.argb(80, 255, 160, 40), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                }
            }
        }

        // Optical Vignette
        if (creative.vignette > 0.02f) {
            val alpha = (creative.vignette.coerceIn(0f, 1f) * 165f).roundToInt()
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f, h / 2f, max(w, h) * 0.68f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(alpha, 0, 0, 0)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vigPaint)
        }

        // Analog Film Grain (fast tiled overlay)
        if (creative.filmGrain > 0.02f) {
            val tileSize = 180
            val tile = Bitmap.createBitmap(tileSize, tileSize, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(tileSize * tileSize)
            val rng = Random(System.currentTimeMillis())
            val alpha = (creative.filmGrain.coerceIn(0f, 1f) * 60f).roundToInt()
            for (i in pixels.indices) {
                val n = rng.nextInt(256)
                pixels[i] = (alpha shl 24) or (n shl 16) or (n shl 8) or n
            }
            tile.setPixels(pixels, 0, tileSize, 0, 0, tileSize, tileSize)
            val paint = Paint().apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
            }
            var y = 0
            while (y < h) {
                var x = 0
                while (x < w) {
                    canvas.drawBitmap(tile, x.toFloat(), y.toFloat(), paint)
                    x += tileSize
                }
                y += tileSize
            }
            tile.recycle()
        }
    }

    private fun drawRetroDateStamp(bitmap: Bitmap) {
        val canvas = Canvas(bitmap)
        val minSide = min(bitmap.width, bitmap.height).toFloat()
        val text = SimpleDateFormat("''yy MM dd", Locale.US).format(Date())
        val sizePx = (minSide * 0.044f).coerceAtLeast(24f)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 255, 92, 0)
            textSize = sizePx
            typeface = Typeface.MONOSPACE
            setShadowLayer(sizePx * 0.35f, 0f, 0f, Color.argb(200, 255, 68, 0))
        }
        val x = bitmap.width - minSide * 0.06f - glowPaint.measureText(text)
        val y = bitmap.height - minSide * 0.06f
        canvas.drawText(text, x, y, glowPaint)
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 196, 84)
            textSize = sizePx
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText(text, x, y, corePaint)
    }

    /**
     * Photonic Filmic Image Engine (flagship photographic look):
     * - Filmic highlight roll-off + balanced shadow lift
     * - Selective shadow denoising (smooths noisy dark areas while preserving crisp edges)
     * - Dual-stage micro-contrast & gentle edge sharpening
     * - Skin-tone protected natural vibrance
     * - Selectable Photographic Style tuning
     */
    private fun applyFlagshipEnhance(source: Bitmap, style: PhotographicStyle): Bitmap {
        val w = source.width
        val h = source.height
        val work = source.copy(Bitmap.Config.ARGB_8888, true)

        val contrastPow = when (style) {
            PhotographicStyle.RICH_CONTRAST -> 1.24f
            PhotographicStyle.VIBRANT -> 1.15f
            else -> 1.14f
        }
        val shadowLift = when (style) {
            PhotographicStyle.RICH_CONTRAST -> 0.015f
            else -> 0.052f
        }
        val vibranceAmount = when (style) {
            PhotographicStyle.VIBRANT -> 0.28f
            PhotographicStyle.RICH_CONTRAST -> 0.16f
            else -> 0.18f
        }
        val warmthShift = when (style) {
            PhotographicStyle.WARM -> 9f
            PhotographicStyle.COOL -> -9f
            else -> 2f // crisp flagship neutral-warm bias
        }

        // Filmic S-curve + soft highlight shoulder roll-off
        val lut = IntArray(256) { i ->
            val x = i / 255f
            val sCurve = if (x < 0.5f) {
                0.5f * (2f * x).pow(contrastPow)
            } else {
                1f - 0.5f * (2f * (1f - x)).pow(1.06f)
            }
            // Lift deep shadows gracefully
            val lifted = sCurve + (1f - sCurve) * (1f - x).pow(3.6f) * shadowLift
            // Soft highlight shoulder compression above 0.78 to prevent harsh clipping
            val rolled = if (lifted > 0.78f) {
                0.78f + (lifted - 0.78f) * 0.84f / (1f + (lifted - 0.78f) * 0.35f)
            } else {
                lifted
            }
            (rolled * 255f).roundToInt().coerceIn(0, 255)
        }

        // Low-res soft reference for micro-clarity + shadow denoising
        val smallW = (w / 5).coerceAtLeast(16)
        val smallH = (h / 5).coerceAtLeast(16)
        val small = Bitmap.createScaledBitmap(work, smallW, smallH, true)
        fastBoxBlur(small, radius = 3)
        val softRef = Bitmap.createScaledBitmap(small, w, h, true)
        small.recycle()

        val rowPixels = IntArray(w)
        val blurRow = IntArray(w)
        val clarityAmount = 0.28f

        for (y in 0 until h) {
            work.getPixels(rowPixels, 0, w, 0, y, w, 1)
            softRef.getPixels(blurRow, 0, w, 0, y, w, 1)
            for (x in 0 until w) {
                val p = rowPixels[x]
                val b = blurRow[x]
                val a = p ushr 24

                var r = (p shr 16) and 0xFF
                var g = (p shr 8) and 0xFF
                var bl = p and 0xFF

                val br = (b shr 16) and 0xFF
                val bg = (b shr 8) and 0xFF
                val bb = b and 0xFF

                val luma = (0.299f * r + 0.587f * g + 0.114f * bl) / 255f

                // Selective shadow denoising on low-contrast dark areas
                val diff = abs(r - br) + abs(g - bg) + abs(bl - bb)
                if (luma < 0.26f && diff < 28) {
                    val denoiseMix = ((0.26f - luma) / 0.26f) * 0.42f
                    r = (r * (1f - denoiseMix) + br * denoiseMix).roundToInt()
                    g = (g * (1f - denoiseMix) + bg * denoiseMix).roundToInt()
                    bl = (bl * (1f - denoiseMix) + bb * denoiseMix).roundToInt()
                } else {
                    // Edge-aware micro-clarity (avoid halos on huge high-contrast edges)
                    val edgeScale = if (diff > 95) clarityAmount * 0.45f else clarityAmount
                    r = (r + ((r - br) * edgeScale)).roundToInt().coerceIn(0, 255)
                    g = (g + ((g - bg) * edgeScale)).roundToInt().coerceIn(0, 255)
                    bl = (bl + ((bl - bb) * edgeScale)).roundToInt().coerceIn(0, 255)
                }

                // Filmic tone LUT
                r = lut[r]
                g = lut[g]
                bl = lut[bl]

                // Photographic style neutral-warm/cool balance
                r = (r + warmthShift).roundToInt().coerceIn(0, 255)
                bl = (bl - warmthShift * 0.85f).roundToInt().coerceIn(0, 255)

                // Skin-tone protected natural vibrance
                val maxC = max(r, max(g, bl))
                val minC = min(r, min(g, bl))
                val sat = if (maxC == 0) 0f else (maxC - minC) / maxC.toFloat()
                val isSkinLike = r > g && g > bl && (r - bl) > 20 && luma in 0.22f..0.86f
                val avg = (r + g + bl) / 3f
                val effVibrance = if (isSkinLike) vibranceAmount * 0.35f else vibranceAmount
                val boost = (1f - sat) * effVibrance
                r = (r + (r - avg) * boost).roundToInt().coerceIn(0, 255)
                g = (g + (g - avg) * boost).roundToInt().coerceIn(0, 255)
                bl = (bl + (bl - avg) * boost).roundToInt().coerceIn(0, 255)

                rowPixels[x] = (a shl 24) or (r shl 16) or (g shl 8) or bl
            }
            work.setPixels(rowPixels, 0, w, 0, y, w, 1)
        }
        softRef.recycle()
        return work
    }

    private fun applyPortraitBokeh(source: Bitmap, config: PortraitConfig): Bitmap {
        val w = source.width
        val h = source.height
        val out = source.copy(Bitmap.Config.ARGB_8888, true)

        val strength = ((8.0f - config.apertureFStop) / (8.0f - 1.4f)).coerceIn(0.08f, 1f)
        val scaleDiv = (4f + strength * 6f).roundToInt().coerceIn(3, 10)
        val blurRadius = (3 + strength * 8f).roundToInt().coerceIn(2, 12)

        val smallW = (w / scaleDiv).coerceAtLeast(32)
        val smallH = (h / scaleDiv).coerceAtLeast(32)
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        fastBoxBlur(small, blurRadius)
        fastBoxBlur(small, (blurRadius * 0.7f).roundToInt().coerceAtLeast(2))
        val blurredFull = Bitmap.createScaledBitmap(small, w, h, true)
        small.recycle()

        val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(mask)
        val cx = config.focusX.coerceIn(0.1f, 0.9f) * w
        val cy = config.focusY.coerceIn(0.1f, 0.9f) * h
        val baseRadius = min(w, h) * (0.44f + (1f - strength) * 0.16f)

        val gradient = RadialGradient(
            cx, cy, baseRadius,
            intArrayOf(Color.BLACK, Color.BLACK, Color.TRANSPARENT),
            floatArrayOf(0f, 0.46f, 1f),
            Shader.TileMode.CLAMP
        )
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = gradient }
        maskCanvas.save()
        maskCanvas.scale(1f, 1.24f, cx, cy)
        maskCanvas.drawCircle(cx, cy, baseRadius, maskPaint)
        maskCanvas.restore()

        val sharpLayer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val sharpCanvas = Canvas(sharpLayer)
        sharpCanvas.drawBitmap(source, 0f, 0f, null)
        val xferPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        sharpCanvas.drawBitmap(mask, 0f, 0f, xferPaint)
        mask.recycle()

        val outCanvas = Canvas(out)
        outCanvas.drawBitmap(blurredFull, 0f, 0f, null)
        outCanvas.drawBitmap(sharpLayer, 0f, 0f, null)
        blurredFull.recycle()
        sharpLayer.recycle()

        if (config.subtleVignette) {
            val vigGrad = RadialGradient(
                w / 2f, h / 2f, max(w, h) * 0.72f,
                intArrayOf(Color.TRANSPARENT, Color.argb((45 * strength).roundToInt(), 0, 0, 0)),
                floatArrayOf(0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = vigGrad }
            outCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vigPaint)
        }

        if (config.skinSoftGlow) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(12, 255, 240, 224)
            }
            outCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)
        }

        return out
    }

    private fun fastBoxBlur(bitmap: Bitmap, radius: Int) {
        val w = bitmap.width
        val h = bitmap.height
        if (radius < 1 || w <= 2 || h <= 2) return

        val src = IntArray(w * h)
        val tmp = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        val div = radius * 2 + 1

        for (y in 0 until h) {
            val rowOff = y * w
            var rSum = 0; var gSum = 0; var bSum = 0
            for (i in -radius..radius) {
                val px = src[rowOff + i.coerceIn(0, w - 1)]
                rSum += (px shr 16) and 0xFF
                gSum += (px shr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until w) {
                tmp[rowOff + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val addPx = src[rowOff + (x + radius + 1).coerceIn(0, w - 1)]
                val remPx = src[rowOff + (x - radius).coerceIn(0, w - 1)]
                rSum += ((addPx shr 16) and 0xFF) - ((remPx shr 16) and 0xFF)
                gSum += ((addPx shr 8) and 0xFF) - ((remPx shr 8) and 0xFF)
                bSum += (addPx and 0xFF) - (remPx and 0xFF)
            }
        }

        for (x in 0 until w) {
            var rSum = 0; var gSum = 0; var bSum = 0
            for (i in -radius..radius) {
                val px = tmp[i.coerceIn(0, h - 1) * w + x]
                rSum += (px shr 16) and 0xFF
                gSum += (px shr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (y in 0 until h) {
                src[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val addPx = tmp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                val remPx = tmp[(y - radius).coerceIn(0, h - 1) * w + x]
                rSum += ((addPx shr 16) and 0xFF) - ((remPx shr 16) and 0xFF)
                gSum += ((addPx shr 8) and 0xFF) - ((remPx shr 8) and 0xFF)
                bSum += (addPx and 0xFF) - (remPx and 0xFF)
            }
        }

        bitmap.setPixels(src, 0, w, 0, 0, w, h)
    }

    private fun decodeOrientedBitmap(file: File, mirrorHorizontally: Boolean): Bitmap? {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val exif = ExifInterface(file.absolutePath)
        val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
        }
        if (mirrorHorizontally) matrix.postScale(-1f, 1f)

        if (matrix.isIdentity) return bitmap
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) bitmap.recycle()
        return transformed
    }

    private fun cropToAspect(source: Bitmap, aspect: AspectRatioMode): Bitmap {
        val targetRatio = aspect.ratio ?: return source
        val srcW = source.width
        val srcH = source.height
        val srcRatio = srcW.toFloat() / srcH.toFloat()
        val effectiveRatio = if (srcW > srcH && targetRatio < 1f) 1f / targetRatio else targetRatio
        if (abs(srcRatio - effectiveRatio) < 0.02f) return source

        val (cropW, cropH) = if (srcRatio > effectiveRatio) {
            (srcH * effectiveRatio).roundToInt() to srcH
        } else {
            srcW to (srcW / effectiveRatio).roundToInt()
        }

        val left = ((srcW - cropW) / 2).coerceAtLeast(0)
        val top = ((srcH - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, left, top, cropW.coerceAtMost(srcW - left), cropH.coerceAtMost(srcH - top))
    }

    private fun applyColorMatrix(
        source: Bitmap,
        preset: FilterPreset,
        adjustments: ColorAdjustments,
        filterIntensity: Float,
        applySelfieTone: Boolean,
        selfieConfig: SelfieConfig
    ): Bitmap {
        val mutable = source.copy(Bitmap.Config.ARGB_8888, true)
        if (FilterMatrix.isIdentity(preset, adjustments, filterIntensity, applySelfieTone, selfieConfig)) return mutable

        val out = Bitmap.createBitmap(mutable.width, mutable.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(
                FilterMatrix.buildColorMatrix(preset, adjustments, filterIntensity, applySelfieTone, selfieConfig)
            )
        }
        canvas.drawBitmap(mutable, 0f, 0f, paint)
        mutable.recycle()
        return out
    }

    private fun applyFrame(source: Bitmap, style: FrameStyle): Bitmap {
        if (style == FrameStyle.NONE) return source
        val minSide = min(source.width, source.height).toFloat()
        return when (style) {
            FrameStyle.NONE -> source
            FrameStyle.THIN_WHITE -> {
                val b = (minSide * 0.032f).roundToInt()
                createFramedBitmap(source, b, b, b, b, Color.WHITE)
            }
            FrameStyle.POLAROID -> {
                val side = (minSide * 0.055f).roundToInt()
                val bottom = (minSide * 0.22f).roundToInt()
                createFramedBitmap(source, side, side, side, bottom, Color.parseColor("#F7F5F0"))
            }
            FrameStyle.CINEMA_BARS -> {
                val out = source.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = Canvas(out)
                val barH = source.height * 0.11f
                val paint = Paint().apply { color = Color.BLACK }
                canvas.drawRect(0f, 0f, source.width.toFloat(), barH, paint)
                canvas.drawRect(0f, source.height - barH, source.width.toFloat(), source.height.toFloat(), paint)
                out
            }
            FrameStyle.DARK_MATTE -> {
                val b = (minSide * 0.05f).roundToInt()
                createFramedBitmap(source, b, b, b, b, Color.parseColor("#111318"))
            }
            FrameStyle.NEON_ACCENT -> {
                val b = (minSide * 0.024f).roundToInt()
                val out = createFramedBitmap(source, b, b, b, b, Color.parseColor("#0A0B0E"))
                val canvas = Canvas(out)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#B8B1A6")
                    this.style = Paint.Style.STROKE
                    strokeWidth = (minSide * 0.008f).coerceAtLeast(3f)
                }
                val half = strokePaint.strokeWidth / 2f + b * 0.35f
                canvas.drawRect(half, half, out.width - half, out.height - half, strokePaint)
                out
            }
        }
    }

    private fun createFramedBitmap(source: Bitmap, l: Int, t: Int, r: Int, b: Int, bg: Int): Bitmap {
        val out = Bitmap.createBitmap(source.width + l + r, source.height + t + b, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(bg)
        canvas.drawBitmap(source, l.toFloat(), t.toFloat(), null)
        return out
    }

    private fun drawWatermarkAndText(bitmap: Bitmap, config: WatermarkConfig, frameStyle: FrameStyle) {
        val lines = buildList {
            if (config.customText.isNotBlank()) add(config.customText.trim())
            if (config.showWatermark && config.watermarkText.isNotBlank()) add(config.watermarkText.trim())
            if (config.showTimestamp) {
                val fmt = runCatching { SimpleDateFormat(config.timestampFormat, Locale.getDefault()) }
                    .getOrElse { SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()) }
                add(fmt.format(Date()))
            }
        }
        if (lines.isEmpty()) return

        val canvas = Canvas(bitmap)
        val minSide = min(bitmap.width, bitmap.height).toFloat()
        val textSizePx = (config.textSizeSp * (minSide / 390f)).coerceAtLeast(18f)
        val padding = minSide * 0.045f
        val lineSpacing = textSizePx * 1.28f

        val baseColor = if (frameStyle == FrameStyle.POLAROID && config.textColorArgb == Color.WHITE) {
            Color.parseColor("#22252A")
        } else {
            config.textColorArgb
        }
        val alpha = (config.textOpacity.coerceIn(0.1f, 1f) * 255).roundToInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
            textSize = textSizePx
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            if (frameStyle != FrameStyle.POLAROID) {
                setShadowLayer(textSizePx * 0.22f, 0f, textSizePx * 0.08f, Color.argb(170, 0, 0, 0))
            }
        }

        val totalHeight = lineSpacing * lines.size
        val bounds = Rect()
        val startY = when (config.position) {
            OverlayPosition.TOP_LEFT, OverlayPosition.TOP_RIGHT -> padding + textSizePx
            OverlayPosition.CENTER -> (bitmap.height - totalHeight) / 2f + textSizePx
            OverlayPosition.BOTTOM_LEFT, OverlayPosition.BOTTOM_RIGHT ->
                bitmap.height - padding - (lines.size - 1) * lineSpacing
        }

        lines.forEachIndexed { index, text ->
            paint.getTextBounds(text, 0, text.length, bounds)
            val x = when (config.position) {
                OverlayPosition.TOP_LEFT, OverlayPosition.BOTTOM_LEFT -> padding
                OverlayPosition.TOP_RIGHT, OverlayPosition.BOTTOM_RIGHT ->
                    bitmap.width - padding - paint.measureText(text)
                OverlayPosition.CENTER -> (bitmap.width - paint.measureText(text)) / 2f
            }
            canvas.drawText(text, x, startY + index * lineSpacing, paint)
        }
    }

    private fun saveBitmapToMediaStore(context: Context, bitmap: Bitmap, exportConfig: ExportConfig, prefix: String): Uri {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val fileName = "${prefix}_${stamp}.${exportConfig.format.extension}"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, exportConfig.format.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, RELATIVE_IMAGE_DIR)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "LensCraft").apply { mkdirs() }
                put(MediaStore.MediaColumns.DATA, File(dir, fileName).absolutePath)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Unable to create MediaStore entry")

        val compressFormat = when (exportConfig.format) {
            ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
            ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }

        val quality = if (exportConfig.format == ExportFormat.PNG) 100 else exportConfig.quality.coerceIn(10, 100)
        resolver.openOutputStream(uri)?.use { out ->
            if (!bitmap.compress(compressFormat, quality, out)) error("Image compression failed")
        } ?: error("Unable to open output stream")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        } ?: 0L
    }
}
