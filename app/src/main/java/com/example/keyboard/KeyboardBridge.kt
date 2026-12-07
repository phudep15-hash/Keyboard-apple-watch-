package com.example.keyboard

/**
 * Shared abstraction between the real system-wide WatchKeyboardImeService
 * and the in-app Apple Watch Simulator playground.
 */
interface KeyboardBridge {
    fun getWordBeforeCursor(): String
    fun commitRawText(text: String)
    fun setComposingWord(word: String)
    fun finishComposing()
    fun deleteBackspace(count: Int = 1)
    fun sendEnterAction()
    fun sendSticker(sticker: StickerItem)
    fun switchToNextSystemKeyboard()
    fun requestMicPermission()
    fun canSwitchSystemIme(): Boolean
    fun isPasswordField(): Boolean
}
