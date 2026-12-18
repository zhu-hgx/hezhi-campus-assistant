package com.hezhi.assistant.timetable

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max

data class OcrRaw(
    val lines: List<OcrLine>,
    val rawText: String,
    val width: Int,
    val height: Int,
)

/**
 * ML Kit 中文文字识别。识别结果保留每行文字与像素坐标，交给版面解析器。
 * 第一遍失败或抽取不完整时，可在 [TimetableImporter] 中用预处理后的二值图重跑。
 */
object TimetableOcr {
    private val options = ChineseTextRecognizerOptions.Builder().build()

    suspend fun recognize(bitmap: Bitmap): OcrRaw {
        val recognizer = TextRecognition.getClient(options)
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val text = suspendCancellableCoroutine<com.google.mlkit.vision.text.Text> { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { result -> if (cont.isActive) cont.resume(result) }
                    .addOnFailureListener { error -> if (cont.isActive) cont.resumeWithException(error) }
            }
            val lines = text.textBlocks
                .flatMap { it.lines }
                .mapNotNull { line ->
                    val box = line.boundingBox ?: return@mapNotNull null
                    if (line.text.isBlank()) return@mapNotNull null
                    OcrLine(
                        text = line.text,
                        left = box.left,
                        top = box.top,
                        right = box.right,
                        bottom = box.bottom,
                        confidence = line.confidence.coerceIn(0f, 1f),
                    )
                }
                .sortedWith(compareBy<OcrLine> { it.top }.thenBy { it.left })
            return OcrRaw(
                lines = lines,
                rawText = lines.joinToString("\n") { it.text },
                width = bitmap.width,
                height = bitmap.height,
            )
        } finally {
            runCatching { recognizer.close() }
        }
    }

    /**
     * 预处理：灰度化 → 自动判断深浅底 → 阈值二值化，必要时放大到 1600px 长边。
     * 用于 OCR 原文为空或字段抽取失败后的重试。
     */
    fun preprocess(source: Bitmap): Bitmap {
        val maxDim = max(source.width, source.height)
        val scale = when {
            maxDim < 1200 -> 1600f / maxDim
            maxDim > 2400 -> 2000f / maxDim
            else -> 1f
        }
        val bitmap = if (scale != 1f) {
            val w = (source.width * scale).toInt().coerceAtLeast(1)
            val h = (source.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, w, h, true)
        } else source

        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        var sumLum = 0L
        for (px in pixels) {
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            sumLum += (299 * r + 587 * g + 114 * b) / 1000
        }
        val mean = if (pixels.isEmpty()) 255.0 else sumLum.toDouble() / pixels.size
        val darkBackground = mean < 128.0
        for (i in pixels.indices) {
            val px = pixels[i]
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val lum = (299 * r + 587 * g + 114 * b) / 1000
            val black = if (!darkBackground) lum < 172 else lum > 96
            pixels[i] = if (black) Color.BLACK else Color.WHITE
        }
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, width, 0, 0, width, height)
        return out
    }
}
