package com.example.keyboard

/**
 * Standard Vietnamese Telex engine with double-key undo, smart tone placement,
 * vowel diacritic popups, and quick Vietnamese word suggestions.
 */
object VietnameseTelexEngine {

    enum class Tone(val index: Int) {
        NONE(0),
        ACUTE(1),   // sắc (s)
        GRAVE(2),   // huyền (f)
        HOOK(3),    // hỏi (r)
        TILDE(4),   // ngã (x)
        DOT(5)      // nặng (j)
    }

    private data class VowelFamily(
        val base: Char,
        val variants: List<Char> // [none, acute, grave, hook, tilde, dot]
    )

    private val vowelFamilies = listOf(
        VowelFamily('a', listOf('a', 'á', 'à', 'ả', 'ã', 'ạ')),
        VowelFamily('ă', listOf('ă', 'ắ', 'ằ', 'ẳ', 'ẵ', 'ặ')),
        VowelFamily('â', listOf('â', 'ấ', 'ầ', 'ẩ', 'ẫ', 'ậ')),
        VowelFamily('e', listOf('e', 'é', 'è', 'ẻ', 'ẽ', 'ẹ')),
        VowelFamily('ê', listOf('ê', 'ế', 'ề', 'ể', 'ễ', 'ệ')),
        VowelFamily('i', listOf('i', 'í', 'ì', 'ỉ', 'ĩ', 'ị')),
        VowelFamily('o', listOf('o', 'ó', 'ò', 'ỏ', 'õ', 'ọ')),
        VowelFamily('ô', listOf('ô', 'ố', 'ồ', 'ổ', 'ỗ', 'ộ')),
        VowelFamily('ơ', listOf('ơ', 'ớ', 'ờ', 'ở', 'ỡ', 'ợ')),
        VowelFamily('u', listOf('u', 'ú', 'ù', 'ủ', 'ũ', 'ụ')),
        VowelFamily('ư', listOf('ư', 'ứ', 'ừ', 'ử', 'ữ', 'ự')),
        VowelFamily('y', listOf('y', 'ý', 'ỳ', 'ỷ', 'ỹ', 'ỵ'))
    )

    private val charToFamilyAndTone: Map<Char, Pair<VowelFamily, Tone>> = buildMap {
        for (family in vowelFamilies) {
            family.variants.forEachIndexed { idx, ch ->
                val tone = Tone.entries[idx]
                put(ch, family to tone)
                put(ch.uppercaseChar(), family to tone)
            }
        }
    }

    val longPressDiacritics: Map<Char, List<String>> = mapOf(
        'a' to listOf("á", "à", "ả", "ã", "ạ", "ă", "ắ", "ằ", "ẳ", "ẵ", "ặ", "â", "ấ", "ầ", "ẩ", "ẫ", "ậ"),
        'e' to listOf("é", "è", "ẻ", "ẽ", "ẹ", "ê", "ế", "ề", "ể", "ễ", "ệ"),
        'i' to listOf("í", "ì", "ỉ", "ĩ", "ị"),
        'o' to listOf("ó", "ò", "ỏ", "õ", "ọ", "ô", "ố", "ồ", "ổ", "ỗ", "ộ", "ơ", "ớ", "ờ", "ở", "ỡ", "ợ"),
        'u' to listOf("ú", "ù", "ủ", "ũ", "ụ", "ư", "ứ", "ừ", "ử", "ữ", "ự"),
        'y' to listOf("ý", "ỳ", "ỷ", "ỹ", "ỵ"),
        'd' to listOf("đ")
    )

