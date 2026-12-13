package fr.antoinehory.bonnefete.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.antoinehory.bonnefete.R
import fr.antoinehory.bonnefete.model.WidgetFontStyle
import fr.antoinehory.bonnefete.model.WidgetPresetSkin
import fr.antoinehory.bonnefete.model.WidgetSkinConfig
import fr.antoinehory.bonnefete.ui.theme.BonneFeteTheme
import fr.antoinehory.bonnefete.widget.WidgetBackgroundRenderer
import java.util.Locale
import kotlin.math.roundToInt

private enum class ColorTarget {
    BACKGROUND,
    TITLE,
    NAME,
    TEXT_OUTLINE,
    ORNAMENT
}

private val BACKGROUND_PALETTE: List<Long> = listOf(
    0xFF162C4CL, // Bleu Enluminure
    0xFF0B182BL, // Bleu Nuit
    0xFF4A0E17L, // Pourpre Impérial
    0xFF0F2E22L, // Émeraude
    0xFF2D1E3EL, // Prune Royale
    0xFF1E2430L, // Anthracite Moderne
    0xFF111827L, // Ardoise Sombre
    0xFF3E2723L, // Brun Abbaye
    0xFFF4EAD5L, // Parchemin
    0xFFEADCC2L, // Vélin Ancien
    0xFFE8EEF5L, // Brume Claire
    0xFFFFFFFFL  // Blanc Pur
)

private val TEXT_PALETTE: List<Long> = listOf(
    0xFFD4AF37L, // Or Vieilli
    0xFFFFF4C2L, // Or Clair
    0xFFFBE7A1L, // Or Lumineux
    0xFFFFFFFFL, // Blanc Pur
    0xFFF0E6D2L, // Parchemin
    0xFFE5E7EBL, // Argent Doux
    0xFFA9B7D0L, // Bleu Glacier
    0xFF9B111EL, // Rouge Rubis
    0xFF7B1E26L, // Grenat
    0xFF162C4CL, // Bleu Royal
    0xFF2C1E12L, // Encre Sépia
    0xFF111827L  // Noir Encre
)

