package com.example.keyboard

import com.google.mlkit.common.MlKitException
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink
import com.google.mlkit.vision.digitalink.recognition.RecognitionContext
import com.google.mlkit.vision.digitalink.recognition.WritingArea
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.hypot

data class InkPoint(
    val x: Float,
    val y: Float,
    val t: Long
)

sealed class HandwritingModelState {
    data object Checking : HandwritingModelState()
    data object Downloading : HandwritingModelState()
    data object Ready : HandwritingModelState()
    data class Fallback(val message: String) : HandwritingModelState()
}

/**
 * Dual-layer Vietnamese handwriting recognizer:
 * 1) Primary: Google ML Kit Digital Ink Recognition ("vi" language model) for single chars & full words with dấu tiếng Việt.
 * 2) Instant on-device geometric stroke recognizer when offline or while the ML Kit model is still downloading.
 */
class HandwritingEngine {

    private val _modelState = MutableStateFlow<HandwritingModelState>(HandwritingModelState.Checking)
    val modelState: StateFlow<HandwritingModelState> = _modelState.asStateFlow()

    private var model: DigitalInkRecognitionModel? = null
    private var recognizer: DigitalInkRecognizer? = null
    private var isModelDownloaded = false

    init {
        initModel()
    }

    fun initModel() {
        val identifier = try {
            DigitalInkRecognitionModelIdentifier.fromLanguageTag("vi")
        } catch (_: MlKitException) {
            null
        }
        if (identifier == null) {
            _modelState.value = HandwritingModelState.Fallback("Dùng nhận diện nét nhanh")
            return
        }

        val builtModel = DigitalInkRecognitionModel.builder(identifier).build()
        model = builtModel
        recognizer = DigitalInkRecognition.getClient(
            DigitalInkRecognizerOptions.builder(builtModel).build()
        )

        val remoteModelManager = RemoteModelManager.getInstance()
        remoteModelManager.isModelDownloaded(builtModel)
            .addOnSuccessListener { downloaded ->
                if (downloaded) {
                    isModelDownloaded = true
                    _modelState.value = HandwritingModelState.Ready
                } else {
                    _modelState.value = HandwritingModelState.Downloading
                    remoteModelManager.download(builtModel, DownloadConditions.Builder().build())
                        .addOnSuccessListener {
                            isModelDownloaded = true
                            _modelState.value = HandwritingModelState.Ready
                        }
                        .addOnFailureListener {
                            isModelDownloaded = false
                            _modelState.value = HandwritingModelState.Fallback("Ngoại tuyến • Nhận diện nhanh")
                        }
                }
            }
            .addOnFailureListener {
                _modelState.value = HandwritingModelState.Fallback("Nhận diện nét nhanh")
            }
    }

    fun recognize(
        strokes: List<List<InkPoint>>,
        canvasWidth: Float,
        canvasHeight: Float,
        granularity: DrawGranularity,
        preContext: String,
        onResult: (List<String>) -> Unit
    ) {
        if (strokes.isEmpty()) {
            onResult(emptyList())
            return
        }

        val currentRecognizer = recognizer
        if (isModelDownloaded && currentRecognizer != null) {
            val inkBuilder = Ink.builder()
            for (stroke in strokes) {
                if (stroke.isEmpty()) continue
                val strokeBuilder = Ink.Stroke.builder()
                for (pt in stroke) {
                    strokeBuilder.addPoint(Ink.Point.create(pt.x, pt.y, pt.t))
                }
                inkBuilder.addStroke(strokeBuilder.build())
            }
            val ink = inkBuilder.build()
            val context = RecognitionContext.builder()
                .setWritingArea(WritingArea(canvasWidth.coerceAtLeast(100f), canvasHeight.coerceAtLeast(100f)))
                .setPreContext(preContext.takeLast(20))
                .build()

            currentRecognizer.recognize(ink, context)
                .addOnSuccessListener { result ->
                    val raw = result.candidates.mapNotNull { it.text.trim().takeIf { s -> s.isNotEmpty() } }
                    val filtered = if (granularity == DrawGranularity.CHAR) {
                        raw.map { candidate ->
                            if (candidate.length > 1) candidate.first().toString() else candidate
                        }.distinct()
                    } else {
                        raw.distinct()
                    }
                    if (filtered.isNotEmpty()) {
                        onResult(filtered.take(4))
                    } else {
                        onResult(fallbackRecognize(strokes))
                    }
                }
                .addOnFailureListener {
                    onResult(fallbackRecognize(strokes))
                }
        } else {
            onResult(fallbackRecognize(strokes))
        }
    }

    fun close() {
        try {
            recognizer?.close()
        } catch (_: Exception) {
        }
    }

    /**
     * Lightweight offline heuristic recognizer so drawing works immediately even without ML Kit model cached.
     */
    private fun fallbackRecognize(strokes: List<List<InkPoint>>): List<String> {
        val mainStroke = strokes.maxByOrNull { it.size } ?: return emptyList()
        if (mainStroke.size < 2) return listOf(".")

        val allPoints = strokes.flatten()
        val minX = allPoints.minOf { it.x }
        val maxX = allPoints.maxOf { it.x }
        val minY = allPoints.minOf { it.y }
        val maxY = allPoints.maxOf { it.y }
        val width = (maxX - minX).coerceAtLeast(1f)
        val height = (maxY - minY).coerceAtLeast(1f)
        val aspect = width / height

        val start = mainStroke.first()
        val end = mainStroke.last()
        val closedDistance = hypot(end.x - start.x, end.y - start.y)
        val isClosed = closedDistance < maxOf(width, height) * 0.35f

        val mainMinY = mainStroke.minOf { it.y }
        val hasTopMark = strokes.any { s ->
            s !== mainStroke && s.maxOf { it.y } < mainMinY + height * 0.25f
        }

        val dx = end.x - start.x
        val dy = end.y - start.y

        return when {
            strokes.size == 1 && aspect < 0.32f && abs(dy) > abs(dx) -> listOf("i", "l", "1", "í")
            strokes.size == 1 && aspect > 2.4f && abs(dx) > abs(dy) -> listOf("-", " ", "t", "đ")
            isClosed && aspect in 0.65f..1.45f -> {
                if (hasTopMark) listOf("ô", "ơ", "ó", "ò") else listOf("o", "a", "ơ", "ô")
            }
            aspect < 0.7f && strokes.size >= 2 && hasTopMark -> listOf("đ", "t", "i", "á")
            dy > 0 && abs(dx) < width * 0.4f -> listOf("l", "t", "h", "n")
            start.y < end.y && end.x > start.x && strokes.size == 1 -> listOf("c", "e", "a", "u")
            else -> listOf("a", "e", "n", "m")
        }
    }
}
