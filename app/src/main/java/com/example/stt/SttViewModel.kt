package com.example.stt

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SttViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private var nextEntryId = 1L

    private val _uiState: MutableStateFlow<SttUiState> = MutableStateFlow(
        SttUiState(
            sdkInt = Build.VERSION.SDK_INT,
            languageCode = DEFAULT_LANGUAGE_CODE,
        ),
    )
    val uiState: StateFlow<SttUiState> = _uiState.asStateFlow()

    private val callbacks = object : SttControllerCallbacks {
        override fun onReadyForSpeech() {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.READY,
                    statusMessage = appContext.getString(R.string.status_ready_for_speech),
                    statusTone = StatusTone.ACTIVE,
                    permissionDenied = false,
                )
            }
        }

        override fun onBeginningOfSpeech() {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.LISTENING,
                    statusMessage = appContext.getString(R.string.status_listening),
                    statusTone = StatusTone.ACTIVE,
                )
            }
        }

        override fun onRmsNormalized(level: Float) {
            _uiState.update { state ->
                val updated = state.rmsLevels.drop(1) + level
                state.copy(rmsLevels = updated)
            }
        }

        override fun onEndOfSpeech() {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.PROCESSING,
                    statusMessage = appContext.getString(R.string.status_processing),
                    statusTone = StatusTone.CAUTION,
                    rmsLevels = List(WAVEFORM_BAR_COUNT) { 0.08f },
                )
            }
        }

        override fun onPartialResult(text: String) {
            _uiState.update {
                it.copy(partialText = text)
            }
        }

        override fun onFinalResult(text: String, latencyMs: Long?) {
            val statusMsg = if (latencyMs != null) {
                appContext.getString(R.string.status_done_ms, latencyMs)
            } else {
                appContext.getString(R.string.status_done_no_end)
            }
            val emptyPlaceholder = appContext.getString(R.string.label_empty_result)
            _uiState.update { state ->
                val updatedHistory = if (text.isNotBlank() && text != emptyPlaceholder) {
                    val entry = TestRunEntry(
                        id = nextEntryId++,
                        languageCode = state.languageCode.trim().ifEmpty { DEFAULT_LANGUAGE_CODE },
                        transcript = text,
                        latencyMs = latencyMs,
                    )
                    (listOf(entry) + state.history).take(MAX_HISTORY_ITEMS)
                } else {
                    state.history
                }
                state.copy(
                    phase = RecognitionPhase.DONE,
                    finalText = text,
                    partialText = "",
                    latencyMs = latencyMs,
                    statusMessage = statusMsg,
                    statusTone = StatusTone.SUCCESS,
                    rmsLevels = List(WAVEFORM_BAR_COUNT) { 0f },
                    history = updatedHistory,
                )
            }
        }

        override fun onError(errorCode: Int, message: String) {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.ERROR,
                    statusMessage = appContext.getString(R.string.status_error_prefix, message),
                    statusTone = StatusTone.ERROR,
                    rmsLevels = List(WAVEFORM_BAR_COUNT) { 0f },
                )
            }
        }

        override fun onDownloadRequested(languageCode: String) {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.DOWNLOADING,
                    statusMessage = appContext.getString(R.string.status_download_requested, languageCode),
                    statusTone = StatusTone.CAUTION,
                    downloadProgress = null,
                )
            }
        }

        override fun onDownloadProgress(languageCode: String, percent: Int) {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.DOWNLOADING,
                    statusMessage = appContext.getString(R.string.status_download_progress, languageCode, percent),
                    statusTone = StatusTone.CAUTION,
                    downloadProgress = percent,
                )
            }
        }

        override fun onDownloadSuccess(languageCode: String) {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.IDLE,
                    statusMessage = appContext.getString(R.string.status_download_complete, languageCode),
                    statusTone = StatusTone.SUCCESS,
                    downloadProgress = 100,
                    supportState = LanguageSupportState.INSTALLED,
                    supportMessage = appContext.getString(R.string.status_support_installed, languageCode),
                )
            }
        }

        override fun onDownloadScheduled(languageCode: String) {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.IDLE,
                    statusMessage = appContext.getString(R.string.status_download_scheduled, languageCode),
                    statusTone = StatusTone.CAUTION,
                    downloadProgress = null,
                    supportState = LanguageSupportState.PENDING,
                    supportMessage = appContext.getString(R.string.status_support_pending, languageCode),
                )
            }
        }

        override fun onDownloadError(errorCode: Int, message: String) {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.ERROR,
                    statusMessage = appContext.getString(R.string.status_download_error, message),
                    statusTone = StatusTone.ERROR,
                    downloadProgress = null,
                )
            }
        }

        override fun onDownloadApiUnsupported() {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.IDLE,
                    statusMessage = appContext.getString(R.string.status_download_api_unsupported),
                    statusTone = StatusTone.CAUTION,
                    downloadProgress = null,
                )
            }
        }

        override fun onSupportChecked(state: LanguageSupportState, message: String) {
            _uiState.update {
                it.copy(
                    supportState = state,
                    supportMessage = message,
                )
            }
        }

        override fun onRecognizerUnavailable() {
            _uiState.update {
                it.copy(
                    engineAvailability = controller.checkAvailability(),
                    phase = RecognitionPhase.ERROR,
                    statusMessage = appContext.getString(R.string.status_recognizer_unavailable),
                    statusTone = StatusTone.ERROR,
                )
            }
        }
    }

    private val controller: OnDeviceSttController = OnDeviceSttController(appContext, callbacks)

    init {
        refreshAvailability(forceStatus = true)
    }

    fun refreshAvailability(forceStatus: Boolean = false) {
        val availability = controller.checkAvailability()
        _uiState.update { state ->
            if (!forceStatus && (state.isActiveSession || state.phase == RecognitionPhase.DOWNLOADING)) {
                state.copy(engineAvailability = availability)
            } else {
                val (status, tone) = when (availability) {
                    EngineAvailability.AVAILABLE ->
                        if (forceStatus) {
                            appContext.getString(R.string.status_idle_available) to StatusTone.SUCCESS
                        } else {
                            state.statusMessage to state.statusTone
                        }
                    EngineAvailability.UNAVAILABLE ->
                        appContext.getString(R.string.status_idle_unavailable) to StatusTone.ERROR
                    EngineAvailability.API_TOO_OLD ->
                        appContext.getString(R.string.engine_api_too_old) to StatusTone.ERROR
                }
                state.copy(
                    engineAvailability = availability,
                    statusMessage = status,
                    statusTone = tone,
                )
            }
        }
    }

    fun updateLanguageCode(newCode: String) {
        _uiState.update { state ->
            if (state.languageCode == newCode) state
            else state.copy(
                languageCode = newCode,
                supportState = LanguageSupportState.UNKNOWN,
                supportMessage = "",
                downloadProgress = null,
            )
        }
    }

    fun selectQuickLanguage(code: String) {
        updateLanguageCode(code)
    }

    fun onPermissionDenied() {
        _uiState.update {
            it.copy(
                permissionDenied = true,
                phase = RecognitionPhase.ERROR,
                statusMessage = appContext.getString(R.string.status_permission_denied),
                statusTone = StatusTone.ERROR,
            )
        }
    }

    fun startListening() {
        val lang = _uiState.value.languageCode.trim()
        if (lang.isEmpty()) {
            _uiState.update {
                it.copy(
                    phase = RecognitionPhase.ERROR,
                    statusMessage = appContext.getString(R.string.status_empty_language),
                    statusTone = StatusTone.ERROR,
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                permissionDenied = false,
                partialText = "",
                finalText = "",
                latencyMs = null,
                rmsLevels = List(WAVEFORM_BAR_COUNT) { 0.04f },
                phase = RecognitionPhase.READY,
                statusMessage = appContext.getString(R.string.status_ready_for_speech),
                statusTone = StatusTone.ACTIVE,
            )
        }
        controller.startListening(lang)
    }

    fun stopListening() {
        controller.stopListening()
    }

    fun cancelListening() {
        controller.cancelListening()
        _uiState.update {
            it.copy(
                phase = RecognitionPhase.IDLE,
                statusMessage = appContext.getString(R.string.status_idle_available),
                statusTone = StatusTone.NEUTRAL,
                rmsLevels = List(WAVEFORM_BAR_COUNT) { 0f },
            )
        }
    }

    fun downloadOfflineModel() {
        val lang = _uiState.value.languageCode.trim()
        if (lang.isEmpty()) {
            _uiState.update {
                it.copy(
                    statusMessage = appContext.getString(R.string.status_empty_language),
                    statusTone = StatusTone.ERROR,
                )
            }
            return
        }
        controller.triggerModelDownload(lang)
    }

    fun checkLanguageSupport() {
        val lang = _uiState.value.languageCode.trim()
        if (lang.isEmpty()) {
            _uiState.update {
                it.copy(
                    supportState = LanguageSupportState.ERROR,
                    supportMessage = appContext.getString(R.string.status_empty_language),
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                supportState = LanguageSupportState.CHECKING,
                supportMessage = appContext.getString(R.string.status_checking_support, lang),
            )
        }
        controller.checkLanguageSupport(lang)
    }

    fun clearTranscript() {
        _uiState.update {
            it.copy(
                partialText = "",
                finalText = "",
                latencyMs = null,
            )
        }
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }

    override fun onCleared() {
        controller.destroy()
        super.onCleared()
    }
}
