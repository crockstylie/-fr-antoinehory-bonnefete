package fr.antoinehory.bonnefete.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.antoinehory.bonnefete.model.WidgetFontStyle
import fr.antoinehory.bonnefete.model.WidgetPresetSkin
import fr.antoinehory.bonnefete.model.WidgetSkinConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "user_preferences")

/**
 * Repository for managing user preferences.
 */
@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object PreferencesKeys {
        val NOTIFICATION_HOUR = intPreferencesKey("notification_hour")
        val NOTIFICATION_MINUTE = intPreferencesKey("notification_minute")
        val ONLY_CONTACTS = booleanPreferencesKey("only_contacts")

        val WIDGET_PRESET_ID = stringPreferencesKey("widget_preset_id")
        val WIDGET_FONT_STYLE = stringPreferencesKey("widget_font_style")
        val WIDGET_BG_COLOR = longPreferencesKey("widget_bg_color")
        val WIDGET_BG_SECONDARY_COLOR = longPreferencesKey("widget_bg_secondary_color")
        val WIDGET_BG_ALPHA = floatPreferencesKey("widget_bg_alpha")
        val WIDGET_TITLE_COLOR = longPreferencesKey("widget_title_color")
        val WIDGET_NAME_COLOR = longPreferencesKey("widget_name_color")
        val WIDGET_TEXT_OUTLINE_COLOR = longPreferencesKey("widget_text_outline_color")
        val WIDGET_ORNAMENT_COLOR = longPreferencesKey("widget_ornament_color")
        val WIDGET_SHOW_FLEUR_DE_LIS = booleanPreferencesKey("widget_show_fleur_de_lis")
        val WIDGET_SHOW_BORDER = booleanPreferencesKey("widget_show_border")
        val WIDGET_SHOW_TEXT_OUTLINE = booleanPreferencesKey("widget_show_text_outline")
    }

    val notificationTime: Flow<Pair<Int, Int>> = context.dataStore.data.map { preferences ->
        val hour = preferences[PreferencesKeys.NOTIFICATION_HOUR] ?: 9
        val minute = preferences[PreferencesKeys.NOTIFICATION_MINUTE] ?: 0
        Pair(hour, minute)
    }

    val onlyContacts: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.ONLY_CONTACTS] ?: true
    }

    val widgetSkinConfig: Flow<WidgetSkinConfig> = context.dataStore.data.map { preferences ->
        val default = WidgetSkinConfig.DEFAULT
        WidgetSkinConfig(
            preset = WidgetPresetSkin.fromId(preferences[PreferencesKeys.WIDGET_PRESET_ID]),
            fontStyle = WidgetFontStyle.fromId(preferences[PreferencesKeys.WIDGET_FONT_STYLE]),
            backgroundColorArgb = preferences[PreferencesKeys.WIDGET_BG_COLOR] ?: default.backgroundColorArgb,
            backgroundSecondaryColorArgb = preferences[PreferencesKeys.WIDGET_BG_SECONDARY_COLOR]
                ?: default.backgroundSecondaryColorArgb,
            backgroundAlpha = (preferences[PreferencesKeys.WIDGET_BG_ALPHA] ?: default.backgroundAlpha).coerceIn(0f, 1f),
            titleColorArgb = preferences[PreferencesKeys.WIDGET_TITLE_COLOR] ?: default.titleColorArgb,
            nameColorArgb = preferences[PreferencesKeys.WIDGET_NAME_COLOR] ?: default.nameColorArgb,
            textOutlineColorArgb = preferences[PreferencesKeys.WIDGET_TEXT_OUTLINE_COLOR] ?: default.textOutlineColorArgb,
            ornamentColorArgb = preferences[PreferencesKeys.WIDGET_ORNAMENT_COLOR] ?: default.ornamentColorArgb,
            showFleurDeLis = preferences[PreferencesKeys.WIDGET_SHOW_FLEUR_DE_LIS] ?: default.showFleurDeLis,
            showBorder = preferences[PreferencesKeys.WIDGET_SHOW_BORDER] ?: default.showBorder,
            showTextOutline = preferences[PreferencesKeys.WIDGET_SHOW_TEXT_OUTLINE] ?: default.showTextOutline
        )
    }

    suspend fun updateNotificationTime(hour: Int, minute: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIFICATION_HOUR] = hour
            preferences[PreferencesKeys.NOTIFICATION_MINUTE] = minute
        }
    }

    suspend fun updateOnlyContacts(onlyContacts: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ONLY_CONTACTS] = onlyContacts
        }
    }

    suspend fun updateWidgetSkinConfig(config: WidgetSkinConfig) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.WIDGET_PRESET_ID] = config.preset.id
            preferences[PreferencesKeys.WIDGET_FONT_STYLE] = config.fontStyle.id
            preferences[PreferencesKeys.WIDGET_BG_COLOR] = config.backgroundColorArgb
            preferences[PreferencesKeys.WIDGET_BG_SECONDARY_COLOR] = config.backgroundSecondaryColorArgb
            preferences[PreferencesKeys.WIDGET_BG_ALPHA] = config.backgroundAlpha.coerceIn(0f, 1f)
            preferences[PreferencesKeys.WIDGET_TITLE_COLOR] = config.titleColorArgb
            preferences[PreferencesKeys.WIDGET_NAME_COLOR] = config.nameColorArgb
            preferences[PreferencesKeys.WIDGET_TEXT_OUTLINE_COLOR] = config.textOutlineColorArgb
            preferences[PreferencesKeys.WIDGET_ORNAMENT_COLOR] = config.ornamentColorArgb
            preferences[PreferencesKeys.WIDGET_SHOW_FLEUR_DE_LIS] = config.showFleurDeLis
            preferences[PreferencesKeys.WIDGET_SHOW_BORDER] = config.showBorder
            preferences[PreferencesKeys.WIDGET_SHOW_TEXT_OUTLINE] = config.showTextOutline
        }
    }
}