    private val commonVietnameseWords = listOf(
        "xin", "chào", "cảm", "ơn", "bạn", "mình", "không", "được", "rồi", "nhé",
        "nha", "vâng", "dạ", "tốt", "lắm", "quá", "thích", "yêu", "thương", "nhớ",
        "đang", "làm", "gì", "đấy", "vậy", "thế", "nào", "đâu", "sao", "khi",
        "này", "kia", "đó", "luôn", "ngay", "nhanh", "chờ", "đợi", "chút", "xíu",
        "hôm", "nay", "mai", "ngày", "giờ", "phút", "sáng", "trưa", "chiều", "tối",
        "ngủ", "ngon", "ăn", "cơm", "uống", "nước", "trà", "cà", "phê", "về",
        "nhà", "đi", "chơi", "học", "việc", "họp", "xong", "chưa", "ok", "oke",
        "tiếng", "việt", "anh", "em", "ông", "bà", "cô", "chú", "bác", "chị",
        "chúc", "mừng", "sinh", "nhật", "hạnh", "phúc", "bình", "an", "mạnh", "khỏe",
        "tuyệt", "vời", "chuẩn", "đúng", "sai", "biết", "hiểu", "nghe", "nói", "viết"
    )

    fun isWordChar(ch: Char): Boolean {
        if (ch.isLetter()) return true
        return ch.lowercaseChar() in charToFamilyAndTone || ch == 'đ' || ch == 'Đ'
    }

    /**
     * Applies a single typed character onto the current composing word using Vietnamese Telex rules.
     * Returns the updated word (or raw appended word if no Telex transformation matched).
     */
    fun applyTelexKey(currentWord: String, keyChar: Char): String {
        if (currentWord.isEmpty()) {
            return if (keyChar.lowercaseChar() == 'w') {
                // Quick-Telex 'w' at start stays 'w' unless user wants 'ư' via 'uw'; keep 'w' for bilingual friendliness
                keyChar.toString()
            } else {
                keyChar.toString()
            }
        }

        val lower = keyChar.lowercaseChar()
        val isUpper = keyChar.isUpperCase()

        // 1. Check double 'd' -> 'đ' or undo 'đ' + 'd' -> 'dd'
        if (lower == 'd') {
            val last = currentWord.last()
            if (last == 'd' || last == 'D') {
                val replacement = if (last.isUpperCase()) 'Đ' else 'đ'
                return currentWord.dropLast(1) + replacement
            }
            if (last == 'đ' || last == 'Đ') {
                val base = if (last.isUpperCase()) "D" else "d"
                val extra = if (isUpper) "D" else "d"
                return currentWord.dropLast(1) + base + extra
            }
            // Also check leading d in word like "d...d" (e.g. "di" + d -> "đi", or keep simple standard Telex at word start)
            if (currentWord.first() == 'd' || currentWord.first() == 'D') {
                val firstUpper = currentWord.first().isUpperCase()
                val rest = currentWord.drop(1)
                if (rest.all { it.isLetter() } && rest.length <= 4 && !rest.contains('d', ignoreCase = true)) {
                    val dChar = if (firstUpper) 'Đ' else 'đ'
                    return dChar + rest
                }
            }
            if (currentWord.first() == 'đ' || currentWord.first() == 'Đ') {
                val firstUpper = currentWord.first().isUpperCase()
                val base = if (firstUpper) 'D' else 'd'
                val extra = if (isUpper) 'D' else 'd'
                return base + currentWord.drop(1) + extra
            }
        }

        // 2. Vowel shape modifiers: a->â, e->ê, o->ô, w->ă/ơ/ư
        when (lower) {
            'a' -> transformVowelShape(currentWord, 'a', 'â', keyChar)?.let { return it }
            'e' -> transformVowelShape(currentWord, 'e', 'ê', keyChar)?.let { return it }
            'o' -> transformVowelShape(currentWord, 'o', 'ô', keyChar)?.let { return it }
            'w' -> {
                transformWModifier(currentWord, keyChar)?.let { return it }
            }
        }

        // 3. Tone marks: s, f, r, x, j, z
        val targetTone = when (lower) {
            's' -> Tone.ACUTE
            'f' -> Tone.GRAVE
            'r' -> Tone.HOOK
            'x' -> Tone.TILDE
            'j' -> Tone.DOT
            'z' -> Tone.NONE
            else -> null
        }

        if (targetTone != null) {
            applyToneToWord(currentWord, targetTone, keyChar)?.let { return it }
        }

        return currentWord + keyChar
    }

