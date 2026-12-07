package com.example.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

data class StickerItem(
    val id: String,
    val label: String,
    val emoji: String,
    val accentColorInt: Int,
    val fallbackText: String
)

object StickerCatalog {

    val stickers: List<StickerItem> = listOf(
        StickerItem("hi", "Xin chào", "👋", 0xFF0A84FF.toInt(), "👋 Xin chào!"),
        StickerItem("thanks", "Cảm ơn", "🙏", 0xFF30D158.toInt(), "🙏 Cảm ơn nhé!"),
        StickerItem("ok", "OK la", "👌", 0xFF5AC8FA.toInt(), "👌 OK la!"),
        StickerItem("love", "Yêu quá", "❤️", 0xFFFF453A.toInt(), "❤️ Yêu quá!"),
        StickerItem("laugh", "Cười xỉu", "😂", 0xFFFFD60A.toInt(), "😂 Cười xỉu!"),
        StickerItem("sleepy", "Buồn ngủ", "😴", 0xFFBF5AF2.toInt(), "😴 Buồn ngủ quá..."),
        StickerItem("hehe", "Hihi", "🤭", 0xFFFF9F0A.toInt(), "🤭 Hihi!"),
        StickerItem("bye", "Tạm biệt", "✌️", 0xFF64D2FF.toInt(), "✌️ Tạm biệt nha!"),
        StickerItem("fighting", "Cố lên", "💪", 0xFF30D158.toInt(), "💪 Cố lên nào!"),
        StickerItem("eat", "Ăn cơm", "🍜", 0xFFFF9F0A.toInt(), "🍜 Đi ăn cơm thôi!"),
        StickerItem("goodnight", "Ngủ ngon", "🌙", 0xFF5E5CE6.toInt(), "🌙 Chúc ngủ ngon!"),
        StickerItem("wow", "Bất ngờ", "🤯", 0xFFFF375F.toInt(), "🤯 Ồ wow!"),
        StickerItem("heart", "Thả tim", "🫶", 0xFFFF453A.toInt(), "🫶 Thả tim nè!"),
        StickerItem("verified", "Chuẩn luôn", "💯", 0xFF32D74B.toInt(), "💯 Chuẩn luôn!"),
        StickerItem("coffee", "Cà phê", "☕", 0xFFFF9F0A.toInt(), "☕ Làm ly cà phê nhé!"),
        StickerItem("wait", "Đợi xíu", "⏳", 0xFF5AC8FA.toInt(), "⏳ Đợi mình xíu nha!")
    )

    fun getStickerUri(context: Context, sticker: StickerItem): Uri {
        val dir = File(context.cacheDir, "stickers").apply { mkdirs() }
        val file = File(dir, "sticker_${sticker.id}.png")
        if (!file.exists()) {
            val bitmap = renderStickerBitmap(sticker)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun renderStickerBitmap(sticker: StickerItem): Bitmap {
        val size = 256
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep OLED Watch badge background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF141416.toInt()
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sticker.accentColorInt
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val rect = RectF(10f, 10f, size - 10f, size - 10f)
        canvas.drawRoundRect(rect, 54f, 54f, bgPaint)
        canvas.drawRoundRect(rect, 54f, 54f, borderPaint)

        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 104f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(sticker.emoji, size / 2f, 136f, emojiPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(sticker.label, size / 2f, 206f, labelPaint)
        return bitmap
    }
}
