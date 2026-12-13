package fr.antoinehory.bonnefete.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSkinConfigTest {

    @Test
    fun `default skin is royal illumination opaque with medieval font and ornaments`() {
        val config = WidgetSkinConfig.DEFAULT

        assertEquals(WidgetPresetSkin.ROYAL_ILLUMINATION, config.preset)
        assertEquals(WidgetFontStyle.MEDIEVAL, config.fontStyle)
        assertTrue(config.isOpaque)
        assertTrue(config.showFleurDeLis)
        assertTrue(config.showBorder)
        assertTrue(config.showTextOutline)
    }

    @Test
    fun `frosted glass preset is translucent with sans serif font and no fleur de lis`() {
        val config = WidgetSkinConfig.fromPreset(WidgetPresetSkin.FROSTED_GLASS)

        assertEquals(WidgetPresetSkin.FROSTED_GLASS, config.preset)
        assertEquals(WidgetFontStyle.SANS_SERIF, config.fontStyle)
        assertFalse(config.isOpaque)
        assertEquals(0.65f, config.backgroundAlpha, 0.001f)
        assertFalse(config.showFleurDeLis)
        assertTrue(config.showBorder)
    }

    @Test
    fun `selectable presets contain all six built in themes excluding custom`() {
        val presets = WidgetPresetSkin.SELECTABLE_PRESETS

        assertEquals(6, presets.size)
        assertFalse(presets.contains(WidgetPresetSkin.CUSTOM))
        assertTrue(presets.contains(WidgetPresetSkin.ROYAL_ILLUMINATION))
        assertTrue(presets.contains(WidgetPresetSkin.ABBEY_PARCHMENT))
        assertTrue(presets.contains(WidgetPresetSkin.IMPERIAL_CRIMSON))
        assertTrue(presets.contains(WidgetPresetSkin.CELTIC_EMERALD))
        assertTrue(presets.contains(WidgetPresetSkin.MINIMAL_MODERN))
        assertTrue(presets.contains(WidgetPresetSkin.FROSTED_GLASS))
    }

    @Test
    fun `fromId falls back safely to defaults on unknown values`() {
        assertEquals(WidgetPresetSkin.ROYAL_ILLUMINATION, WidgetPresetSkin.fromId("unknown_id"))
        assertEquals(WidgetPresetSkin.ROYAL_ILLUMINATION, WidgetPresetSkin.fromId(null))
        assertEquals(WidgetFontStyle.MEDIEVAL, WidgetFontStyle.fromId("unknown_font"))
        assertEquals(WidgetFontStyle.MEDIEVAL, WidgetFontStyle.fromId(null))
    }

    @Test
    fun `modifying any visual property switches preset to custom`() {
        val base = WidgetSkinConfig.fromPreset(WidgetPresetSkin.ROYAL_ILLUMINATION)

        assertEquals(WidgetPresetSkin.CUSTOM, base.withFontStyle(WidgetFontStyle.CURSIVE).preset)
        assertEquals(WidgetPresetSkin.CUSTOM, base.withBackgroundColor(0xFF224466L).preset)
        assertEquals(WidgetPresetSkin.CUSTOM, base.withBackgroundAlpha(0.75f).preset)
        assertEquals(WidgetPresetSkin.CUSTOM, base.withTitleColor(0xFFFFFFFFL).preset)
        assertEquals(WidgetPresetSkin.CUSTOM, base.withNameColor(0xFFCCCCCCL).preset)
        assertEquals(WidgetPresetSkin.CUSTOM, base.withShowFleurDeLis(false).preset)
        assertEquals(WidgetPresetSkin.CUSTOM, base.withShowBorder(false).preset)
        assertEquals(WidgetPresetSkin.CUSTOM, base.withShowTextOutline(false).preset)
    }

    @Test
    fun `setting identical property keeps original preset intact`() {
        val base = WidgetSkinConfig.fromPreset(WidgetPresetSkin.ABBEY_PARCHMENT)

        assertEquals(WidgetPresetSkin.ABBEY_PARCHMENT, base.withFontStyle(base.fontStyle).preset)
        assertEquals(WidgetPresetSkin.ABBEY_PARCHMENT, base.withShowBorder(base.showBorder).preset)
        assertEquals(WidgetPresetSkin.ABBEY_PARCHMENT, base.withBackgroundAlpha(base.backgroundAlpha).preset)
    }

    @Test
    fun `background alpha is clamped to unit interval`() {
        val base = WidgetSkinConfig.DEFAULT

        assertEquals(1.0f, base.withBackgroundAlpha(1.8f).backgroundAlpha, 0.0001f)
        assertEquals(0.0f, base.withBackgroundAlpha(-0.4f).backgroundAlpha, 0.0001f)
    }

    @Test
    fun `withBackgroundColor enforces opaque rgb and derives secondary gradient color`() {
        val updated = WidgetSkinConfig.DEFAULT.withBackgroundColor(0x00336699L)

        assertEquals(0xFF336699L, updated.backgroundColorArgb)
        assertEquals(0xFF000000L, updated.backgroundSecondaryColorArgb and 0xFF000000L)
        assertNotEquals(updated.backgroundColorArgb, updated.backgroundSecondaryColorArgb)
    }

    @Test
    fun `compact signature changes when any setting changes`() {
        val base = WidgetSkinConfig.DEFAULT
        val baseSig = base.toCompactSignature()

        assertNotEquals(baseSig, base.withFontStyle(WidgetFontStyle.SERIF).toCompactSignature())
        assertNotEquals(baseSig, base.withBackgroundAlpha(0.7f).toCompactSignature())
        assertNotEquals(baseSig, base.withTextOutlineColor(0xFFFFFFFFL).toCompactSignature())
        assertNotEquals(baseSig, base.withOrnamentColor(0xFF9B111EL).toCompactSignature())
        assertNotEquals(baseSig, base.withShowFleurDeLis(false).toCompactSignature())
        assertNotEquals(baseSig, base.withShowBorder(false).toCompactSignature())
        assertNotEquals(baseSig, base.withShowTextOutline(false).toCompactSignature())
    }

    @Test
    fun `antique gold title gets high contrast dark outline instead of light cream`() {
        val royal = WidgetSkinConfig.fromPreset(WidgetPresetSkin.ROYAL_ILLUMINATION)
        assertEquals(0xFF000000L, royal.textOutlineColorArgb)
        assertEquals(0xFF000000L, WidgetSkinConfig.suggestContrastOutlineColor(0xFFD4AF37L))
        assertEquals(0xFFFFFDF7L, WidgetSkinConfig.suggestContrastOutlineColor(0xFF2C1E12L))
    }

    @Test
    fun `choosing a text outline color forces outline enabled and switches to custom`() {
        val parchment = WidgetSkinConfig.fromPreset(WidgetPresetSkin.ABBEY_PARCHMENT)
        assertFalse(parchment.showTextOutline)

        val updated = parchment.withTextOutlineColor(0xFF000000L)
        assertEquals(WidgetPresetSkin.CUSTOM, updated.preset)
        assertEquals(0xFF000000L, updated.textOutlineColorArgb)
        assertTrue(updated.showTextOutline)
    }

    @Test
    fun `choosing title color does not overwrite frame ornament color`() {
        val base = WidgetSkinConfig.DEFAULT
        val updated = base.withTitleColor(0xFFFFFFFFL)

        assertEquals(0xFFFFFFFFL, updated.titleColorArgb)
        assertEquals(base.ornamentColorArgb, updated.ornamentColorArgb)
        assertEquals(WidgetPresetSkin.CUSTOM, updated.preset)
    }
}
