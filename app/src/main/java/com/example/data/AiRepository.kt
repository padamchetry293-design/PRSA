package com.example.data

import android.graphics.Bitmap
import kotlinx.coroutines.delay

/**
 * Coordinates normalized to [0f..1f] relative to the displayed image bounds.
 */
data class PointTarget(
    val xFraction: Float,
    val yFraction: Float,
    val radiusFraction: Float = 0.14f,
    val regionLabel: String = "Selected Area"
)

data class LiveTranscriptLine(
    val speaker: String, // "YOU" or "LIVE_SAMPLE"
    val text: String,
    val isSampleNotice: Boolean = false
)

data class AiEditRequest(
    val sourceBitmap: Bitmap,
    val target: PointTarget,
    val voiceInstruction: String,
    val editMode: String // "REPLACE", "RECOLOR", "ANNOTATE", "CLEAN"
)

data class AiEditResponse(
    val previewBitmap: Bitmap,
    val spokenReply: String,
    val planSummary: String,
    val isSampleResponse: Boolean = true,
    val noticeMessage: String = AiRepository.FIREBASE_REQUIRED_NOTICE
)

/**
 * Single AI gateway interface covering Gemini Live API voice guidance and
 * Nano Banana point-based image editing.
 *
 * When Firebase setup is enabled later, replace PlaceholderAiRepository with a
 * Firebase AI Logic implementation (gemini-4-hydrogen / gemini-nano-banana-2.1).
 */
interface AiRepository {
    val isCloudConnected: Boolean

    suspend fun interpretPointedRegion(
        target: PointTarget,
        userQuery: String
    ): LiveTranscriptLine

    suspend fun editImageAtPoint(request: AiEditRequest): AiEditResponse

    companion object {
        const val FIREBASE_REQUIRED_NOTICE =
            "AI features require Firebase. Connect Firebase AI Logic to enable live Gemini voice and Nano Banana edits. This output is a clearly labeled sample preview."
    }
}

/**
 * Offline placeholder implementation used when the user declined Firebase setup.
 * Makes zero network calls and contains zero API keys.
 */
class PlaceholderAiRepository : AiRepository {
    override val isCloudConnected: Boolean = false

    override suspend fun interpretPointedRegion(
        target: PointTarget,
        userQuery: String
    ): LiveTranscriptLine {
        delay(550L)
        val xPct = (target.xFraction * 100).toInt()
        val yPct = (target.yFraction * 100).toInt()
        val cleanQuery = userQuery.trim().ifBlank { "Describe this spot" }
        return LiveTranscriptLine(
            speaker = "LIVE_SAMPLE",
            text = "[Sample Preview — Firebase Required] Pointed at ${target.regionLabel} ($xPct%, $yPct%). " +
                "Live API would listen to \"$cleanQuery\" and queue a targeted Nano Banana edit right on that region.",
            isSampleNotice = true
        )
    }

    override suspend fun editImageAtPoint(request: AiEditRequest): AiEditResponse {
        delay(950L)
        val xPct = (request.target.xFraction * 100).toInt()
        val yPct = (request.target.yFraction * 100).toInt()
        val cleanCmd = request.voiceInstruction.trim().ifBlank { "Apply visual edit at selected spot" }

        val previewBitmap = ImageStorageHelper.renderLabeledSamplePreview(
            source = request.sourceBitmap,
            pinXFraction = request.target.xFraction,
            pinYFraction = request.target.yFraction,
            regionRadiusFraction = request.target.radiusFraction,
            instruction = cleanCmd,
            regionLabel = request.target.regionLabel
        )

        return AiEditResponse(
            previewBitmap = previewBitmap,
            spokenReply = "[Sample Preview] Marked ${request.target.regionLabel} ($xPct%, $yPct%) with mode " +
                "${request.editMode} for instruction: \"$cleanCmd\". Enable Firebase AI Logic to generate real Nano Banana pixels.",
            planSummary = "Sample Nano Banana Mask: center=($xPct%, $yPct%), radius=${(request.target.radiusFraction * 100).toInt()}%, mode=${request.editMode}",
            isSampleResponse = true,
            noticeMessage = AiRepository.FIREBASE_REQUIRED_NOTICE
        )
    }
}