@Composable
fun WidgetCustomizationSection(
    saintName: String,
    skinConfig: WidgetSkinConfig,
    onSelectPreset: (WidgetPresetSkin) -> Unit,
    onFontStyleChange: (WidgetFontStyle) -> Unit,
    onBackgroundColorChange: (Long) -> Unit,
    onBackgroundAlphaChange: (Float) -> Unit,
    onTitleColorChange: (Long) -> Unit,
    onNameColorChange: (Long) -> Unit,
    onTextOutlineColorChange: (Long) -> Unit,
    onOrnamentColorChange: (Long) -> Unit,
    onShowFleurDeLisChange: (Boolean) -> Unit,
    onShowBorderChange: (Boolean) -> Unit,
    onShowTextOutlineChange: (Boolean) -> Unit,
    onResetSkin: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeColorTarget by remember { mutableStateOf<ColorTarget?>(null) }
    var sliderAlpha by remember(skinConfig.backgroundAlpha) { mutableFloatStateOf(skinConfig.backgroundAlpha) }

    // Aperçu mis à jour en temps réel (60fps) pendant le glissement du curseur d'opacité.
    val previewConfig = remember(skinConfig, sliderAlpha) {
        if (sliderAlpha == skinConfig.backgroundAlpha) skinConfig
        else skinConfig.copy(backgroundAlpha = sliderAlpha)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // En-tête + badge du thème actif
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.widget_settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = stringResource(skinConfig.preset.labelRes()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Aperçu en direct
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.widget_preview_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )
                WidgetLivePreview(
                    saintName = saintName,
                    skinConfig = previewConfig,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.widget_auto_sync_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))

            // 1. Thèmes prédéfinis (6 skins)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.widget_presets_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(
                        items = WidgetPresetSkin.SELECTABLE_PRESETS,
                        key = { it.id }
                    ) { preset ->
                        PresetSkinChip(
                            preset = preset,
                            selected = skinConfig.preset == preset,
                            onClick = { onSelectPreset(preset) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))

            // 2. Sélecteur de polices (5 familles)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.widget_font_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(
                        items = WidgetFontStyle.entries,
                        key = { it.id }
                    ) { fontStyle ->
                        FontStyleChip(
                            fontStyle = fontStyle,
                            selected = skinConfig.fontStyle == fontStyle,
                            onClick = { onFontStyleChange(fontStyle) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))

            // 3. Couleurs libres (Fond, Titre, Prénom)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.widget_colors_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ColorSelectorRow(
                    label = stringResource(R.string.widget_color_background),
                    colorArgb = skinConfig.backgroundColorArgb,
                    onClick = { activeColorTarget = ColorTarget.BACKGROUND }
                )
                ColorSelectorRow(
                    label = stringResource(R.string.widget_color_title),
                    colorArgb = skinConfig.titleColorArgb,
                    onClick = { activeColorTarget = ColorTarget.TITLE }
                )
                ColorSelectorRow(
                    label = stringResource(R.string.widget_color_name),
                    colorArgb = skinConfig.nameColorArgb,
                    onClick = { activeColorTarget = ColorTarget.NAME }
                )
                ColorSelectorRow(
                    label = stringResource(R.string.widget_color_text_outline),
                    colorArgb = skinConfig.textOutlineColorArgb,
                    onClick = { activeColorTarget = ColorTarget.TEXT_OUTLINE }
                )
                ColorSelectorRow(
                    label = stringResource(R.string.widget_color_ornament),
                    colorArgb = skinConfig.ornamentColorArgb,
                    onClick = { activeColorTarget = ColorTarget.ORNAMENT }
                )
            }

            // 4. Opacité du fond
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.widget_opacity_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.widget_opacity_value, (sliderAlpha * 100f).roundToInt()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = sliderAlpha,
                    onValueChange = { sliderAlpha = it },
                    onValueChangeFinished = { onBackgroundAlphaChange(sliderAlpha) },
                    valueRange = 0.2f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))

            // 5. Ornements et lisibilité
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.widget_ornaments_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OrnamentSwitchRow(
                    label = stringResource(R.string.widget_show_fleur_de_lis),
                    checked = skinConfig.showFleurDeLis,
                    onCheckedChange = onShowFleurDeLisChange
                )
                OrnamentSwitchRow(
                    label = stringResource(R.string.widget_show_border),
                    checked = skinConfig.showBorder,
                    onCheckedChange = onShowBorderChange
                )
                OrnamentSwitchRow(
                    label = stringResource(R.string.widget_show_text_outline),
                    checked = skinConfig.showTextOutline,
                    onCheckedChange = onShowTextOutlineChange
                )
            }

            // Bouton réinitialiser
            OutlinedButton(
                onClick = onResetSkin,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.widget_reset_button))
            }
        }
    }

    activeColorTarget?.let { target ->
        val (titleRes, initialArgb, palette) = when (target) {
            ColorTarget.BACKGROUND -> Triple(
                R.string.widget_color_background,
                skinConfig.backgroundColorArgb,
                BACKGROUND_PALETTE
            )
            ColorTarget.TITLE -> Triple(
                R.string.widget_color_title,
                skinConfig.titleColorArgb,
                TEXT_PALETTE
            )
            ColorTarget.NAME -> Triple(
                R.string.widget_color_name,
                skinConfig.nameColorArgb,
                TEXT_PALETTE
            )
            ColorTarget.TEXT_OUTLINE -> Triple(
                R.string.widget_color_text_outline,
                skinConfig.textOutlineColorArgb,
                TEXT_PALETTE
            )
            ColorTarget.ORNAMENT -> Triple(
                R.string.widget_color_ornament,
                skinConfig.ornamentColorArgb,
                TEXT_PALETTE
            )
        }
        WidgetColorPickerDialog(
            targetLabel = stringResource(titleRes),
            initialColorArgb = initialArgb,
            quickPalette = palette,
            onDismiss = { activeColorTarget = null },
            onConfirm = { chosenArgb ->
                when (target) {
                    ColorTarget.BACKGROUND -> onBackgroundColorChange(chosenArgb)
                    ColorTarget.TITLE -> onTitleColorChange(chosenArgb)
                    ColorTarget.NAME -> onNameColorChange(chosenArgb)
                    ColorTarget.TEXT_OUTLINE -> onTextOutlineColorChange(chosenArgb)
                    ColorTarget.ORNAMENT -> onOrnamentColorChange(chosenArgb)
                }
                activeColorTarget = null
            }
        )
    }
}