    /**
     * Applies a standalone diacritic key from Draw mode quick-bar onto the last letter.
     */
    fun applyQuickDiacritic(word: String, symbol: String): String {
        if (word.isEmpty()) return word
        return when (symbol) {
            "´" -> applyToneToWord(word, Tone.ACUTE, 's') ?: word
            "`" -> applyToneToWord(word, Tone.GRAVE, 'f') ?: word
            "̉" -> applyToneToWord(word, Tone.HOOK, 'r') ?: word
            "˜" -> applyToneToWord(word, Tone.TILDE, 'x') ?: word
            "." -> applyToneToWord(word, Tone.DOT, 'j') ?: word
            "^" -> {
                transformVowelShape(word, 'a', 'â', 'a')
                    ?: transformVowelShape(word, 'e', 'ê', 'e')
                    ?: transformVowelShape(word, 'o', 'ô', 'o')
                    ?: word
            }
            "˘" -> transformWModifier(word, 'w') ?: word
            "đ" -> {
                val last = word.last()
                if (last.lowercaseChar() == 'd') {
                    word.dropLast(1) + if (last.isUpperCase()) 'Đ' else 'đ'
                } else word + "đ"
            }
            else -> word
        }
    }

    private fun transformVowelShape(
        word: String,
        plainBase: Char,
        targetBase: Char,
        rawKey: Char
    ): String? {
        val idx = findLastVowelIndexMatching(word) { it.base == plainBase || it.base == targetBase }
            ?: return null
        val ch = word[idx]
        val (family, tone) = charToFamilyAndTone[ch] ?: return null
        val isUpper = ch.isUpperCase()

        return if (family.base == plainBase) {
            val newFamily = vowelFamilies.first { it.base == targetBase }
            val newChar = newFamily.variants[tone.index].let { if (isUpper) it.uppercaseChar() else it }
            word.replaceRange(idx, idx + 1, newChar.toString())
        } else {
            // Undo: â + a -> aa
            val newFamily = vowelFamilies.first { it.base == plainBase }
            val newChar = newFamily.variants[tone.index].let { if (isUpper) it.uppercaseChar() else it }
            word.replaceRange(idx, idx + 1, newChar.toString()) + rawKey
        }
    }

    private fun transformWModifier(word: String, rawKey: Char): String? {
        // Special handling for "uo" -> "ươ"
        val lowerWord = word.lowercase()
        val uoIdx = lowerWord.lastIndexOf("uo")
        if (uoIdx >= 0 && uoIdx >= word.length - 4) {
            val uCh = word[uoIdx]
            val oCh = word[uoIdx + 1]
            val (_, uTone) = charToFamilyAndTone[uCh] ?: return null
            val (_, oTone) = charToFamilyAndTone[oCh] ?: return null
            val newU = vowelFamilies.first { it.base == 'ư' }.variants[uTone.index]
                .let { if (uCh.isUpperCase()) it.uppercaseChar() else it }
            val newO = vowelFamilies.first { it.base == 'ơ' }.variants[oTone.index]
                .let { if (oCh.isUpperCase()) it.uppercaseChar() else it }
            return word.substring(0, uoIdx) + newU + newO + word.substring(uoIdx + 2)
        }

        val idx = findLastVowelIndexMatching(word) {
            it.base in setOf('a', 'ă', 'o', 'ơ', 'u', 'ư')
        } ?: return null

        val ch = word[idx]
        val (family, tone) = charToFamilyAndTone[ch] ?: return null
        val isUpper = ch.isUpperCase()

        val toggledBase = when (family.base) {
            'a' -> 'ă'
            'ă' -> 'a'
            'o' -> 'ơ'
            'ơ' -> 'o'
            'u' -> 'ư'
            'ư' -> 'u'
            else -> return null
        }

        val isUndo = family.base in setOf('ă', 'ơ', 'ư')
        val newFamily = vowelFamilies.first { it.base == toggledBase }
        val newChar = newFamily.variants[tone.index].let { if (isUpper) it.uppercaseChar() else it }
        val updated = word.replaceRange(idx, idx + 1, newChar.toString())
        return if (isUndo) updated + rawKey else updated
    }

