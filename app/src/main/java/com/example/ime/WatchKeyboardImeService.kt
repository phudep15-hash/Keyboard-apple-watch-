package com.example.ime

import android.content.ClipDescription
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.IBinder
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.keyboard.HandwritingEngine
import com.example.keyboard.KeyboardBridge
import com.example.keyboard.StickerCatalog
import com.example.keyboard.StickerItem
import com.example.keyboard.VietnameseTelexEngine
import com.example.keyboard.VoiceDictationController
import com.example.keyboard.WatchPreferencesRepository
import com.example.ui.keyboard.WatchKeyboardRoot
import com.example.ui.theme.WatchKeyTheme

class WatchKeyboardImeService : InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var prefsRepository: WatchPreferencesRepository
    private lateinit var handwritingEngine: HandwritingEngine
    private lateinit var voiceController: VoiceDictationController

    private var currentEditorInfo: EditorInfo? = null
    private var supportsPngSticker: Boolean = false

    private val bridge = object : KeyboardBridge {
        override fun getWordBeforeCursor(): String {
            val ic = currentInputConnection ?: return ""
            val before = ic.getTextBeforeCursor(32, 0)?.toString().orEmpty()
            if (before.isEmpty()) return ""
            var start = before.length
            while (start > 0 && VietnameseTelexEngine.isWordChar(before[start - 1])) {
                start--
            }
            return before.substring(start)
        }

        override fun commitRawText(text: String) {
            val ic = currentInputConnection ?: return
            ic.commitText(text, 1)
        }

        override fun setComposingWord(word: String) {
            val ic = currentInputConnection ?: return
            if (word.isEmpty()) {
                ic.finishComposingText()
            } else {
                ic.setComposingText(word, 1)
            }
        }

        override fun finishComposing() {
            currentInputConnection?.finishComposingText()
        }

        override fun deleteBackspace(count: Int) {
            val ic = currentInputConnection ?: return
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.deleteSurroundingText(count, 0)
            }
        }

        override fun sendEnterAction() {
            val ic = currentInputConnection ?: return
            ic.finishComposingText()
            val handled = sendDefaultEditorAction(true)
            if (!handled) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        }

        override fun sendSticker(sticker: StickerItem) {
            val ic = currentInputConnection ?: return
            val editorInfo = currentEditorInfo
            ic.finishComposingText()

            if (supportsPngSticker && editorInfo != null) {
                try {
                    val uri = StickerCatalog.getStickerUri(this@WatchKeyboardImeService, sticker)
                    val targetPkg = editorInfo.packageName
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1 && !targetPkg.isNullOrBlank()) {
                        grantUriPermission(
                            targetPkg,
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val contentInfo = InputContentInfoCompat(
                        uri,
                        ClipDescription(sticker.label, arrayOf("image/png")),
                        null
                    )
                    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                        InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
                    } else {
                        0
                    }
                    val committed = InputConnectionCompat.commitContent(
                        ic,
                        editorInfo,
                        contentInfo,
                        flags,
                        null
                    )
                    if (committed) return
                } catch (_: Exception) {
                    // Fall through to universal text sticker fallback
                }
            }

            // Universal fallback for apps that only accept text (Notes, SMS, Search, etc.)
            ic.commitText("${sticker.fallbackText} ", 1)
        }

        override fun switchToNextSystemKeyboard() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                switchToNextInputMethod(false)
            } else {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                val token: IBinder? = window?.window?.attributes?.token
                @Suppress("DEPRECATION")
                imm?.switchToNextInputMethod(token, false)
            }
        }

        override fun requestMicPermission() {
            val intent = Intent(this@WatchKeyboardImeService, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(MainActivity.EXTRA_REQUEST_MIC, true)
            }
            startActivity(intent)
        }

        override fun canSwitchSystemIme(): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                shouldOfferSwitchingToNextInputMethod()
            } else {
                true
            }
        }

        override fun isPasswordField(): Boolean {
            val inputType = currentEditorInfo?.inputType ?: return false
            val variation = inputType and InputType.TYPE_MASK_VARIATION
            return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        prefsRepository = WatchPreferencesRepository(applicationContext)
        handwritingEngine = HandwritingEngine()
        voiceController = VoiceDictationController(applicationContext)
    }

    override fun onCreateInputView(): View {
        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@WatchKeyboardImeService)
            setViewTreeViewModelStoreOwner(this@WatchKeyboardImeService)
            setViewTreeSavedStateRegistryOwner(this@WatchKeyboardImeService)

            setContent {
                WatchKeyTheme {
                    WatchKeyboardRoot(
                        bridge = bridge,
                        prefsRepository = prefsRepository,
                        handwritingEngine = handwritingEngine,
                        voiceController = voiceController,
                        isSystemIme = true
                    )
                }
            }
        }

        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }

        return composeView
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        currentEditorInfo = attribute
        supportsPngSticker = if (attribute != null) {
            val mimeTypes = EditorInfoCompat.getContentMimeTypes(attribute)
            mimeTypes.any {
                ClipDescription.compareMimeTypes(it, "image/png") ||
                    ClipDescription.compareMimeTypes(it, "image/*")
            }
        } else {
            false
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        voiceController.refreshPermission()
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        voiceController.stopListening()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onEvaluateFullscreenMode(): Boolean {
        // Keep compact watch-style docked height unless device is a tiny watch screen
        val screenWidthDp = resources.configuration.screenWidthDp
        val screenHeightDp = resources.configuration.screenHeightDp
        return screenWidthDp <= 280 && screenHeightDp <= 320
    }

    override fun onDestroy() {
        voiceController.destroy()
        handwritingEngine.close()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }
}