/**
 * Aperçu fidèle du widget réutilisant exactement [WidgetBackgroundRenderer] sur un fond simulé
 * d'écran d'accueil afin de visualiser aussi l'effet de transparence (Verre Givré).
 */
@Composable
fun WidgetLivePreview(
    saintName: String,
    skinConfig: WidgetSkinConfig,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val titleText = stringResource(R.string.bonne_fete)
    val previewDescription = stringResource(R.string.widget_preview_content_desc, saintName.trim())

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2B4162),
                        Color(0xFF1A293E),
                        Color(0xFF3E3556)
                    )
                )
            )
            .padding(horizontal = 14.dp, vertical = 18.dp)
            .semantics { contentDescription = previewDescription },
        contentAlignment = Alignment.Center
    ) {
        // Motif léger en arrière-plan du wallpaper simulé pour rendre la transparence perceptible
        Canvas(modifier = Modifier.matchParentSize()) {
            val dotRadius = 2.dp.toPx()
            val spacing = 18.dp.toPx()
            var y = spacing * 0.5f
            while (y < size.height) {
                var x = spacing * 0.5f
                while (x < size.width) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                    x += spacing
                }
                y += spacing
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
            contentAlignment = Alignment.Center
        ) {
            val widthDp = maxWidth.value.coerceAtLeast(140f)
            val heightDp = maxHeight.value.coerceAtLeast(72f)
            val horizontalPaddingDp = if (skinConfig.showBorder) 14f else 10f
            val verticalPaddingDp = if (skinConfig.showBorder) 9f else 6f
            val innerWidthDp = (widthDp - horizontalPaddingDp * 2f).coerceAtLeast(60f)
            val innerHeightDp = (heightDp - verticalPaddingDp * 2f).coerceAtLeast(32f)
            val trimmedName = saintName.trim().ifBlank { stringResource(R.string.unknown) }

            // Rendu vectoriel du fond directement sur le Canvas natif (zéro allocation lors du drag opacité)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cornerRadiusPx = with(density) { 16.dp.toPx() }
                drawIntoCanvas { canvas ->
                    WidgetBackgroundRenderer.drawBackgroundOnCanvas(
                        canvas = canvas.nativeCanvas,
                        widthPx = size.width,
                        heightPx = size.height,
                        density = density.density,
                        config = skinConfig,
                        cornerRadiusPx = cornerRadiusPx
                    )
                }
            }

            // Textes rendus avec le même moteur bitmap que SaintWidget (fidélité 1:1)
            val titleBitmap = remember(
                titleText,
                innerWidthDp,
                innerHeightDp,
                skinConfig.titleColorArgb,
                skinConfig.fontStyle,
                skinConfig.showTextOutline,
                skinConfig.textOutlineColorArgb
            ) {
                WidgetBackgroundRenderer.renderFittedTextBitmap(
                    context = context,
                    text = titleText,
                    maxWidthDp = innerWidthDp,
                    maxHeightDp = innerHeightDp * 0.38f,
                    preferredFontSizeDp = innerHeightDp * 0.30f,
                    textColorArgb = skinConfig.titleColorArgb,
                    fontStyle = skinConfig.fontStyle,
                    showOutline = skinConfig.showTextOutline,
                    outlineColorArgb = skinConfig.textOutlineColorArgb,
                    distinctImageCount = 2
                )
            }

            val nameBitmap = remember(
                trimmedName,
                innerWidthDp,
                innerHeightDp,
                skinConfig.nameColorArgb,
                skinConfig.fontStyle,
                skinConfig.showTextOutline,
                skinConfig.textOutlineColorArgb
            ) {
                WidgetBackgroundRenderer.renderFittedTextBitmap(
                    context = context,
                    text = trimmedName,
                    maxWidthDp = innerWidthDp,
                    maxHeightDp = innerHeightDp * 0.56f,
                    preferredFontSizeDp = innerHeightDp * 0.48f,
                    textColorArgb = skinConfig.nameColorArgb,
                    fontStyle = skinConfig.fontStyle,
                    showOutline = skinConfig.showTextOutline,
                    outlineColorArgb = skinConfig.textOutlineColorArgb,
                    distinctImageCount = 2
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPaddingDp.dp, vertical = verticalPaddingDp.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (titleBitmap != null) {
                    Image(
                        bitmap = titleBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                if (nameBitmap != null) {
                    Image(
                        bitmap = nameBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetSkinChip(
    preset: WidgetPresetSkin,
    selected: Boolean,
    onClick: () -> Unit
) {
    val presetConfig = remember(preset) { WidgetSkinConfig.fromPreset(preset) }
    val density = LocalDensity.current
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    }

    val presetLabel = stringResource(preset.labelRes())

    Column(
        modifier = Modifier
            .width(108.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = presetLabel
                role = Role.RadioButton
                this.selected = selected
            }
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            // Petit fond damier discret sous les vignettes translucides
            if (!presetConfig.isOpaque) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = 8.dp.toPx()
                    var row = 0
                    var y = 0f
                    while (y < size.height) {
                        var col = 0
                        var x = 0f
                        while (x < size.width) {
                            drawRect(
                                color = if ((row + col) % 2 == 0) Color(0xFF3E4C59) else Color(0xFF28333E),
                                topLeft = Offset(x, y),
                                size = Size(cell, cell)
                            )
                            x += cell
                            col++
                        }
                        y += cell
                        row++
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cornerRadiusPx = with(density) { 12.dp.toPx() }
                drawIntoCanvas { canvas ->
                    WidgetBackgroundRenderer.drawBackgroundOnCanvas(
                        canvas = canvas.nativeCanvas,
                        widthPx = size.width,
                        heightPx = size.height,
                        density = density.density * 0.72f,
                        config = presetConfig,
                        cornerRadiusPx = cornerRadiusPx
                    )
                }
            }

            Text(
                text = "Aa",
                fontFamily = presetConfig.fontStyle.toComposeFontFamily(),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color(presetConfig.nameColorArgb.toInt() or -0x1000000),
                modifier = Modifier.clearAndSetSemantics {}
            )

            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Text(
            text = stringResource(preset.labelRes()),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FontStyleChip(
    fontStyle: WidgetFontStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
    } else {
        MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    }

    val fontLabel = stringResource(fontStyle.labelRes())

    Surface(
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = fontLabel
                role = Role.RadioButton
                this.selected = selected
            },
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Aa",
                fontFamily = fontStyle.toComposeFontFamily(),
                fontSize = 22.sp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.clearAndSetSemantics {}
            )
            Text(
                text = fontLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ColorSelectorRow(
    label: String,
    colorArgb: Long,
    onClick: () -> Unit
) {
    val hexText = remember(colorArgb) {
        String.format(Locale.US, "#%06X", (colorArgb and 0xFFFFFFL))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = "$label, $hexText"
                role = Role.Button
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(colorArgb.toInt() or -0x1000000))
                    .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = hexText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun OrnamentSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@Composable
private fun WidgetColorPickerDialog(
    targetLabel: String,
    initialColorArgb: Long,
    quickPalette: List<Long>,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initialHsv = remember(initialColorArgb) {
        FloatArray(3).also {
            AndroidColor.colorToHSV(initialColorArgb.toInt() or -0x1000000, it)
        }
    }
    var hue by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[2]) }

    val currentColorInt = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
    val currentColorArgb = (currentColorInt.toLong() and 0xFFFFFFFFL) or 0xFF000000L
    var hexInput by remember(initialColorArgb) {
        mutableStateOf(String.format(Locale.US, "#%06X", currentColorArgb and 0xFFFFFFL))
    }

    LaunchedEffect(hue, saturation, value) {
        hexInput = String.format(Locale.US, "#%06X", currentColorArgb and 0xFFFFFFL)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${stringResource(R.string.widget_color_picker_title)} — $targetLabel",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Aperçu couleur courante
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(currentColorInt))
                        .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                )

                // Grille de nuances rapides
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickPalette) { paletteArgb ->
                        val isCurrent = (paletteArgb and 0xFFFFFFL) == (currentColorArgb and 0xFFFFFFL)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(paletteArgb.toInt() or -0x1000000))
                                .border(
                                    width = if (isCurrent) 2.5.dp else 1.dp,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    val hsv = FloatArray(3)
                                    AndroidColor.colorToHSV(paletteArgb.toInt() or -0x1000000, hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    value = hsv[2]
                                }
                        )
                    }
                }

                // Curseurs libres HSV (Teinte / Saturation / Luminosité)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.widget_color_hue_label, hue.roundToInt()),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = hue,
                        onValueChange = { hue = it },
                        valueRange = 0f..360f
                    )
                    Text(
                        text = stringResource(R.string.widget_color_saturation_label, (saturation * 100f).roundToInt()),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = saturation,
                        onValueChange = { saturation = it },
                        valueRange = 0f..1f
                    )
                    Text(
                        text = stringResource(R.string.widget_color_brightness_label, (value * 100f).roundToInt()),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0f..1f
                    )
                }

                // Saisie libre Hexadécimale
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { typed ->
                        hexInput = typed
                        val cleaned = typed.trim().removePrefix("#")
                        if (cleaned.length == 6 && cleaned.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                            val parsed = runCatching { Color(0xFF000000L or cleaned.toLong(16)).toArgb() }.getOrNull()
                            if (parsed != null) {
                                val hsv = FloatArray(3)
                                AndroidColor.colorToHSV(parsed, hsv)
                                hue = hsv[0]
                                saturation = hsv[1]
                                value = hsv[2]
                            }
                        }
                    },
                    label = { Text(stringResource(R.string.widget_color_hex_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(currentColorArgb) }) {
                Text(stringResource(R.string.widget_color_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.widget_color_cancel))
            }
        }
    )
}

private fun WidgetPresetSkin.labelRes(): Int = when (this) {
    WidgetPresetSkin.ROYAL_ILLUMINATION -> R.string.widget_preset_royal_illumination
    WidgetPresetSkin.ABBEY_PARCHMENT -> R.string.widget_preset_abbey_parchment
    WidgetPresetSkin.IMPERIAL_CRIMSON -> R.string.widget_preset_imperial_crimson
    WidgetPresetSkin.CELTIC_EMERALD -> R.string.widget_preset_celtic_emerald
    WidgetPresetSkin.MINIMAL_MODERN -> R.string.widget_preset_minimal_modern
    WidgetPresetSkin.FROSTED_GLASS -> R.string.widget_preset_frosted_glass
    WidgetPresetSkin.CUSTOM -> R.string.widget_preset_custom
}

private fun WidgetFontStyle.labelRes(): Int = when (this) {
    WidgetFontStyle.MEDIEVAL -> R.string.widget_font_medieval
    WidgetFontStyle.SERIF -> R.string.widget_font_serif
    WidgetFontStyle.SANS_SERIF -> R.string.widget_font_sans_serif
    WidgetFontStyle.CURSIVE -> R.string.widget_font_cursive
    WidgetFontStyle.MONOSPACE -> R.string.widget_font_monospace
}

private fun WidgetFontStyle.toComposeFontFamily(): FontFamily = when (this) {
    WidgetFontStyle.MEDIEVAL -> FontFamily(Font(R.font.medieval_font))
    WidgetFontStyle.SERIF -> FontFamily.Serif
    WidgetFontStyle.SANS_SERIF -> FontFamily.SansSerif
    WidgetFontStyle.CURSIVE -> FontFamily.Cursive
    WidgetFontStyle.MONOSPACE -> FontFamily.Monospace
}

@Preview(name = "Widget Customizer — Royal Illumination", heightDp = 1200)
@Composable
private fun WidgetCustomizationRoyalPreview() {
    BonneFeteTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            WidgetCustomizationSection(
                saintName = "Antoine",
                skinConfig = WidgetSkinConfig.fromPreset(WidgetPresetSkin.ROYAL_ILLUMINATION),
                onSelectPreset = {},
                onFontStyleChange = {},
                onBackgroundColorChange = {},
                onBackgroundAlphaChange = {},
                onTitleColorChange = {},
                onNameColorChange = {},
                onTextOutlineColorChange = {},
                onOrnamentColorChange = {},
                onShowFleurDeLisChange = {},
                onShowBorderChange = {},
                onShowTextOutlineChange = {},
                onResetSkin = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(name = "Widget Live Preview — All Presets", heightDp = 960)
@Composable
private fun WidgetPresetsGalleryPreview() {
    BonneFeteTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WidgetPresetSkin.SELECTABLE_PRESETS.forEach { preset ->
                WidgetLivePreview(
                    saintName = "Clément",
                    skinConfig = WidgetSkinConfig.fromPreset(preset),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
