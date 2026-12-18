package com.hezhi.assistant.timetable

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

data class TimetableImportOutcome(
    val parse: TimetableParseResult,
    val rawText: String,
    val preprocessed: Boolean,
    val imageWidth: Int,
    val imageHeight: Int,
    val error: String? = null,
)

object TimetableImporter {
    suspend fun importFromUri(context: Context, uri: Uri): TimetableImportOutcome {
        val bitmap = withContext(Dispatchers.IO) {
            loadBitmap(context.contentResolver, uri)
        } ?: return TimetableImportOutcome(
            parse = TimetableParseResult(emptyList(), listOf("无法读取图片"), ""),
            rawText = "",
            preprocessed = false,
            imageWidth = 0,
            imageHeight = 0,
            error = "无法读取所选图片，请换一张图片重试",
        )
        return importBitmap(bitmap)
    }

    suspend fun importSample(context: Context): TimetableImportOutcome {
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("samples/timetable_sample.png").use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        } ?: return TimetableImportOutcome(
            parse = TimetableParseResult(emptyList(), listOf("示例图片缺失"), ""),
            rawText = "",
            preprocessed = false,
            imageWidth = 0,
            imageHeight = 0,
            error = "找不到内置示例课表图片",
        )
        return importBitmap(bitmap)
    }

    suspend fun importBitmap(bitmap: Bitmap): TimetableImportOutcome {
        // 课表截图通常文字很小（约 18px 高）。ML Kit 对缩放过小的中文容易把
        // 形近字读错，先放大再识别；提高首次识别质量，减少“字段都在但字错”的情况。
        val ocrBitmap = upscaleForOcr(bitmap)
        val firstOcr = runCatching { TimetableOcr.recognize(ocrBitmap) }.getOrNull()
        val firstParse = TimetableParser.parse(firstOcr?.lines.orEmpty())
        var bestOcr = firstOcr
        var bestParse = firstParse
        var preprocessed = false

        val needsRetry = firstOcr == null ||
            firstOcr.lines.isEmpty() ||
            firstParse.courses.isEmpty() ||
            completeness(firstParse) < 0.999f
        if (needsRetry) {
            val enhanced = TimetableOcr.preprocess(ocrBitmap)
            val secondOcr = runCatching { TimetableOcr.recognize(enhanced) }.getOrNull()
            if (secondOcr != null) {
                val secondParse = TimetableParser.parse(secondOcr.lines)
                if (quality(secondParse) > quality(bestParse)) {
                    bestOcr = secondOcr
                    bestParse = secondParse
                    preprocessed = true
                }
            }
        }

        val raw = bestOcr?.rawText.orEmpty()
        return if (bestOcr == null) {
            TimetableImportOutcome(
                parse = bestParse,
                rawText = raw,
                preprocessed = preprocessed,
                imageWidth = bitmap.width,
                imageHeight = bitmap.height,
                error = "文字识别失败：请检查网络/模型组件，或直接手动录入课程",
            )
        } else {
            TimetableImportOutcome(
                parse = bestParse,
                rawText = raw,
                preprocessed = preprocessed,
                imageWidth = bitmap.width,
                imageHeight = bitmap.height,
            )
        }
    }

    private fun completeness(parse: TimetableParseResult): Float {
        if (parse.courses.isEmpty()) return 0f
        val points = parse.courses.sumOf { c ->
            listOf(
                c.name.isNotBlank(),
                c.weeks.isNotBlank(),
                c.classroom.isNotBlank(),
                c.weekday in 1..7,
                c.startPeriod in 1..14,
                c.endPeriod >= c.startPeriod,
            ).count { it }
        }
        return points.toFloat() / (parse.courses.size * 6)
    }

    private fun quality(parse: TimetableParseResult): Float =
        if (parse.courses.isEmpty()) -1f
        else parse.courses.size * 10f + completeness(parse) * 5f

    private fun upscaleForOcr(bitmap: Bitmap): Bitmap {
        val maxDim = max(bitmap.width, bitmap.height)
        if (maxDim <= 0 || maxDim >= 1400) return bitmap
        val scale = 1600f / maxDim
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return runCatching {
            Bitmap.createScaledBitmap(bitmap, width, height, true)
        }.getOrDefault(bitmap)
    }

    private fun loadBitmap(contentResolver: ContentResolver, uri: Uri): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.isMutableRequired = false
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxDim = max(info.size.width, info.size.height)
                    if (maxDim > 2200) {
                        val scale = 2200f / maxDim
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1),
                        )
                    }
                }
            } else {
                contentResolver.openInputStream(uri)?.use { stream ->
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeStream(stream, null, bounds)
                    val maxDim = max(bounds.outWidth, bounds.outHeight)
                    var sample = 1
                    while (maxDim / sample > 2200) sample *= 2
                    contentResolver.openInputStream(uri)?.use { second ->
                        BitmapFactory.decodeStream(second, null, BitmapFactory.Options().apply {
                            inSampleSize = sample
                        })
                    }
                }
            }
        }.getOrNull()
    }
}
