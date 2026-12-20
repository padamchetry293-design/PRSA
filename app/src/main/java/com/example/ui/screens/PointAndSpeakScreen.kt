package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AiEditHistoryEntity
import com.example.ui.components.FirebaseRequiredNoticeBanner
import com.example.ui.theme.AiCyan
import com.example.ui.theme.PrsaCobalt
import com.example.viewmodel.AiEditUiState
import com.example.viewmodel.PointAiState
import com.example.viewmodel.VoiceSessionState
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun PointAndSpeakScreen(
    state: PointAiState,
    aiHistory: List<AiEditHistoryEntity>,
    onLoadSamplePhoto: (Int, String) -> Unit,
    onLoadPhotoUri: (android.net.Uri) -> Unit,
    onLoadCameraBitmap: (Bitmap) -> Unit,
    onPointChanged: (Float, Float) -> Unit,
    onRadiusChanged: (Float) -> Unit,
    onEditModeChanged: (String) -> Unit,
    onVoiceCommandChanged: (String) -> Unit,
    onVoiceStateChanged: (VoiceSessionState) -> Unit,
    onAskLiveApi: (String) -> Unit,
    onApplyNanoBananaEdit: () -> Unit,
    onToggleBeforeAfter: (Boolean) -> Unit,
    onCompareSplitChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var micStatusNote by remember { mutableStateOf<String?>(null) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onVoiceStateChanged(VoiceSessionState.LISTENING)
                micStatusNote = "Listening... say how to edit the pointed area."
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                onVoiceStateChanged(VoiceSessionState.PROCESSING)
            }

            override fun onError(error: Int) {
                onVoiceStateChanged(VoiceSessionState.IDLE)
                micStatusNote = "Voice capture unavailable right now. Type your instruction below."
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    onVoiceCommandChanged(spoken)
                    onAskLiveApi(spoken)
                    micStatusNote = null
                } else {
                    onVoiceStateChanged(VoiceSessionState.IDLE)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    onVoiceCommandChanged(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    val startVoiceCapture: () -> Unit = {
        if (speechRecognizer == null) {
            micStatusNote = "Device speech service not available. Enter your request in the text box."
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Say how to change the pointed spot")
            }
            runCatching {
                speechRecognizer.startListening(intent)
            }.onFailure {
                onVoiceStateChanged(VoiceSessionState.IDLE)
                micStatusNote = "Could not start microphone. Type your request instead."
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            micStatusNote = "Microphone permission denied. You can still type edit instructions."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onLoadPhotoUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) onLoadCameraBitmap(bitmap)
    }

    val resultBitmap = (state.editUiState as? AiEditUiState.Success)?.response?.previewBitmap
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FirebaseRequiredNoticeBanner()

        // Photo source chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.sourceLabel.contains("Kitchen", ignoreCase = true),
                onClick = { onLoadSamplePhoto(R.drawable.img_sample_villa_kitchen_1797773454894, "Depa Villa Kitchen (Sample)") },
                label = { Text("Villa Kitchen") }
            )
            FilterChip(
                selected = state.sourceLabel.contains("Hob", ignoreCase = true),
                onClick = { onLoadSamplePhoto(R.drawable.img_sample_hob_1797773454359, "Elica Hob Inspection (Sample)") },
                label = { Text("Elica Hob") }
            )
            FilledTonalButton(
                onClick = { cameraLauncher.launch(null) },
                modifier = Modifier.testTag("ai_camera_button")
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Camera")
            }
            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.testTag("ai_gallery_button")
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Gallery")
            }
        }

        // Interactive Point-and-Target Canvas
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0A1228),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, AiCyan.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .testTag("point_editor_canvas")
                        .pointerInput(state.showBeforeAfter, resultBitmap) {
                            detectTapGestures { offset ->
                                if (state.showBeforeAfter && resultBitmap != null) {
                                    onCompareSplitChanged(offset.x / size.width.toFloat())
                                } else {
                                    onPointChanged(
                                        offset.x / size.width.toFloat(),
                                        offset.y / size.height.toFloat()
                                    )
                                }
                            }
                        }
                        .pointerInput(state.showBeforeAfter, resultBitmap) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                if (state.showBeforeAfter && resultBitmap != null) {
                                    onCompareSplitChanged(change.position.x / size.width.toFloat())
                                } else {
                                    onPointChanged(
                                        change.position.x / size.width.toFloat(),
                                        change.position.y / size.height.toFloat()
                                    )
                                }
                            }
                        }
                ) {
                    val src = state.sourceBitmap
                    if (src != null) {
                        if (state.showBeforeAfter && resultBitmap != null) {
                            val srcImg = remember(src) { src.asImageBitmap() }
                            val resImg = remember(resultBitmap) { resultBitmap.asImageBitmap() }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val fullW = size.width.roundToInt()
                                val fullH = size.height.roundToInt()
                                val splitX = (state.compareSplit * size.width).roundToInt().coerceIn(0, fullW)
                                drawImage(image = srcImg, dstSize = IntSize(fullW, fullH))
                                if (splitX < fullW) {
                                    val srcSplitX = (state.compareSplit * resImg.width).roundToInt()
                                        .coerceIn(0, resImg.width)
                                    drawImage(
                                        image = resImg,
                                        srcOffset = IntOffset(srcSplitX, 0),
                                        srcSize = IntSize((resImg.width - srcSplitX).coerceAtLeast(1), resImg.height),
                                        dstOffset = IntOffset(splitX, 0),
                                        dstSize = IntSize((fullW - splitX).coerceAtLeast(1), fullH)
                                    )
                                }
                                drawLine(
                                    color = AiCyan,
                                    start = Offset(splitX.toFloat(), 0f),
                                    end = Offset(splitX.toFloat(), size.height),
                                    strokeWidth = 5f
                                )
                            }
                        } else {
                            Image(
                                bitmap = src.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_selected_photo),
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = state.target.xFraction * size.width
                                val cy = state.target.yFraction * size.height
                                val baseRadius = min(size.width, size.height) * state.target.radiusFraction
                                drawCircle(
                                    color = AiCyan.copy(alpha = 0.2f),
                                    radius = baseRadius * pulseScale,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = AiCyan,
                                    radius = baseRadius,
                                    center = Offset(cx, cy),
                                    style = Stroke(
                                        width = 4f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                    )
                                )
                                drawLine(Color.White, Offset(cx - 18f, cy), Offset(cx + 18f, cy), strokeWidth = 3f)
                                drawLine(Color.White, Offset(cx, cy - 18f), Offset(cx, cy + 18f), strokeWidth = 3f)
                                drawCircle(PrsaCobalt, radius = 7f, center = Offset(cx, cy))
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AiCyan)
                        }
                    }

                    // Overlay chip showing mode & point info
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xCC061E52),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (state.showBeforeAfter && resultBitmap != null) Icons.Filled.Compare else Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = AiCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (state.showBeforeAfter && resultBitmap != null) {
                                    "Drag to compare Before / Sample"
                                } else {
                                    "${state.target.regionLabel} (${(state.target.xFraction * 100).toInt()}%, ${(state.target.yFraction * 100).toInt()}%)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                // Bottom bar under image
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0E1B3A))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tap picture to move pin",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB8D4FF)
                    )
                    if (resultBitmap != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Before/After", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Switch(
                                checked = state.showBeforeAfter,
                                onCheckedChange = onToggleBeforeAfter
                            )
                        }
                    }
                }
            }
        }

        // Target radius slider + edit modes
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Target Circle Size", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${(state.target.radiusFraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = state.target.radiusFraction,
                    onValueChange = onRadiusChanged,
                    valueRange = 0.08f..0.28f,
                    modifier = Modifier.testTag("target_radius_slider")
                )

                Text("Edit Mode", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("REPLACE", "RECOLOR", "ANNOTATE", "CLEAN").forEach { mode ->
                        FilterChip(
                            selected = state.editMode == mode,
                            onClick = { onEditModeChanged(mode) },
                            label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Voice + Text instruction card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Say how to change the pointed spot",
                    style = MaterialTheme.typography.titleSmall
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (state.voiceState == VoiceSessionState.LISTENING) {
                                speechRecognizer?.stopListening()
                                onVoiceStateChanged(VoiceSessionState.IDLE)
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    startVoiceCapture()
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.voiceState == VoiceSessionState.LISTENING) MaterialTheme.colorScheme.error
                                else PrsaCobalt
                            )
                            .testTag("live_voice_mic_button")
                    ) {
                        Icon(
                            imageVector = when (state.voiceState) {
                                VoiceSessionState.LISTENING -> Icons.Filled.GraphicEq
                                VoiceSessionState.PROCESSING -> Icons.Filled.MicOff
                                VoiceSessionState.IDLE -> Icons.Filled.Mic
                            },
                            contentDescription = stringResource(R.string.cd_voice_mic),
                            tint = Color.White
                        )
                    }

                    OutlinedTextField(
                        value = state.voiceCommand,
                        onValueChange = onVoiceCommandChanged,
                        placeholder = { Text("e.g., Swap hob to brushed stainless steel") },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_command_input")
                    )
                }

                if (!micStatusNote.isNullOrBlank()) {
                    Text(
                        text = micStatusNote!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Swap to stainless steel",
                        "Mark dent damage",
                        "Clean background clutter",
                        "Add 60cm cutout guide"
                    ).forEach { prompt ->
                        FilterChip(
                            selected = false,
                            onClick = { onVoiceCommandChanged(prompt) },
                            label = { Text(prompt, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAskLiveApi(state.voiceCommand) },
                        enabled = state.voiceState != VoiceSessionState.PROCESSING,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ask_live_api_button")
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Live Preview")
                    }
                    Button(
                        onClick = onApplyNanoBananaEdit,
                        enabled = state.editUiState !is AiEditUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = PrsaCobalt),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("apply_nano_banana_button")
                    ) {
                        if (state.editUiState is AiEditUiState.Loading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview Edit")
                    }
                }
            }
        }

        // Result error or summary banner
        AnimatedVisibility(visible = state.editUiState is AiEditUiState.Error) {
            val err = (state.editUiState as? AiEditUiState.Error)?.message.orEmpty()
            Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        // Live API Sample Transcript Log
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Live Voice Transcript (Sample Mode)",
                    style = MaterialTheme.typography.titleSmall
                )
                state.transcript.takeLast(5).forEach { line ->
                    val isUser = line.speaker == "YOU"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isUser) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (isUser) "YOU" else "LIVE API SAMPLE (FIREBASE REQUIRED)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (aiHistory.isNotEmpty()) {
            Text("Recent Saved Point Edits", style = MaterialTheme.typography.titleSmall)
            aiHistory.take(4).forEach { entry ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${entry.regionLabel} • ${entry.sourceLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "\"${entry.voiceCommand}\"",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (entry.isSamplePreview) "Sample preview • ${entry.responseSummary}" else entry.responseSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
