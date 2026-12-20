package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

object ImageStorageHelper {
    private const val DIR_NAME = "prsa_proofs"

    suspend fun saveBitmapToInternal(
        context: Context,
        bitmap: Bitmap,
        prefix: String
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val file = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    suspend fun saveUriToInternal(
        context: Context,
        uri: Uri,
        prefix: String,
        maxDimension: Int = 1280
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeSampledBitmapFromUri(context, uri, maxDimension) ?: return@runCatching null
            saveBitmapToInternal(context, bitmap, prefix)
        }.getOrNull()
    }

    fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1280
    ): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        }.getOrNull()
    }

    fun loadBitmapFromFile(path: String?, maxDimension: Int = 1024): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        }.getOrNull()
    }

    fun loadBitmapFromDrawable(context: Context, resId: Int, maxDimension: Int = 1280): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
            val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
        }.getOrNull()
    }

    /**
     * Generates a clearly labeled visual preview showing the exact pointed region
     * and requested Nano Banana edit instruction (used ONLY by PlaceholderAiRepository
     * while Firebase AI Logic is not enabled).
     */
    fun renderLabeledSamplePreview(
        source: Bitmap,
        pinXFraction: Float,
        pinYFraction: Float,
        regionRadiusFraction: Float,
        instruction: String,
        regionLabel: String
    ): Bitmap {
        val copy = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(copy)
        val w = copy.width.toFloat()
        val h = copy.height.toFloat()
        val cx = (pinXFraction.coerceIn(0.05f, 0.95f)) * w
        val cy = (pinYFraction.coerceIn(0.05f, 0.95f)) * h
        val radius = max(36f, min(w, h) * regionRadiusFraction.coerceIn(0.08f, 0.30f))

        // Subtle cyan highlight halo around pointed target
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 0, 198, 255)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, haloPaint)

        // Dashed target ring
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            style = Paint.Style.STROKE
            strokeWidth = max(4f, min(w, h) * 0.006f)
            pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
        }
        canvas.drawCircle(cx, cy, radius, ringPaint)

        // Banner bar clearly labeling this as a sample placeholder preview
        val barHeight = max(68f, h * 0.11f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 6, 30, 82)
        }
        canvas.drawRect(0f, h - barHeight, w, h, barPaint)

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 212, 255)
        }
        canvas.drawRect(0f, h - barHeight, w, h - barHeight + 4f, accentPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(125, 240, 255)
            textSize = max(20f, h * 0.032f)
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = max(18f, h * 0.028f)
        }
        val clippedCmd = if (instruction.length > 52) instruction.take(49) + "..." else instruction
        canvas.drawText(
            "SAMPLE PREVIEW (FIREBASE REQUIRED) • $regionLabel",
            22f,
            h - barHeight + titlePaint.textSize + 12f,
            titlePaint
        )
        canvas.drawText(
            "Target Edit: \"$clippedCmd\"",
            22f,
            h - 18f,
            bodyPaint
        )

        // Floating pill tag near pin
        val pillText = "POINT (${(pinXFraction * 100).toInt()}%, ${(pinYFraction * 100).toInt()}%)"
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 11, 78, 216)
        }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = max(16f, h * 0.024f)
            isFakeBoldText = true
        }
        val textWidth = pillTextPaint.measureText(pillText)
        val pillLeft = (cx - textWidth / 2f - 16f).coerceIn(12f, w - textWidth - 44f)
        val pillTop = (cy - radius - 42f).coerceIn(12f, h - barHeight - 48f)
        canvas.drawRoundRect(
            RectF(pillLeft, pillTop, pillLeft + textWidth + 32f, pillTop + 34f),
            17f,
            17f,
            pillPaint
        )
        canvas.drawText(pillText, pillLeft + 16f, pillTop + 24f, pillTextPaint)

        return copy
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        while (width / sample > maxDim || height / sample > maxDim) {
            sample *= 2
        }
        return sample
    }
}