    private fun applyToneToWord(word: String, tone: Tone, rawKey: Char): String? {
        val vowelIdx = findMainToneVowelIndex(word) ?: return null
        val ch = word[vowelIdx]
        val (family, existingTone) = charToFamilyAndTone[ch] ?: return null
        val isUpper = ch.isUpperCase()

        // Remove any tone from all other vowels first
        val stripped = stripTonesFromWord(word)
        val targetCh = stripped[vowelIdx]
        val (targetFamily, _) = charToFamilyAndTone[targetCh] ?: return null

        if (tone == Tone.NONE) {
            return if (existingTone != Tone.NONE) stripped else word + rawKey
        }

        return if (existingTone == tone) {
            // Double-press same tone key undoes the tone and appends rawKey
            stripped + rawKey
        } else {
            val accented = targetFamily.variants[tone.index]
                .let { if (isUpper) it.uppercaseChar() else it }
            stripped.replaceRange(vowelIdx, vowelIdx + 1, accented.toString())
        }
    }

    private fun stripTonesFromWord(word: String): String {
        return buildString {
            for (ch in word) {
                val pair = charToFamilyAndTone[ch]
                if (pair != null) {
                    val baseCh = pair.first.variants[0]
                    append(if (ch.isUpperCase()) baseCh.uppercaseChar() else baseCh)
                } else {
                    append(ch)
                }
            }
        }
    }

    private fun findLastVowelIndexMatching(word: String, predicate: (VowelFamily) -> Boolean): Int? {
        for (i in word.lastIndex downTo 0) {
            val pair = charToFamilyAndTone[word[i]] ?: continue
            if (predicate(pair.first)) return i
        }
        return null
    }

    /**
     * Determines the Vietnamese vowel position that should receive the tone mark.
     */
    private fun findMainToneVowelIndex(word: String): Int? {
        val vowelIndices = mutableListOf<Int>()
        for (i in word.indices) {
            if (word[i] in charToFamilyAndTone) {
                vowelIndices.add(i)
            }
        }
        if (vowelIndices.isEmpty()) return null

        // Handle "qu..." and "gi..." onsets when followed by another vowel
        val lower = word.lowercase()
        val effectiveIndices = vowelIndices.toMutableList()
        if (effectiveIndices.size >= 2) {
            val firstIdx = effectiveIndices.first()
            if (firstIdx > 0 && lower[firstIdx - 1] == 'q' && lower[firstIdx] == 'u') {
                effectiveIndices.removeAt(0)
            } else if (firstIdx > 0 && lower[firstIdx - 1] == 'g' && lower[firstIdx] == 'i') {
                effectiveIndices.removeAt(0)
            }
        }

        if (effectiveIndices.isEmpty()) return vowelIndices.first()
        if (effectiveIndices.size == 1) return effectiveIndices.first()

        // Priority to shaped vowels (â, ê, ô, ă, ơ, ư); if two shaped vowels (e.g. ươ), choose last shaped
        val shaped = effectiveIndices.filter { idx ->
            val base = charToFamilyAndTone[word[idx]]?.first?.base
            base in setOf('â', 'ê', 'ô', 'ă', 'ơ', 'ư')
        }
        if (shaped.isNotEmpty()) return shaped.last()

        if (effectiveIndices.size >= 3) {
            return effectiveIndices[1]
        }

        // Two plain vowels
        val i1 = effectiveIndices[0]
        val i2 = effectiveIndices[1]
        val pairStr = "${lower[i1]}${lower[i2]}"
        val hasTrailingConsonant = i2 < word.lastIndex
        return if (hasTrailingConsonant || pairStr in setOf("oa", "oe", "uy")) {
            i2
        } else {
            i1
        }
    }

    fun getSuggestions(currentWord: String): List<String> {
        if (currentWord.isBlank()) {
            return listOf("Xin chào", "Cảm ơn", "OK nhé", "Đợi xíu")
        }
        val lower = currentWord.lowercase()
        val matches = commonVietnameseWords
            .filter { it.startsWith(lower) && it != lower }
            .take(3)
        val preserved = if (currentWord.first().isUpperCase()) {
            matches.map { it.replaceFirstChar { c -> c.uppercaseChar() } }
        } else {
            matches
        }
        return (listOf(currentWord) + preserved).distinct().take(4)
    }
}
