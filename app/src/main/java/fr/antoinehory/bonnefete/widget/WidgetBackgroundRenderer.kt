package fr.antoinehory.bonnefete.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.view.WindowManager
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import fr.antoinehory.bonnefete.R
import fr.antoinehory.bonnefete.model.WidgetFontStyle
import fr.antoinehory.bonnefete.model.WidgetSkinConfig
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Moteur de rendu vectoriel/Canvas procédural partagé entre le widget Glance ([SaintWidget])
 * et l'aperçu en direct dans les Paramètres (`WidgetCustomizationSection`).
 *
 * Remplace l'image raster `widget_background.png` (10,7 Mo) pour garantir :
 * - zéro déformation ni rognage quel que soit le ratio du widget (2x1, 3x1, 4x1, 4x2...),
 * - des fleurs de lys vectorielles parfaitement nettes,
 * - le respect strict du plafond mémoire Bitmap d'Android 17 (API 37).
 */
object WidgetBackgroundRenderer {

    /**
     * Estime le plafond mémoire RemoteViews imposé par `system_server` (`6 * width * height` octets).
     */
    fun calculateWidgetMemoryCapBytes(context: Context): Long {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = context.getSystemService(WindowManager::class.java)?.currentWindowMetrics?.bounds
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return 6L * bounds.width().toLong() * bounds.height().toLong()
            }
        }
        val dm = context.resources.displayMetrics
        return 6L * dm.widthPixels.toLong() * dm.heightPixels.toLong()
    }

    /**
     * Résout la police Android correspondant à [fontStyle].
     */
    fun resolveTypeface(context: Context, fontStyle: WidgetFontStyle): Typeface = when (fontStyle) {
        WidgetFontStyle.MEDIEVAL ->
            ResourcesCompat.getFont(context, R.font.medieval_font) ?: Typeface.SERIF
        WidgetFontStyle.SERIF -> Typeface.SERIF
        WidgetFontStyle.SANS_SERIF -> Typeface.SANS_SERIF
        WidgetFontStyle.CURSIVE -> Typeface.create("cursive", Typeface.NORMAL)
        WidgetFontStyle.MONOSPACE -> Typeface.MONOSPACE
    }

    /**
     * Génère un [Bitmap] de fond exactement au ratio [widthDp] × [heightDp], sous-dimensionné si
     * nécessaire pour respecter `calculateWidgetMemoryCapBytes(context) / distinctImageCount`.
     *
     * Utilise `RGB_565` lorsque le fond est opaque et `ARGB_8888` lorsqu'une transparence est active.
     */
    fun renderBackgroundBitmap(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        config: WidgetSkinConfig,
        distinctImageCount: Int = 4,
        cornerRadiusDp: Float = 16f
    ): Bitmap? {
        return try {
            val density = context.resources.displayMetrics.density
            val safeWidthDp = widthDp.coerceAtLeast(80f)
            val safeHeightDp = heightDp.coerceAtLeast(40f)

            var targetWidthPx = max(1, (safeWidthDp * density).roundToInt())
            var targetHeightPx = max(1, (safeHeightDp * density).roundToInt())

            val bitmapConfig = if (config.isOpaque) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            val bytesPerPixel = if (bitmapConfig == Bitmap.Config.RGB_565) 2L else 4L
            val perImageCapBytes = calculateWidgetMemoryCapBytes(context) / max(1, distinctImageCount)

            val projectedBytes = targetWidthPx.toLong() * targetHeightPx.toLong() * bytesPerPixel
            var scale = 1f
            if (projectedBytes > perImageCapBytes && projectedBytes > 0L) {
                scale = sqrt(perImageCapBytes.toDouble() / projectedBytes.toDouble()).toFloat()
                targetWidthPx = max(1, (targetWidthPx * scale).toInt())
                targetHeightPx = max(1, (targetHeightPx * scale).toInt())
            }

            val bitmap = Bitmap.createBitmap(targetWidthPx, targetHeightPx, bitmapConfig)
            val canvas = Canvas(bitmap)
            drawBackgroundOnCanvas(
                canvas = canvas,
                widthPx = targetWidthPx.toFloat(),
                heightPx = targetHeightPx.toFloat(),
                density = density * scale,
                config = config,
                cornerRadiusPx = cornerRadiusDp * density * scale
            )
            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Dessine le fond complet (dégradé, vignettage, reflets verre givré, semis de fleurs de lys,
     * cadre double filet et fleurons d'angle) directement sur [canvas].
     */
    fun drawBackgroundOnCanvas(
        canvas: Canvas,
        widthPx: Float,
        heightPx: Float,
        density: Float,
        config: WidgetSkinConfig,
        cornerRadiusPx: Float
    ) {
        val alphaInt = (config.backgroundAlpha.coerceIn(0f, 1f) * 255f).roundToInt()
        val rect = RectF(0f, 0f, widthPx, heightPx)
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        }

        val saveCount = canvas.save()
        if (cornerRadiusPx > 0f) {
            canvas.clipPath(clipPath)
        }

        val primaryColor = applyAlpha(config.backgroundColorArgb.toInt(), alphaInt)
        val secondaryColor = applyAlpha(config.backgroundSecondaryColorArgb.toInt(), alphaInt)

        // 1. Dégradé de base subtil
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, heightPx,
                primaryColor,
                secondaryColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, bgPaint)

        // 2. Halo lumineux central (profondeur enluminure ou brillance verre givré)
        val isLightBg = ColorUtils.calculateLuminance(config.backgroundColorArgb.toInt() or -0x1000000) > 0.5
        val centerGlowAlpha = if (!config.isOpaque) 30 else if (isLightBg) 42 else 36
        val glowColor = if (isLightBg) {
            Color.argb(centerGlowAlpha, 255, 250, 236)
        } else {
            Color.argb(centerGlowAlpha, 255, 255, 255)
        }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                widthPx * 0.5f,
                heightPx * 0.42f,
                max(widthPx, heightPx) * 0.65f,
                glowColor,
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glowPaint)

        // 3. Reflet supérieur discret en mode translucide (Verre Givré)
        if (!config.isOpaque) {
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, heightPx * 0.52f,
                    Color.argb(46, 255, 255, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, widthPx, heightPx * 0.52f, sheenPaint)
        }

        // 4. Semis géométrique net de fleurs de lys vectorielles
        if (config.showFleurDeLis) {
            drawFleurDeLisPattern(
                canvas = canvas,
                widthPx = widthPx,
                heightPx = heightPx,
                density = density,
                ornamentColor = config.ornamentColorArgb.toInt(),
                isLightBg = isLightBg
            )
        }

        // 5. Vignettage léger sur les bords (pour les skins opaques uniquement)
        if (config.isOpaque) {
            val vignetteColor = if (isLightBg) {
                Color.argb(55, 92, 66, 30)
            } else {
                Color.argb(95, 0, 0, 0)
            }
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    widthPx * 0.5f,
                    heightPx * 0.5f,
                    max(widthPx, heightPx) * 0.72f,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, vignetteColor),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, vignettePaint)
        }

        // 6. Cadre enluminé double filet + coins ornés
        if (config.showBorder) {
            drawDecorativeBorder(
                canvas = canvas,
                widthPx = widthPx,
                heightPx = heightPx,
                density = density,
                cornerRadiusPx = cornerRadiusPx,
                config = config
            )
        }

        canvas.restoreToCount(saveCount)
    }

    private fun drawFleurDeLisPattern(
        canvas: Canvas,
        widthPx: Float,
        heightPx: Float,
        density: Float,
        ornamentColor: Int,
        isLightBg: Boolean
    ) {
        val motifSize = (min(heightPx * 0.28f, 26f * density)).coerceIn(13f * density, 26f * density)
        val stepX = motifSize * 2.15f
        val stepY = motifSize * 1.55f

        val baseAlpha = if (isLightBg) 42 else 48
        val lilyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = applyAlpha(ornamentColor, baseAlpha)
        }

        val unitPath = buildFleurDeLisUnitPath()
        val motifPath = Path()
        val matrix = android.graphics.Matrix()

        var row = -1
        var y = -stepY * 0.2f
        while (y <= heightPx + stepY) {
            val offsetX = if (row % 2 == 0) 0f else stepX * 0.5f
            var x = offsetX - stepX * 0.2f
            while (x <= widthPx + stepX) {
                matrix.reset()
                matrix.postScale(motifSize, motifSize)
                matrix.postTranslate(x, y)
                motifPath.reset()
                unitPath.transform(matrix, motifPath)
                canvas.drawPath(motifPath, lilyPaint)
                x += stepX
            }
            row++
            y += stepY
        }
    }

    /**
     * Construit le tracé vectoriel normalisé d'une fleur de lys centrée sur `(0, 0)`
     * dans une boîte approximative `[-0.5..0.5, -0.5..0.5]`.
     */
    private fun buildFleurDeLisUnitPath(): Path = Path().apply {
        // Pétale central (fer de lance)
        moveTo(0f, -0.48f)
        cubicTo(0.11f, -0.28f, 0.14f, -0.05f, 0.06f, 0.16f)
        lineTo(-0.06f, 0.16f)
        cubicTo(-0.14f, -0.05f, -0.11f, -0.28f, 0f, -0.48f)
        close()

        // Pétale gauche courbé
        moveTo(-0.06f, 0.14f)
        cubicTo(-0.16f, -0.12f, -0.36f, -0.18f, -0.38f, -0.02f)
        cubicTo(-0.40f, 0.09f, -0.26f, 0.12f, -0.21f, 0.04f)
        cubicTo(-0.20f, 0.10f, -0.24f, 0.16f, -0.06f, 0.18f)
        close()

        // Pétale droit courbé (symétrique)
        moveTo(0.06f, 0.14f)
        cubicTo(0.16f, -0.12f, 0.36f, -0.18f, 0.38f, -0.02f)
        cubicTo(0.40f, 0.09f, 0.26f, 0.12f, 0.21f, 0.04f)
        cubicTo(0.20f, 0.10f, 0.24f, 0.16f, 0.06f, 0.18f)
        close()

        // Bague horizontale centrale
        addRoundRect(
            RectF(-0.19f, 0.13f, 0.19f, 0.21f),
            0.03f,
            0.03f,
            Path.Direction.CW
        )

        // Base centrale inférieure
        moveTo(-0.05f, 0.21f)
        lineTo(0.05f, 0.21f)
        cubicTo(0.07f, 0.34f, 0.04f, 0.42f, 0f, 0.47f)
        cubicTo(-0.04f, 0.42f, -0.07f, 0.34f, -0.05f, 0.21f)
        close()

        // Volute inférieure gauche
        moveTo(-0.06f, 0.21f)
        cubicTo(-0.13f, 0.30f, -0.22f, 0.35f, -0.24f, 0.29f)
        cubicTo(-0.25f, 0.25f, -0.18f, 0.22f, -0.14f, 0.21f)
        close()

        // Volute inférieure droite
        moveTo(0.06f, 0.21f)
        cubicTo(0.13f, 0.30f, 0.22f, 0.35f, 0.24f, 0.29f)
        cubicTo(0.25f, 0.25f, 0.18f, 0.22f, 0.14f, 0.21f)
        close()
    }

    private fun drawDecorativeBorder(
        canvas: Canvas,
        widthPx: Float,
        heightPx: Float,
        density: Float,
        cornerRadiusPx: Float,
        config: WidgetSkinConfig
    ) {
        val rawOrnament = config.ornamentColorArgb.toInt()
        val ornamentAlpha = if (Color.alpha(rawOrnament) < 255) Color.alpha(rawOrnament) else 205

        if (!config.isOpaque && !config.showFleurDeLis) {
            // Bordure fine et moderne pour Verre Givré
            val inset = 1f * density
            val radius = (cornerRadiusPx - inset).coerceAtLeast(0f)
            val glassBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (1.2f * density).coerceAtLeast(1f)
                color = applyAlpha(rawOrnament, min(ornamentAlpha, 120))
            }
            canvas.drawRoundRect(
                RectF(inset, inset, widthPx - inset, heightPx - inset),
                radius,
                radius,
                glassBorderPaint
            )
            return
        }

        // Cadre double filet classique enluminé
        val outerInset = (3.5f * density).coerceAtLeast(2f)
        val innerInset = (7.2f * density).coerceAtLeast(outerInset + 2f)
        val outerRadius = (cornerRadiusPx - outerInset).coerceAtLeast(4f * density)
        val innerRadius = (cornerRadiusPx - innerInset).coerceAtLeast(2f * density)

        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (1.6f * density).coerceAtLeast(1.2f)
            color = applyAlpha(rawOrnament, ornamentAlpha)
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (0.9f * density).coerceAtLeast(0.8f)
            color = applyAlpha(rawOrnament, (ornamentAlpha * 0.65f).roundToInt())
        }

        canvas.drawRoundRect(
            RectF(outerInset, outerInset, widthPx - outerInset, heightPx - outerInset),
            outerRadius,
            outerRadius,
            outerPaint
        )
        canvas.drawRoundRect(
            RectF(innerInset, innerInset, widthPx - innerInset, heightPx - innerInset),
            innerRadius,
            innerRadius,
            innerPaint
        )

        // Petits losanges/fleurons d'angle si le widget est suffisamment haut
        if (heightPx >= 48f * density && (config.showFleurDeLis || config.fontStyle == WidgetFontStyle.MEDIEVAL)) {
            val fleuronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = applyAlpha(rawOrnament, ornamentAlpha)
            }
            val fleuronOffset = innerInset + 5.5f * density
            val r = (2.8f * density).coerceAtLeast(2f)
            val corners = listOf(
                fleuronOffset to fleuronOffset,
                (widthPx - fleuronOffset) to fleuronOffset,
                fleuronOffset to (heightPx - fleuronOffset),
                (widthPx - fleuronOffset) to (heightPx - fleuronOffset)
            )
            val diamond = Path()
            for ((cx, cy) in corners) {
                diamond.reset()
                diamond.moveTo(cx, cy - r)
                diamond.lineTo(cx + r, cy)
                diamond.lineTo(cx, cy + r)
                diamond.lineTo(cx - r, cy)
                diamond.close()
                canvas.drawPath(diamond, fleuronPaint)
            }
        }
    }

    /**
     * Rend un texte ajusté automatiquement aux bornes [maxWidthDp] × [maxHeightDp] avec la police,
     * la couleur et le contour configurés dans [WidgetSkinConfig].
     */
    fun renderFittedTextBitmap(
        context: Context,
        text: String,
        maxWidthDp: Float,
        maxHeightDp: Float,
        preferredFontSizeDp: Float,
        textColorArgb: Long,
        fontStyle: WidgetFontStyle,
        showOutline: Boolean,
        outlineColorArgb: Long = WidgetSkinConfig.suggestContrastOutlineColor(textColorArgb),
        distinctImageCount: Int = 6
    ): Bitmap? {
        if (text.isBlank()) return null
        return try {
            val typeface = resolveTypeface(context, fontStyle)
            val density = context.resources.displayMetrics.density
            val textColor = textColorArgb.toInt() or -0x1000000

            val maxWidthPx = (maxWidthDp * density).coerceAtLeast(40f)
            val maxHeightPx = (maxHeightDp * density).coerceAtLeast(20f)
            var currentFontSizePx = (preferredFontSizeDp * density).coerceAtLeast(16f * density)
            val minFontSizePx = 10f * density

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                textAlign = Paint.Align.CENTER
                isFakeBoldText = fontStyle == WidgetFontStyle.MEDIEVAL || fontStyle == WidgetFontStyle.SANS_SERIF
            }

            while (currentFontSizePx > minFontSizePx) {
                paint.textSize = currentFontSizePx
                val measuredWidth = paint.measureText(text) + 12f * density
                val measuredHeight = (-paint.ascent() + paint.descent()) + 6f * density
                if (measuredWidth <= maxWidthPx && measuredHeight <= maxHeightPx) {
                    break
                }
                currentFontSizePx -= 1.5f * density
            }
            paint.textSize = currentFontSizePx

            val shadowPadding = if (showOutline) (4f * density).roundToInt().coerceAtLeast(4) else (2f * density).roundToInt().coerceAtLeast(2)
            val baseline = -paint.ascent() + shadowPadding
            var width = (paint.measureText(text) + shadowPadding * 2 + 0.5f).toInt().coerceAtLeast(1)
            var height = (baseline + paint.descent() + shadowPadding + 0.5f).toInt().coerceAtLeast(1)

            // Garde-fou plafond mémoire Android 17
            val perImageCapBytes = calculateWidgetMemoryCapBytes(context) / max(1, distinctImageCount)
            val projectedBytes = width.toLong() * height.toLong() * 4L
            var scale = 1f
            if (projectedBytes > perImageCapBytes && projectedBytes > 0L) {
                scale = sqrt(perImageCapBytes.toDouble() / projectedBytes.toDouble()).toFloat()
                width = max(1, (width * scale).toInt())
                height = max(1, (height * scale).toInt())
            }

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            if (scale < 1f) {
                canvas.scale(scale, scale)
            }
            val centerX = (width / scale) / 2f

            if (showOutline) {
                val resolvedOutline = outlineColorArgb.toInt() or -0x1000000
                val isDarkOutline = ColorUtils.calculateLuminance(resolvedOutline) < 0.45
                val outlineColor = applyAlpha(resolvedOutline, 235)
                val shadowColor = if (isDarkOutline) Color.argb(230, 0, 0, 0) else Color.argb(95, 60, 42, 20)

                val outlinePaint = Paint(paint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (1.9f * density).coerceAtLeast(1.6f)
                    strokeJoin = Paint.Join.ROUND
                    color = outlineColor
                    setShadowLayer(3.2f * density, 0f, 1.5f * density, shadowColor)
                }
                canvas.drawText(text, centerX, baseline, outlinePaint)
            }

            paint.style = Paint.Style.FILL
            paint.color = textColor
            canvas.drawText(text, centerX, baseline, paint)

            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyAlpha(colorArgb: Int, alpha: Int): Int {
        val clamped = alpha.coerceIn(0, 255)
        return Color.argb(clamped, Color.red(colorArgb), Color.green(colorArgb), Color.blue(colorArgb))
    }
}
