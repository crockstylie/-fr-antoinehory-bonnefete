package fr.antoinehory.bonnefete.model

import kotlin.math.roundToInt

/**
 * Thèmes prédéterminés disponibles pour le widget d'écran d'accueil.
 */
enum class WidgetPresetSkin(val id: String) {
    ROYAL_ILLUMINATION("royal_illumination"),
    ABBEY_PARCHMENT("abbey_parchment"),
    IMPERIAL_CRIMSON("imperial_crimson"),
    CELTIC_EMERALD("celtic_emerald"),
    MINIMAL_MODERN("minimal_modern"),
    FROSTED_GLASS("frosted_glass"),
    CUSTOM("custom");

    companion object {
        /** Presets sélectionnables directement dans le carrousel (hors [CUSTOM]). */
        val SELECTABLE_PRESETS: List<WidgetPresetSkin> = listOf(
            ROYAL_ILLUMINATION,
            ABBEY_PARCHMENT,
            IMPERIAL_CRIMSON,
            CELTIC_EMERALD,
            MINIMAL_MODERN,
            FROSTED_GLASS
        )

        fun fromId(id: String?): WidgetPresetSkin =
            entries.firstOrNull { it.id == id } ?: ROYAL_ILLUMINATION
    }
}

/**
 * Polices prises en charge par le moteur de rendu texte du widget (sans import de fichier externe).
 */
enum class WidgetFontStyle(val id: String) {
    MEDIEVAL("medieval"),
    SERIF("serif"),
    SANS_SERIF("sans_serif"),
    CURSIVE("cursive"),
    MONOSPACE("monospace");

    companion object {
        fun fromId(id: String?): WidgetFontStyle =
            entries.firstOrNull { it.id == id } ?: MEDIEVAL
    }
}

/**
 * Configuration complète et immuable de l'apparence du widget **Bonne Fête**.
 * Pure classe Kotlin (sans dépendance Android) afin de faciliter les tests unitaires JVM.
 */
