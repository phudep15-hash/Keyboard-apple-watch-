package com.example

import com.example.keyboard.VietnameseTelexEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun telexTypingProducesAccurateVietnamese() {
        var word = ""
        for (ch in "tieengs") {
            word = VietnameseTelexEngine.applyTelexKey(word, ch)
        }
        assertEquals("tiếng", word)

        var word2 = ""
        for (ch in "vieetj") {
            word2 = VietnameseTelexEngine.applyTelexKey(word2, ch)
        }
        assertEquals("việt", word2)

        var word3 = ""
        for (ch in "dduwowcj") {
            word3 = VietnameseTelexEngine.applyTelexKey(word3, ch)
        }
        assertEquals("được", word3)
    }

    @Test
    fun telexDoubleKeyUndoWorks() {
        var word = ""
        for (ch in "aaa") {
            word = VietnameseTelexEngine.applyTelexKey(word, ch)
        }
        assertEquals("aa", word)

        var toneUndo = ""
        for (ch in "ass") {
            toneUndo = VietnameseTelexEngine.applyTelexKey(toneUndo, ch)
        }
        assertEquals("as", toneUndo)
    }
}
