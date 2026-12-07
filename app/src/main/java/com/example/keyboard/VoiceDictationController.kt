package com.example.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VoiceDictationState(
    val isListening: Boolean = false,
    val hasMicPermission: Boolean = false,
    val isSpeechAvailable: Boolean = true,
    val languageOption: VoiceLanguageOption = VoiceLanguageOption.BILINGUAL,
    val partialText: String = "",
    val editableDraft: String = "",
    val rmsLevel: Float = 0f,
    val statusMessage: String = "Nhấn Mic để nói Việt hoặc Anh"
)

class VoiceDictationController(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(
        VoiceDictationState(
            hasMicPermission = checkPermission(),
            isSpeechAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        )
    )
    val state: StateFlow<VoiceDictationState> = _state.asStateFlow()

    fun refreshPermission() {
        val granted = checkPermission()
        _state.value = _state.value.copy(
            hasMicPermission = granted,
            statusMessage = if (granted) "Nhấn Mic để nói Việt hoặc Anh" else "Cần cấp quyền Micro để dùng giọng nói"
        )
    }

    private fun checkPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun setLanguageOption(option: VoiceLanguageOption) {
        _state.value = _state.value.copy(languageOption = option)
    }

    fun updateDraft(newText: String) {
        _state.value = _state.value.copy(editableDraft = newText)
    }

    fun appendToDraft(addition: String) {
        if (addition.isBlank()) return
        val current = _state.value.editableDraft.trimEnd()
        val combined = if (current.isEmpty()) addition.trim() else "$current ${addition.trim()}"
        _state.value = _state.value.copy(editableDraft = combined)
    }

    fun removeLastWordFromDraft() {
        val current = _state.value.editableDraft.trimEnd()
        if (current.isEmpty()) return
        val lastSpace = current.lastIndexOf(' ')
        val updated = if (lastSpace >= 0) current.substring(0, lastSpace) else ""
        _state.value = _state.value.copy(editableDraft = updated)
    }

    fun clearDraft() {
        _state.value = _state.value.copy(editableDraft = "", partialText = "")
    }

    fun toggleListening() {
        refreshPermission()
        if (!_state.value.hasMicPermission) return
        if (_state.value.isListening) {
            stopListening()
        } else {
            startListening()
        }
    }

    fun startListening() {
        mainHandler.post {
            if (!checkPermission()) {
                _state.value = _state.value.copy(
                    hasMicPermission = false,
                    isListening = false,
                    statusMessage = "Chưa có quyền Micro"
                )
                return@post
            }

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = _state.value.copy(
                    isSpeechAvailable = false,
                    isListening = false,
                    statusMessage = "Thiết bị chưa bật dịch vụ nhận diện giọng nói"
                )
                return@post
            }

            try {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.value = _state.value.copy(
                            isListening = true,
                            partialText = "",
                            statusMessage = when (_state.value.languageOption) {
                                VoiceLanguageOption.BILINGUAL -> "Đang nghe (Việt / English)…"
                                VoiceLanguageOption.VIETNAMESE -> "Đang nghe tiếng Việt…"
                                VoiceLanguageOption.ENGLISH -> "Listening in English…"
                            }
                        )
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _state.value = _state.value.copy(rmsLevel = normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
                    }

                    override fun onError(error: Int) {
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Không nghe rõ, thử nói lại hoặc sửa chữ"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Hết thời gian chờ giọng nói"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Chưa cấp quyền Micro"
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Cần mạng hoặc gói giọng nói offline"
                            else -> "Lỗi mic ($error) • Thử lại"
                        }
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsLevel = 0f,
                            partialText = "",
                            statusMessage = msg
                        )
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull().orEmpty()
                        if (best.isNotBlank()) {
                            appendToDraft(best)
                        }
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsLevel = 0f,
                            partialText = "",
                            statusMessage = "Đã nhận diện • Chỉnh sửa hoặc bấm Chèn"
                        )
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _state.value = _state.value.copy(partialText = partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val langOption = _state.value.languageOption
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, langOption.localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    if (langOption == VoiceLanguageOption.BILINGUAL) {
                        // Hint Android recognizer for Vietnamese + English bilingual input
                        putExtra(
                            "android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES",
                            arrayOf("en-US", "vi-VN")
                        )
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN")
                    }
                }
                recognizer.startListening(intent)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isListening = false,
                    statusMessage = "Không thể khởi động Mic: ${e.localizedMessage ?: "Lỗi"}"
                )
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
            _state.value = _state.value.copy(
                isListening = false,
                rmsLevel = 0f,
                statusMessage = "Đã dừng nghe • Chỉnh sửa chữ bên dưới"
            )
        }
    }

    fun destroy() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizer = null
        }
    }
}
