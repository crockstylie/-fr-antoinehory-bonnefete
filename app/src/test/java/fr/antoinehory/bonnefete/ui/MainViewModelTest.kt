package fr.antoinehory.bonnefete.ui

import android.content.Context
import androidx.work.WorkManager
import fr.antoinehory.bonnefete.data.repository.SaintRepository
import fr.antoinehory.bonnefete.data.repository.UserPreferencesRepository
import fr.antoinehory.bonnefete.domain.WorkScheduler
import fr.antoinehory.bonnefete.model.WidgetFontStyle
import fr.antoinehory.bonnefete.model.WidgetPresetSkin
import fr.antoinehory.bonnefete.model.WidgetSkinConfig
import fr.antoinehory.bonnefete.widget.SaintWidget
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val appContext = mockk<Context>(relaxed = true)
    private val saintRepository = mockk<SaintRepository>()
    private val preferencesRepository = mockk<UserPreferencesRepository>()
    private val workScheduler = mockk<WorkScheduler>()
    private val workManager = mockk<WorkManager>(relaxed = true)
    private val skinConfigFlow = MutableStateFlow(WidgetSkinConfig.DEFAULT)
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockkObject(SaintWidget.Companion)
        coEvery { SaintWidget.pushWidgetUpdate(any(), any(), any()) } returns Unit
        coEvery { saintRepository.populateDatabaseIfNeeded() } returns Unit
        every { preferencesRepository.notificationTime } returns MutableStateFlow(Pair(9, 0))
        every { preferencesRepository.onlyContacts } returns MutableStateFlow(true)
        every { preferencesRepository.widgetSkinConfig } returns skinConfigFlow
        coEvery { preferencesRepository.updateWidgetSkinConfig(any()) } coAnswers {
            skinConfigFlow.value = firstArg()
        }
        every { saintRepository.getSaintForDate(any(), any()) } returns MutableStateFlow(null)
        every { saintRepository.getAllSaints() } returns MutableStateFlow(emptyList())
        every { workScheduler.scheduleDailyUpdate(any(), any()) } returns Unit
    }

    @After
    fun tearDown() {
        unmockkObject(SaintWidget.Companion)
        Dispatchers.resetMain()
    }

    @Test
    fun `viewModel should initialize with correct state`() = runTest(testDispatcher) {
        val viewModel = MainViewModel(
            appContext = appContext,
            saintRepository = saintRepository,
            preferencesRepository = preferencesRepository,
            workScheduler = workScheduler,
            workManager = workManager
        )
        val job = launch { viewModel.uiState.collect() }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(9, viewModel.uiState.value.notificationHour)
        assertEquals(true, viewModel.uiState.value.onlyContacts)
        assertEquals(WidgetPresetSkin.ROYAL_ILLUMINATION, viewModel.uiState.value.widgetSkinConfig.preset)
        job.cancel()
    }

    @Test
    fun `selectWidgetPreset persists chosen preset and triggers widget update`() = runTest(testDispatcher) {
        val viewModel = MainViewModel(
            appContext = appContext,
            saintRepository = saintRepository,
            preferencesRepository = preferencesRepository,
            workScheduler = workScheduler,
            workManager = workManager
        )
        val job = launch { viewModel.uiState.collect() }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.selectWidgetPreset(WidgetPresetSkin.ABBEY_PARCHMENT)
        testDispatcher.scheduler.advanceUntilIdle()

        val expected = WidgetSkinConfig.fromPreset(WidgetPresetSkin.ABBEY_PARCHMENT)
        coVerify { preferencesRepository.updateWidgetSkinConfig(expected) }
        coVerify(timeout = 2000) {
            SaintWidget.pushWidgetUpdate(appContext, saintRepository, preferencesRepository)
        }
        assertEquals(WidgetPresetSkin.ABBEY_PARCHMENT, viewModel.uiState.value.widgetSkinConfig.preset)
        job.cancel()
    }

    @Test
    fun `updating font style switches active skin to custom`() = runTest(testDispatcher) {
        val viewModel = MainViewModel(
            appContext = appContext,
            saintRepository = saintRepository,
            preferencesRepository = preferencesRepository,
            workScheduler = workScheduler,
            workManager = workManager
        )
        val job = launch { viewModel.uiState.collect() }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updateWidgetFontStyle(WidgetFontStyle.CURSIVE)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(timeout = 2000) {
            SaintWidget.pushWidgetUpdate(appContext, saintRepository, preferencesRepository)
        }
        assertEquals(WidgetPresetSkin.CUSTOM, viewModel.uiState.value.widgetSkinConfig.preset)
        assertEquals(WidgetFontStyle.CURSIVE, viewModel.uiState.value.widgetSkinConfig.fontStyle)
        job.cancel()
    }
}
