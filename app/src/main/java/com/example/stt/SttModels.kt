package com.example.stt

import androidx.compose.runtime.Immutable

const val WAVEFORM_BAR_COUNT = 28
const val MAX_HISTORY_ITEMS = 12
const val DEFAULT_LANGUAGE_CODE = "id-ID"

enum class EngineAvailability {
    AVAILABLE,
    UNAVAILABLE,
    API_TOO_OLD,
}

enum class RecognitionPhase {
    IDLE,
    READY,
    LISTENING,
    PROCESSING,
    DOWNLOADING,
    DONE,
    ERROR,
}

enum class LanguageSupportState {
    UNKNOWN,
    CHECKING,
    INSTALLED,
    PENDING,
    DOWNLOADABLE,
    UNSUPPORTED,
    ERROR,
}

enum class StatusTone {
    NEUTRAL,
    ACTIVE,
    SUCCESS,
    CAUTION,
    ERROR,
}

@Immutable
data class TestRunEntry(
    val id: Long,
    val languageCode: String,
    val transcript: String,
    val latencyMs: Long?,
)

@Immutable
data class SttUiState(
    val engineAvailability: EngineAvailability = EngineAvailability.AVAILABLE,
    val sdkInt: Int = 33,
    val languageCode: String = DEFAULT_LANGUAGE_CODE,
    val phase: RecognitionPhase = RecognitionPhase.IDLE,
    val statusMessage: String = "",
    val statusTone: StatusTone = StatusTone.NEUTRAL,
    val partialText: String = "",
    val finalText: String = "",
    val latencyMs: Long? = null,
    val rmsLevels: List<Float> = List(WAVEFORM_BAR_COUNT) { 0f },
    val supportState: LanguageSupportState = LanguageSupportState.UNKNOWN,
    val supportMessage: String = "",
    val downloadProgress: Int? = null,
    val permissionDenied: Boolean = false,
    val history: List<TestRunEntry> = emptyList(),
) {
    val isListeningOrStarting: Boolean
        get() = phase == RecognitionPhase.READY || phase == RecognitionPhase.LISTENING

    val isProcessing: Boolean
        get() = phase == RecognitionPhase.PROCESSING

    val isActiveSession: Boolean
        get() = phase == RecognitionPhase.READY ||
            phase == RecognitionPhase.LISTENING ||
            phase == RecognitionPhase.PROCESSING

    val canUseOnDevice: Boolean
        get() = engineAvailability == EngineAvailability.AVAILABLE
}