data class WidgetSkinConfig(
    val preset: WidgetPresetSkin = WidgetPresetSkin.ROYAL_ILLUMINATION,
    val fontStyle: WidgetFontStyle = WidgetFontStyle.MEDIEVAL,
    val backgroundColorArgb: Long = 0xFF162C4CL,
    val backgroundSecondaryColorArgb: Long = 0xFF0B182BL,
    val backgroundAlpha: Float = 1.0f,
    val titleColorArgb: Long = 0xFFD4AF37L,
    val nameColorArgb: Long = 0xFFFFF4C2L,
    val textOutlineColorArgb: Long = 0xFF000000L,
    val ornamentColorArgb: Long = 0xFFD4AF37L,
    val showFleurDeLis: Boolean = true,
    val showBorder: Boolean = true,
    val showTextOutline: Boolean = true
) {
    val isOpaque: Boolean
        get() = backgroundAlpha >= 0.999f

    fun withFontStyle(newFontStyle: WidgetFontStyle): WidgetSkinConfig =
        if (newFontStyle == fontStyle) this
        else copy(preset = WidgetPresetSkin.CUSTOM, fontStyle = newFontStyle)

    fun withBackgroundColor(argb: Long): WidgetSkinConfig {
        val opaque = argb or 0xFF000000L
        return if (opaque == backgroundColorArgb) this
        else copy(
            preset = WidgetPresetSkin.CUSTOM,
            backgroundColorArgb = opaque,
            backgroundSecondaryColorArgb = deriveSecondaryColor(opaque),
            ornamentColorArgb = if (preset == WidgetPresetSkin.FROSTED_GLASS) titleColorArgb else ornamentColorArgb
        )
    }

    fun withBackgroundAlpha(alpha: Float): WidgetSkinConfig {
        val clamped = alpha.coerceIn(0f, 1f)
        return if (clamped == backgroundAlpha) this
        else copy(preset = WidgetPresetSkin.CUSTOM, backgroundAlpha = clamped)
    }

    fun withTitleColor(argb: Long): WidgetSkinConfig {
        val opaque = argb or 0xFF000000L
        return if (opaque == titleColorArgb) this
        else copy(
            preset = WidgetPresetSkin.CUSTOM,
            titleColorArgb = opaque
        )
    }

    fun withNameColor(argb: Long): WidgetSkinConfig {
        val opaque = argb or 0xFF000000L
        return if (opaque == nameColorArgb) this
        else copy(preset = WidgetPresetSkin.CUSTOM, nameColorArgb = opaque)
    }

    fun withTextOutlineColor(argb: Long): WidgetSkinConfig {
        val opaque = argb or 0xFF000000L
        return if (opaque == textOutlineColorArgb && showTextOutline) this
        else copy(
            preset = WidgetPresetSkin.CUSTOM,
            textOutlineColorArgb = opaque,
            showTextOutline = true
        )
    }

    fun withOrnamentColor(argb: Long): WidgetSkinConfig {
        val opaque = argb or 0xFF000000L
        return if (opaque == ornamentColorArgb) this
        else copy(preset = WidgetPresetSkin.CUSTOM, ornamentColorArgb = opaque)
    }

    fun withShowFleurDeLis(show: Boolean): WidgetSkinConfig =
        if (show == showFleurDeLis) this
        else copy(preset = WidgetPresetSkin.CUSTOM, showFleurDeLis = show)

    fun withShowBorder(show: Boolean): WidgetSkinConfig =
        if (show == showBorder) this
        else copy(preset = WidgetPresetSkin.CUSTOM, showBorder = show)

    fun withShowTextOutline(show: Boolean): WidgetSkinConfig =
        if (show == showTextOutline) this
        else copy(preset = WidgetPresetSkin.CUSTOM, showTextOutline = show)

    /**
     * Empreinte compacte utilisée dans Glance State pour invalider le cache de rendu dès qu'un réglage change.
     */
    fun toCompactSignature(): String = buildString {
        append(preset.id).append('|')
        append(fontStyle.id).append('|')
        append(backgroundColorArgb.toString(16)).append('|')
        append(backgroundSecondaryColorArgb.toString(16)).append('|')
        append((backgroundAlpha * 100f).roundToInt()).append('|')
        append(titleColorArgb.toString(16)).append('|')
        append(nameColorArgb.toString(16)).append('|')
        append(textOutlineColorArgb.toString(16)).append('|')
        append(ornamentColorArgb.toString(16)).append('|')
        append(if (showFleurDeLis) '1' else '0')
        append(if (showBorder) '1' else '0')
        append(if (showTextOutline) '1' else '0')
    }

    companion object {
        val DEFAULT: WidgetSkinConfig = fromPreset(WidgetPresetSkin.ROYAL_ILLUMINATION)

        fun fromPreset(preset: WidgetPresetSkin): WidgetSkinConfig = when (preset) {
            WidgetPresetSkin.ROYAL_ILLUMINATION -> WidgetSkinConfig(
                preset = WidgetPresetSkin.ROYAL_ILLUMINATION,
                fontStyle = WidgetFontStyle.MEDIEVAL,
                backgroundColorArgb = 0xFF162C4CL,
                backgroundSecondaryColorArgb = 0xFF0B182BL,
                backgroundAlpha = 1.0f,
                titleColorArgb = 0xFFD4AF37L,
                nameColorArgb = 0xFFFFF4C2L,
                textOutlineColorArgb = 0xFF000000L,
                ornamentColorArgb = 0xFFD4AF37L,
                showFleurDeLis = true,
                showBorder = true,
                showTextOutline = true
            )

            WidgetPresetSkin.ABBEY_PARCHMENT -> WidgetSkinConfig(
                preset = WidgetPresetSkin.ABBEY_PARCHMENT,
                fontStyle = WidgetFontStyle.MEDIEVAL,
                backgroundColorArgb = 0xFFF4EAD5L,
                backgroundSecondaryColorArgb = 0xFFE2D0ADL,
                backgroundAlpha = 1.0f,
                titleColorArgb = 0xFF9B111EL,
                nameColorArgb = 0xFF2C1E12L,
                textOutlineColorArgb = 0xFFFFFDF7L,
                ornamentColorArgb = 0xFF8C6B2FL,
                showFleurDeLis = true,
                showBorder = true,
                showTextOutline = false
            )

            WidgetPresetSkin.IMPERIAL_CRIMSON -> WidgetSkinConfig(
                preset = WidgetPresetSkin.IMPERIAL_CRIMSON,
                fontStyle = WidgetFontStyle.MEDIEVAL,
                backgroundColorArgb = 0xFF4A0E17L,
                backgroundSecondaryColorArgb = 0xFF26050BL,
                backgroundAlpha = 1.0f,
                titleColorArgb = 0xFFD4AF37L,
                nameColorArgb = 0xFFFBE7A1L,
                textOutlineColorArgb = 0xFF000000L,
                ornamentColorArgb = 0xFFD4AF37L,
                showFleurDeLis = true,
                showBorder = true,
                showTextOutline = true
            )

            WidgetPresetSkin.CELTIC_EMERALD -> WidgetSkinConfig(
                preset = WidgetPresetSkin.CELTIC_EMERALD,
                fontStyle = WidgetFontStyle.MEDIEVAL,
                backgroundColorArgb = 0xFF0F2E22L,
                backgroundSecondaryColorArgb = 0xFF071A13L,
                backgroundAlpha = 1.0f,
                titleColorArgb = 0xFFD4AF37L,
                nameColorArgb = 0xFFF5E6C4L,
                textOutlineColorArgb = 0xFF000000L,
                ornamentColorArgb = 0xFFD4AF37L,
                showFleurDeLis = true,
                showBorder = true,
                showTextOutline = true
            )

            WidgetPresetSkin.MINIMAL_MODERN -> WidgetSkinConfig(
                preset = WidgetPresetSkin.MINIMAL_MODERN,
                fontStyle = WidgetFontStyle.SANS_SERIF,
                backgroundColorArgb = 0xFF1E2430L,
                backgroundSecondaryColorArgb = 0xFF141821L,
                backgroundAlpha = 1.0f,
                titleColorArgb = 0xFFA9B7D0L,
                nameColorArgb = 0xFFFFFFFFL,
                textOutlineColorArgb = 0xFF000000L,
                ornamentColorArgb = 0xFF6B7C99L,
                showFleurDeLis = false,
                showBorder = false,
                showTextOutline = false
            )

            WidgetPresetSkin.FROSTED_GLASS -> WidgetSkinConfig(
                preset = WidgetPresetSkin.FROSTED_GLASS,
                fontStyle = WidgetFontStyle.SANS_SERIF,
                backgroundColorArgb = 0xFF111827L,
                backgroundSecondaryColorArgb = 0xFF1F2937L,
                backgroundAlpha = 0.65f,
                titleColorArgb = 0xFFE5E7EBL,
                nameColorArgb = 0xFFFFFFFFL,
                textOutlineColorArgb = 0xFF000000L,
                ornamentColorArgb = 0x80FFFFFFL,
                showFleurDeLis = false,
                showBorder = true,
                showTextOutline = false
            )

            WidgetPresetSkin.CUSTOM -> WidgetSkinConfig(preset = WidgetPresetSkin.CUSTOM)
        }

        /**
         * Calcule automatiquement une teinte secondaire légèrement plus sombre pour le dégradé de fond.
         */
        fun deriveSecondaryColor(argb: Long): Long {
            val r = ((argb shr 16) and 0xFFL).toFloat()
            val g = ((argb shr 8) and 0xFFL).toFloat()
            val b = (argb and 0xFFL).toFloat()
            val luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            val factor = if (luminance > 0.6f) 0.88f else 0.58f
            val nr = (r * factor).roundToInt().coerceIn(0, 255)
            val ng = (g * factor).roundToInt().coerceIn(0, 255)
            val nb = (b * factor).roundToInt().coerceIn(0, 255)
            return 0xFF000000L or (nr.toLong() shl 16) or (ng.toLong() shl 8) or nb.toLong()
        }

        /**
         * Retourne la couleur de contour offrant le meilleur contraste par rapport au texte
         * (noir profond pour les textes clairs/dorés, ivoire pour les textes très sombres).
         */
        fun suggestContrastOutlineColor(textColorArgb: Long): Long {
            val r = ((textColorArgb shr 16) and 0xFFL).toDouble() / 255.0
            val g = ((textColorArgb shr 8) and 0xFFL).toDouble() / 255.0
            val b = (textColorArgb and 0xFFL).toDouble() / 255.0
            val relLum = 0.2126 * linearize(r) + 0.7152 * linearize(g) + 0.0722 * linearize(b)
            return if (relLum >= 0.25) 0xFF000000L else 0xFFFFFDF7L
        }

        private fun linearize(channel: Double): Double =
            if (channel <= 0.03928) channel / 12.92
            else Math.pow((channel + 0.055) / 1.055, 2.4)
    }
}
