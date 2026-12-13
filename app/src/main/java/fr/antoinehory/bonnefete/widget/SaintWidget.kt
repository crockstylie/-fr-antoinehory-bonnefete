package fr.antoinehory.bonnefete.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import fr.antoinehory.bonnefete.R
import fr.antoinehory.bonnefete.data.repository.SaintRepository
import fr.antoinehory.bonnefete.data.repository.UserPreferencesRepository
import fr.antoinehory.bonnefete.model.WidgetFontStyle
import fr.antoinehory.bonnefete.model.WidgetPresetSkin
import fr.antoinehory.bonnefete.model.WidgetSkinConfig
import fr.antoinehory.bonnefete.ui.theme.MedievalGlanceColorScheme
import kotlinx.coroutines.flow.first
import java.util.Calendar
import kotlin.math.roundToInt

class SaintWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SaintWidgetEntryPoint {
        fun saintRepository(): SaintRepository
        fun userPreferencesRepository(): UserPreferencesRepository
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            SaintWidgetEntryPoint::class.java
        )
        val repository = entryPoint.saintRepository()
        val preferencesRepository = entryPoint.userPreferencesRepository()

        val calendar = Calendar.getInstance()
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val todayDateKey = "$month-$day"

        val saint = try {
            repository.populateDatabaseIfNeeded()
            repository.getSaintForDate(month, day).first()
        } catch (_: Exception) {
            null
        }

        val fallbackSaintName = saint?.name ?: context.getString(R.string.unknown)
        val fallbackSkinConfig = try {
            preferencesRepository.widgetSkinConfig.first()
        } catch (_: Exception) {
            WidgetSkinConfig.DEFAULT
        }

        // Cache borné à la session active pour éviter tout re-calcul inutile et permettre
        // à RemoteViews de dédupliquer les Bitmaps si la taille est recomposée à l'identique.
        var cachedRenderKey = ""
        val cachedBackgrounds = mutableMapOf<String, Bitmap>()
        val cachedTitleBitmaps = mutableMapOf<String, Bitmap>()
        val cachedNameBitmaps = mutableMapOf<String, Bitmap>()

        provideContent {
            val prefs = currentState<Preferences>()
            // La lecture de KEY_REVISION, KEY_DATE_KEY et KEY_SKIN_SIGNATURE garantit la recomposition
            // immédiate du widget à minuit ou dès qu'un paramètre de skin est modifié.
            @Suppress("UNUSED_VARIABLE")
            val revision = prefs[KEY_REVISION] ?: 0
            val stateDateKey = prefs[KEY_DATE_KEY]
            val stateSaintName = prefs[KEY_SAINT_NAME]

            val activeSaintName = if (stateDateKey == todayDateKey && !stateSaintName.isNullOrBlank()) {
                stateSaintName
            } else {
                fallbackSaintName
            }

            val activeSkinConfig = readSkinConfigFromPrefs(prefs, fallbackSkinConfig)
            val skinSignature = activeSkinConfig.toCompactSignature()
            val renderKey = "$todayDateKey|$activeSaintName|$skinSignature"

            if (renderKey != cachedRenderKey) {
                cachedRenderKey = renderKey
                cachedBackgrounds.clear()
                cachedTitleBitmaps.clear()
                cachedNameBitmaps.clear()
            }

            GlanceTheme(colors = MedievalGlanceColorScheme) {
                WidgetContent(
                    name = activeSaintName,
                    skinConfig = activeSkinConfig,
                    cachedBackgrounds = cachedBackgrounds,
                    cachedTitleBitmaps = cachedTitleBitmaps,
                    cachedNameBitmaps = cachedNameBitmaps
                )
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, R.layout.glance_default_layout)
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    @Composable
    private fun WidgetContent(
        name: String,
        skinConfig: WidgetSkinConfig,
        cachedBackgrounds: MutableMap<String, Bitmap>,
        cachedTitleBitmaps: MutableMap<String, Bitmap>,
        cachedNameBitmaps: MutableMap<String, Bitmap>
    ) {
        val context = LocalContext.current
        val size: DpSize = LocalSize.current

        val widthDp = size.width.value.coerceAtLeast(110f)
        val heightDp = size.height.value.coerceAtLeast(56f)
        val sizeKey = "${widthDp.roundToInt()}x${heightDp.roundToInt()}"

        // Rendu procédural du fond exactement aux dimensions du widget (zéro rognage / déformation).
        // distinctImageCount = 6 couvre portrait + paysage × (fond + titre + prénom) sous API 37.
        val backgroundBitmap = cachedBackgrounds[sizeKey] ?: WidgetBackgroundRenderer.renderBackgroundBitmap(
            context = context,
            widthDp = widthDp,
            heightDp = heightDp,
            config = skinConfig,
            distinctImageCount = 6,
            cornerRadiusDp = 16f
        )?.also { cachedBackgrounds[sizeKey] = it }

        if (backgroundBitmap == null) {
            WidgetContentFallback(skinConfig, name)
            return
        }

        val horizontalPaddingDp = if (skinConfig.showBorder) 14f else 10f
        val verticalPaddingDp = if (skinConfig.showBorder) 9f else 6f
        val innerWidthDp = (widthDp - horizontalPaddingDp * 2f).coerceAtLeast(60f)
        val innerHeightDp = (heightDp - verticalPaddingDp * 2f).coerceAtLeast(32f)

        val titleText = context.getString(R.string.bonne_fete)
        val trimmedName = name.trim()

        val titleBitmap = cachedTitleBitmaps[sizeKey] ?: WidgetBackgroundRenderer.renderFittedTextBitmap(
            context = context,
            text = titleText,
            maxWidthDp = innerWidthDp,
            maxHeightDp = innerHeightDp * 0.38f,
            preferredFontSizeDp = innerHeightDp * 0.30f,
            textColorArgb = skinConfig.titleColorArgb,
            fontStyle = skinConfig.fontStyle,
            showOutline = skinConfig.showTextOutline,
            outlineColorArgb = skinConfig.textOutlineColorArgb,
            distinctImageCount = 6
        )?.also { cachedTitleBitmaps[sizeKey] = it }

        val nameBitmap = cachedNameBitmaps[sizeKey] ?: WidgetBackgroundRenderer.renderFittedTextBitmap(
            context = context,
            text = trimmedName,
            maxWidthDp = innerWidthDp,
            maxHeightDp = innerHeightDp * 0.56f,
            preferredFontSizeDp = innerHeightDp * 0.48f,
            textColorArgb = skinConfig.nameColorArgb,
            fontStyle = skinConfig.fontStyle,
            showOutline = skinConfig.showTextOutline,
            outlineColorArgb = skinConfig.textOutlineColorArgb,
            distinctImageCount = 6
        )?.also { cachedNameBitmaps[sizeKey] = it }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(backgroundBitmap),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPaddingDp.dp, vertical = verticalPaddingDp.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (titleBitmap != null) {
                    Image(
                        provider = ImageProvider(titleBitmap),
                        contentDescription = titleText,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                    )
                }
                Spacer(modifier = GlanceModifier.height(2.dp))
                if (nameBitmap != null) {
                    Image(
                        provider = ImageProvider(nameBitmap),
                        contentDescription = trimmedName,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                    )
                }
            }
        }
    }

    @Composable
    private fun WidgetContentFallback(skinConfig: WidgetSkinConfig, name: String) {
        val context = LocalContext.current
        val bgColor = Color(skinConfig.backgroundColorArgb.toInt() or -0x1000000)
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(16.dp)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                androidx.glance.text.Text(text = context.getString(R.string.bonne_fete))
                Spacer(modifier = GlanceModifier.height(2.dp))
                androidx.glance.text.Text(text = name.trim())
            }
        }
    }

    companion object {
        val KEY_SAINT_NAME = stringPreferencesKey("widget_saint_name")
        val KEY_DATE_KEY = stringPreferencesKey("widget_date_key")
        val KEY_REVISION = intPreferencesKey("widget_revision")

        val KEY_SKIN_SIGNATURE = stringPreferencesKey("widget_skin_signature")
        val KEY_SKIN_PRESET_ID = stringPreferencesKey("widget_skin_preset_id")
        val KEY_SKIN_FONT_STYLE = stringPreferencesKey("widget_skin_font_style")
        val KEY_SKIN_BG_COLOR = longPreferencesKey("widget_skin_bg_color")
        val KEY_SKIN_BG_SECONDARY_COLOR = longPreferencesKey("widget_skin_bg_secondary_color")
        val KEY_SKIN_BG_ALPHA = floatPreferencesKey("widget_skin_bg_alpha")
        val KEY_SKIN_TITLE_COLOR = longPreferencesKey("widget_skin_title_color")
        val KEY_SKIN_NAME_COLOR = longPreferencesKey("widget_skin_name_color")
        val KEY_SKIN_TEXT_OUTLINE_COLOR = longPreferencesKey("widget_skin_text_outline_color")
        val KEY_SKIN_ORNAMENT_COLOR = longPreferencesKey("widget_skin_ornament_color")
        val KEY_SKIN_SHOW_FLEUR_DE_LIS = booleanPreferencesKey("widget_skin_show_fleur_de_lis")
        val KEY_SKIN_SHOW_BORDER = booleanPreferencesKey("widget_skin_show_border")
        val KEY_SKIN_SHOW_TEXT_OUTLINE = booleanPreferencesKey("widget_skin_show_text_outline")

        private fun readSkinConfigFromPrefs(
            prefs: Preferences,
            fallback: WidgetSkinConfig
        ): WidgetSkinConfig {
            if (prefs[KEY_SKIN_SIGNATURE].isNullOrBlank()) {
                return fallback
            }
            return WidgetSkinConfig(
                preset = WidgetPresetSkin.fromId(prefs[KEY_SKIN_PRESET_ID] ?: fallback.preset.id),
                fontStyle = WidgetFontStyle.fromId(prefs[KEY_SKIN_FONT_STYLE] ?: fallback.fontStyle.id),
                backgroundColorArgb = prefs[KEY_SKIN_BG_COLOR] ?: fallback.backgroundColorArgb,
                backgroundSecondaryColorArgb = prefs[KEY_SKIN_BG_SECONDARY_COLOR]
                    ?: fallback.backgroundSecondaryColorArgb,
                backgroundAlpha = (prefs[KEY_SKIN_BG_ALPHA] ?: fallback.backgroundAlpha).coerceIn(0f, 1f),
                titleColorArgb = prefs[KEY_SKIN_TITLE_COLOR] ?: fallback.titleColorArgb,
                nameColorArgb = prefs[KEY_SKIN_NAME_COLOR] ?: fallback.nameColorArgb,
                textOutlineColorArgb = prefs[KEY_SKIN_TEXT_OUTLINE_COLOR] ?: fallback.textOutlineColorArgb,
                ornamentColorArgb = prefs[KEY_SKIN_ORNAMENT_COLOR] ?: fallback.ornamentColorArgb,
                showFleurDeLis = prefs[KEY_SKIN_SHOW_FLEUR_DE_LIS] ?: fallback.showFleurDeLis,
                showBorder = prefs[KEY_SKIN_SHOW_BORDER] ?: fallback.showBorder,
                showTextOutline = prefs[KEY_SKIN_SHOW_TEXT_OUTLINE] ?: fallback.showTextOutline
            )
        }

        /**
         * Propage le saint du jour et le skin actif dans `PreferencesGlanceStateDefinition`
         * pour chaque instance de widget active, puis déclenche immédiatement sa recomposition.
         * Garantit une mise à jour instantanée à minuit et lors des changements de skin sans redimensionnement.
         */
        suspend fun pushWidgetUpdate(
            context: Context,
            saintRepository: SaintRepository,
            preferencesRepository: UserPreferencesRepository? = null
        ) {
            val appContext = context.applicationContext
            saintRepository.populateDatabaseIfNeeded()

            val resolvedPrefsRepo = preferencesRepository ?: EntryPointAccessors.fromApplication(
                appContext,
                SaintWidgetEntryPoint::class.java
            ).userPreferencesRepository()

            val calendar = Calendar.getInstance()
            val month = calendar.get(Calendar.MONTH) + 1
            val day = calendar.get(Calendar.DAY_OF_MONTH)
            val todayDateKey = "$month-$day"

            val saint = saintRepository.getSaintForDate(month, day).first()
            val saintName = saint?.name ?: appContext.getString(R.string.unknown)
            val skinConfig = runCatching { resolvedPrefsRepo.widgetSkinConfig.first() }
                .getOrDefault(WidgetSkinConfig.DEFAULT)
            val signature = skinConfig.toCompactSignature()

            val widget = SaintWidget()
            val glanceIds = GlanceAppWidgetManager(appContext).getGlanceIds(SaintWidget::class.java)
            for (glanceId in glanceIds) {
                updateAppWidgetState(appContext, glanceId) { prefs ->
                    prefs[KEY_DATE_KEY] = todayDateKey
                    prefs[KEY_SAINT_NAME] = saintName
                    prefs[KEY_SKIN_SIGNATURE] = signature
                    prefs[KEY_SKIN_PRESET_ID] = skinConfig.preset.id
                    prefs[KEY_SKIN_FONT_STYLE] = skinConfig.fontStyle.id
                    prefs[KEY_SKIN_BG_COLOR] = skinConfig.backgroundColorArgb
                    prefs[KEY_SKIN_BG_SECONDARY_COLOR] = skinConfig.backgroundSecondaryColorArgb
                    prefs[KEY_SKIN_BG_ALPHA] = skinConfig.backgroundAlpha.coerceIn(0f, 1f)
                    prefs[KEY_SKIN_TITLE_COLOR] = skinConfig.titleColorArgb
                    prefs[KEY_SKIN_NAME_COLOR] = skinConfig.nameColorArgb
                    prefs[KEY_SKIN_TEXT_OUTLINE_COLOR] = skinConfig.textOutlineColorArgb
                    prefs[KEY_SKIN_ORNAMENT_COLOR] = skinConfig.ornamentColorArgb
                    prefs[KEY_SKIN_SHOW_FLEUR_DE_LIS] = skinConfig.showFleurDeLis
                    prefs[KEY_SKIN_SHOW_BORDER] = skinConfig.showBorder
                    prefs[KEY_SKIN_SHOW_TEXT_OUTLINE] = skinConfig.showTextOutline
                    prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
                }
                widget.update(appContext, glanceId)
            }
        }
    }
}
