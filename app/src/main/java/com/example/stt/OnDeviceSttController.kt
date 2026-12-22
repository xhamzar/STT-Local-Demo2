package com.example.stt

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.speech.ModelDownloadListener
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.R

interface SttControllerCallbacks {
    fun onReadyForSpeech()
    fun onBeginningOfSpeech()
    fun onRmsNormalized(level: Float)
    fun onEndOfSpeech()
    fun onPartialResult(text: String)
    fun onFinalResult(text: String, latencyMs: Long?)
    fun onError(errorCode: Int, message: String)
    fun onDownloadRequested(languageCode: String)
    fun onDownloadProgress(languageCode: String, percent: Int)
    fun onDownloadSuccess(languageCode: String)
    fun onDownloadScheduled(languageCode: String)
    fun onDownloadError(errorCode: Int, message: String)
    fun onDownloadApiUnsupported()
    fun onSupportChecked(state: LanguageSupportState, message: String)
    fun onRecognizerUnavailable()
}

class OnDeviceSttController(
    private val context: Context,
    private val callbacks: SttControllerCallbacks,
) {
    private var recognizer: SpeechRecognizer? = null
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private var speechEndElapsedMs: Long = 0L
    private var manualStopElapsedMs: Long = 0L

    fun checkAvailability(): EngineAvailability {
        return when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> EngineAvailability.API_TOO_OLD
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context) -> EngineAvailability.AVAILABLE
            else -> EngineAvailability.UNAVAILABLE
        }
    }

    private fun buildIntent(languageCode: String): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode.trim())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (recognizer != null) return recognizer
        if (checkAvailability() != EngineAvailability.AVAILABLE) {
            callbacks.onRecognizerUnavailable()
            return null
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context).apply {
                setRecognitionListener(recognitionListener)
            }
        }
        return recognizer
    }

    fun startListening(languageCode: String) {
        val active = ensureRecognizer() ?: return
        speechEndElapsedMs = 0L
        manualStopElapsedMs = 0L
        try {
            active.startListening(buildIntent(languageCode))
        } catch (e: SecurityException) {
            callbacks.onError(
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
                context.getString(R.string.error_permissions),
            )
        } catch (e: Exception) {
            callbacks.onError(-1, e.localizedMessage ?: context.getString(R.string.error_client))
        }
    }

    fun stopListening() {
        if (manualStopElapsedMs == 0L && speechEndElapsedMs == 0L) {
            manualStopElapsedMs = SystemClock.elapsedRealtime()
        }
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
            // Safe to ignore if engine is already torn down.
        }
    }

    fun cancelListening() {
        speechEndElapsedMs = 0L
        manualStopElapsedMs = 0L
        try {
            recognizer?.cancel()
        } catch (_: Exception) {
            // Safe to ignore if engine is already torn down.
        }
    }

    fun triggerModelDownload(languageCode: String) {
        val lang = languageCode.trim()
        val active = ensureRecognizer() ?: return
        val intent = buildIntent(lang)

        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                triggerDownloadWithListener(active, intent, lang)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                try {
                    active.triggerModelDownload(intent)
                    callbacks.onDownloadRequested(lang)
                } catch (e: Exception) {
                    callbacks.onDownloadError(-1, e.localizedMessage ?: context.getString(R.string.error_client))
                }
            }
            else -> {
                callbacks.onDownloadApiUnsupported()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun triggerDownloadWithListener(
        active: SpeechRecognizer,
        intent: Intent,
        lang: String,
    ) {
        try {
            active.triggerModelDownload(
                intent,
                mainExecutor,
                object : ModelDownloadListener {
                    override fun onProgress(completedPercent: Int) {
                        callbacks.onDownloadProgress(lang, completedPercent.coerceIn(0, 100))
                    }

                    override fun onSuccess() {
                        callbacks.onDownloadSuccess(lang)
                    }

                    override fun onScheduled() {
                        callbacks.onDownloadScheduled(lang)
                    }

                    override fun onError(error: Int) {
                        callbacks.onDownloadError(error, formatErrorName(error))
                    }
                },
            )
            callbacks.onDownloadRequested(lang)
        } catch (e: Exception) {
            callbacks.onDownloadError(-1, e.localizedMessage ?: context.getString(R.string.error_client))
        }
    }

    fun checkLanguageSupport(languageCode: String) {
        val lang = languageCode.trim()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            callbacks.onSupportChecked(
                LanguageSupportState.UNKNOWN,
                context.getString(R.string.status_download_api_unsupported),
            )
            return
        }
        val active = ensureRecognizer() ?: return
        checkSupportApi33(active, buildIntent(lang), lang)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun checkSupportApi33(
        active: SpeechRecognizer,
        intent: Intent,
        lang: String,
    ) {
        try {
            active.checkRecognitionSupport(
                intent,
                mainExecutor,
                object : RecognitionSupportCallback {
                    override fun onSupportResult(support: RecognitionSupport) {
                        val (state, msg) = classifySupport(lang, support)
                        callbacks.onSupportChecked(state, msg)
                    }

                    override fun onError(error: Int) {
                        callbacks.onSupportChecked(
                            LanguageSupportState.ERROR,
                            context.getString(R.string.status_support_error, formatErrorName(error)),
                        )
                    }
                },
            )
        } catch (e: Exception) {
            callbacks.onSupportChecked(
                LanguageSupportState.ERROR,
                context.getString(
                    R.string.status_support_error,
                    e.localizedMessage ?: context.getString(R.string.error_cannot_check_support),
                ),
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun classifySupport(
        targetLang: String,
        support: RecognitionSupport,
    ): Pair<LanguageSupportState, String> {
        fun List<String>.containsTag(tag: String): Boolean {
            val normalizedTarget = tag.trim().replace('_', '-').lowercase()
            return any { candidate ->
                candidate.trim().replace('_', '-').lowercase() == normalizedTarget
            }
        }

        return when {
            support.installedOnDeviceLanguages.containsTag(targetLang) -> {
                LanguageSupportState.INSTALLED to
                    context.getString(R.string.status_support_installed, targetLang)
            }
            support.pendingOnDeviceLanguages.containsTag(targetLang) -> {
                LanguageSupportState.PENDING to
                    context.getString(R.string.status_support_pending, targetLang)
            }
            support.supportedOnDeviceLanguages.containsTag(targetLang) -> {
                LanguageSupportState.DOWNLOADABLE to
                    context.getString(R.string.status_support_available, targetLang)
            }
            else -> {
                LanguageSupportState.UNSUPPORTED to
                    context.getString(R.string.status_support_unsupported, targetLang)
            }
        }
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            callbacks.onReadyForSpeech()
        }

        override fun onBeginningOfSpeech() {
            callbacks.onBeginningOfSpeech()
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Android typically reports rmsdB roughly in [-2f, 10f].
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            callbacks.onRmsNormalized(normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            speechEndElapsedMs = SystemClock.elapsedRealtime()
            callbacks.onEndOfSpeech()
        }

        override fun onError(error: Int) {
            callbacks.onError(error, formatErrorName(error))
        }

        override fun onResults(results: Bundle?) {
            val referenceEnd = when {
                speechEndElapsedMs > 0L -> speechEndElapsedMs
                manualStopElapsedMs > 0L -> manualStopElapsedMs
                else -> 0L
            }
            val latencyMs = if (referenceEnd > 0L) {
                (SystemClock.elapsedRealtime() - referenceEnd).coerceAtLeast(0L)
            } else {
                null
            }
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.label_empty_result)
            callbacks.onFinalResult(text, latencyMs)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (partial.isNotEmpty()) {
                callbacks.onPartialResult(partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    fun formatErrorName(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH -> context.getString(R.string.error_no_match)
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> context.getString(R.string.error_speech_timeout)
        SpeechRecognizer.ERROR_AUDIO -> context.getString(R.string.error_audio)
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> context.getString(R.string.error_permissions)
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> context.getString(R.string.error_busy)
        SpeechRecognizer.ERROR_NETWORK -> context.getString(R.string.error_network)
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> context.getString(R.string.error_network_timeout)
        SpeechRecognizer.ERROR_CLIENT -> context.getString(R.string.error_client)
        SpeechRecognizer.ERROR_SERVER -> context.getString(R.string.error_server)
        else -> formatApi31PlusError(error)
    }

    private fun formatApi31PlusError(error: Int): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            when (error) {
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ->
                    return context.getString(R.string.error_language_not_supported)
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                    return context.getString(R.string.error_language_unavailable)
                SpeechRecognizer.ERROR_SERVER_DISCONNECTED ->
                    return context.getString(R.string.error_server_disconnected)
                SpeechRecognizer.ERROR_TOO_MANY_REQUESTS ->
                    return context.getString(R.string.error_too_many_requests)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            error == SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT
        ) {
            return context.getString(R.string.error_cannot_check_support)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            error == SpeechRecognizer.ERROR_CANNOT_LISTEN_TO_DOWNLOAD_EVENTS
        ) {
            return context.getString(R.string.error_cannot_listen_downloads)
        }
        return context.getString(R.string.error_code, error)
    }

    fun destroy() {
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
            // Safe to ignore during teardown.
        } finally {
            recognizer = null
        }
    }
}
