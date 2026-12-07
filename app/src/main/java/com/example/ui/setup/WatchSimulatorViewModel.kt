package com.example.ui.setup

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ime.WatchKeyboardImeService
import com.example.keyboard.HandwritingEngine
import com.example.keyboard.KeyboardBridge
import com.example.keyboard.StickerItem
import com.example.keyboard.VietnameseTelexEngine
import com.example.keyboard.VoiceDictationController
import com.example.keyboard.WatchKeyboardPrefs
import com.example.keyboard.WatchPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WatchChatEntry(
    val id: Long,
    val text: String? = null,
    val sticker: StickerItem? = null
)

data class SystemImeStatus(
    val isImeEnabled: Boolean = false,
    val isImeSelected: Boolean = false,
    val hasMicPermission: Boolean = false
)

class WatchSimulatorViewModel(application: Application) : AndroidViewModel(application) {

    val prefsRepository = WatchPreferencesRepository(application)
    val handwritingEngine = HandwritingEngine()
    val voiceController = VoiceDictationController(application)

    val prefsState: StateFlow<WatchKeyboardPrefs> = prefsRepository.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, WatchKeyboardPrefs())

    private val _draftText = MutableStateFlow("")
    val draftText: StateFlow<String> = _draftText.asStateFlow()

    private val _sentEntries = MutableStateFlow<List<WatchChatEntry>>(emptyList())
    val sentEntries: StateFlow<List<WatchChatEntry>> = _sentEntries.asStateFlow()

    private val _imeStatus = MutableStateFlow(SystemImeStatus())
    val imeStatus: StateFlow<SystemImeStatus> = _imeStatus.asStateFlow()

    private val _requestMicEvent = MutableStateFlow(false)
    val requestMicEvent: StateFlow<Boolean> = _requestMicEvent.asStateFlow()

    val simulatorBridge = object : KeyboardBridge {
        override fun getWordBeforeCursor(): String {
            val text = _draftText.value
            if (text.isEmpty()) return ""
            var start = text.length
            while (start > 0 && VietnameseTelexEngine.isWordChar(text[start - 1])) {
                start--
            }
            return text.substring(start)
        }

        override fun commitRawText(text: String) {
            _draftText.value += text
        }

        override fun setComposingWord(word: String) {
            val current = _draftText.value
            val existingWord = getWordBeforeCursor()
            val prefix = current.dropLast(existingWord.length)
            _draftText.value = prefix + word
        }

        override fun finishComposing() {
            // No-op in plain string buffer
        }

        override fun deleteBackspace(count: Int) {
            if (_draftText.value.isNotEmpty()) {
                _draftText.value = _draftText.value.dropLast(count.coerceAtMost(_draftText.value.length))
            }
        }

        override fun sendEnterAction() {
            sendCurrentDraft()
        }

        override fun sendSticker(sticker: StickerItem) {
            _sentEntries.value = _sentEntries.value + WatchChatEntry(
                id = System.nanoTime(),
                sticker = sticker
            )
        }

        override fun switchToNextSystemKeyboard() {}

        override fun requestMicPermission() {
            _requestMicEvent.value = true
        }

        override fun canSwitchSystemIme(): Boolean = false

        override fun isPasswordField(): Boolean = false
    }

    init {
        refreshSystemStatus()
    }

    fun consumeMicPermissionEvent() {
        _requestMicEvent.value = false
    }

    fun refreshSystemStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val serviceName = WatchKeyboardImeService::class.java.name
        val enabled = imm?.enabledInputMethodList?.any {
            it.packageName == ctx.packageName && it.serviceName == serviceName
        } ?: false

        val defaultIme = try {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        } catch (_: Exception) {
            ""
        }
        val selected = defaultIme.contains(ctx.packageName)

        val micGranted = ContextCompat.checkSelfPermission(
            ctx,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        _imeStatus.value = SystemImeStatus(
            isImeEnabled = enabled,
            isImeSelected = selected,
            hasMicPermission = micGranted
        )
        voiceController.refreshPermission()
    }

    fun sendCurrentDraft() {
        val text = _draftText.value.trim()
        if (text.isEmpty()) return
        _sentEntries.value = _sentEntries.value + WatchChatEntry(
            id = System.nanoTime(),
            text = text
        )
        _draftText.value = ""
    }

    fun clearAllDraftAndChat() {
        _draftText.value = ""
        _sentEntries.value = emptyList()
    }

    fun setTelexEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setTelexEnabled(enabled) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHapticEnabled(enabled) }
    }

    override fun onCleared() {
        voiceController.destroy()
        handwritingEngine.close()
        super.onCleared()
    }
}
