package fr.antoinehory.bonnefete.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.antoinehory.bonnefete.data.local.entity.SaintEntity
import fr.antoinehory.bonnefete.data.repository.SaintRepository
import fr.antoinehory.bonnefete.data.repository.UserPreferencesRepository
import fr.antoinehory.bonnefete.domain.WorkScheduler
import fr.antoinehory.bonnefete.model.WidgetFontStyle
import fr.antoinehory.bonnefete.model.WidgetPresetSkin
import fr.antoinehory.bonnefete.model.WidgetSkinConfig
import fr.antoinehory.bonnefete.widget.SaintWidget
import fr.antoinehory.bonnefete.worker.DailyUpdateWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject

/**
 * UI State for the Main screen.
 * @property todaySaint The saint entity for the current day.
 * @property notificationHour The hour at which the user wants to be notified.
 * @property notificationMinute The minute at which the user wants to be notified.
 * @property onlyContacts Whether to notify only if the saint name matches a contact.
 * @property widgetSkinConfig Active appearance configuration for the home screen widget.
 */
data class MainUiState(
    val todaySaint: SaintEntity? = null,
    val notificationHour: Int = 9,
    val notificationMinute: Int = 0,
    val onlyContacts: Boolean = true,
    val widgetSkinConfig: WidgetSkinConfig = WidgetSkinConfig.DEFAULT
)

/**
 * ViewModel for the main application logic and settings.
 * Manages user preferences, saint data, widget skin customization, and work scheduling.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    private val saintRepository: SaintRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val workScheduler: WorkScheduler,
    private val workManager: WorkManager
) : ViewModel() {

    init {
        viewModelScope.launch {
            saintRepository.populateDatabaseIfNeeded()
        }

        // Schedule work based on current preferences
        viewModelScope.launch {
            preferencesRepository.notificationTime.collect { time ->
                workScheduler.scheduleDailyUpdate(time.first, time.second)
            }
        }
    }

    private val today = Calendar.getInstance().let {
        Pair(it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH))
    }

    val uiState: StateFlow<MainUiState> = combine(
        preferencesRepository.notificationTime,
        preferencesRepository.onlyContacts,
        preferencesRepository.widgetSkinConfig,
        saintRepository.getSaintForDate(today.first, today.second)
    ) { time, onlyContacts, skinConfig, saint ->
        MainUiState(
            todaySaint = saint,
            notificationHour = time.first,
            notificationMinute = time.second,
            onlyContacts = onlyContacts,
            widgetSkinConfig = skinConfig
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    val allSaints = saintRepository.getAllSaints()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Updates the notification time in preferences and reschedules the alarm.
     * @param hour The new hour.
     * @param minute The new minute.
     */
    fun updateNotificationTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.updateNotificationTime(hour, minute)
        }
    }

    /**
     * Updates the preference for notifying only if matches are found in contacts.
     * @param onlyContacts The new preference value.
     */
    fun updateOnlyContacts(onlyContacts: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateOnlyContacts(onlyContacts)
        }
    }

    fun selectWidgetPreset(preset: WidgetPresetSkin) {
        saveAndPushWidgetSkin { WidgetSkinConfig.fromPreset(preset) }
    }

    fun updateWidgetFontStyle(fontStyle: WidgetFontStyle) {
        saveAndPushWidgetSkin { it.withFontStyle(fontStyle) }
    }

    fun updateWidgetBackgroundColor(colorArgb: Long) {
        saveAndPushWidgetSkin { it.withBackgroundColor(colorArgb) }
    }

    fun updateWidgetBackgroundAlpha(alpha: Float) {
        saveAndPushWidgetSkin { it.withBackgroundAlpha(alpha) }
    }

    fun updateWidgetTitleColor(colorArgb: Long) {
        saveAndPushWidgetSkin { it.withTitleColor(colorArgb) }
    }

    fun updateWidgetNameColor(colorArgb: Long) {
        saveAndPushWidgetSkin { it.withNameColor(colorArgb) }
    }

    fun updateWidgetTextOutlineColor(colorArgb: Long) {
        saveAndPushWidgetSkin { it.withTextOutlineColor(colorArgb) }
    }

    fun updateWidgetOrnamentColor(colorArgb: Long) {
        saveAndPushWidgetSkin { it.withOrnamentColor(colorArgb) }
    }

    fun updateWidgetShowFleurDeLis(show: Boolean) {
        saveAndPushWidgetSkin { it.withShowFleurDeLis(show) }
    }

    fun updateWidgetShowBorder(show: Boolean) {
        saveAndPushWidgetSkin { it.withShowBorder(show) }
    }

    fun updateWidgetShowTextOutline(show: Boolean) {
        saveAndPushWidgetSkin { it.withShowTextOutline(show) }
    }

    fun resetWidgetSkin() {
        saveAndPushWidgetSkin { WidgetSkinConfig.DEFAULT }
    }

    private fun saveAndPushWidgetSkin(transform: (WidgetSkinConfig) -> WidgetSkinConfig) {
        viewModelScope.launch {
            val current = preferencesRepository.widgetSkinConfig.first()
            val updated = transform(current)
            preferencesRepository.updateWidgetSkinConfig(updated)
            withContext(Dispatchers.IO) {
                runCatching {
                    SaintWidget.pushWidgetUpdate(appContext, saintRepository, preferencesRepository)
                }
            }
        }
    }

    /**
     * Triggers a manual test of the notification system.
     * Enqueues a OneTimeWorkRequest for [DailyUpdateWorker] with test flag.
     */
    fun testNotification() {
        val inputData = Data.Builder()
            .putBoolean("is_test", true)
            .build()
        val workRequest = OneTimeWorkRequestBuilder<DailyUpdateWorker>()
            .setInputData(inputData)
            .build()
        workManager.enqueue(workRequest)
    }
}
