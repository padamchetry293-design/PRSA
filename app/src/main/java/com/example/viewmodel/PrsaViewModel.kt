package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AiEditHistoryEntity
import com.example.data.AiEditRequest
import com.example.data.AiEditResponse
import com.example.data.AiRepository
import com.example.data.ImageStorageHelper
import com.example.data.LiveTranscriptLine
import com.example.data.PlaceholderAiRepository
import com.example.data.PointTarget
import com.example.data.PrsaDatabase
import com.example.data.StockItemEntity
import com.example.data.StoreOperationResult
import com.example.data.StorePreferences
import com.example.data.StoreRepository
import com.example.data.TransactionEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val label: String) {
    STOCK("Stock"),
    RECEIVE("Receive"),
    ISSUE("Issue"),
    POINT_AI("Point & AI"),
    HISTORY("History")
}

sealed interface AiEditUiState {
    data object Idle : AiEditUiState
    data object Loading : AiEditUiState
    data class Success(val response: AiEditResponse) : AiEditUiState
    data class Error(val message: String) : AiEditUiState
}

enum class VoiceSessionState {
    IDLE,
    LISTENING,
    PROCESSING
}

data class LockScreenState(
    val isUnlocked: Boolean = false,
    val errorMessage: String? = null,
    val lockedRemainingSeconds: Int = 0
)

data class PointAiState(
    val sourceLabel: String = "Depa Villa Kitchen (Sample)",
    val sourceBitmap: Bitmap? = null,
    val target: PointTarget = PointTarget(
        xFraction = 0.50f,
        yFraction = 0.68f,
        radiusFraction = 0.14f,
        regionLabel = "Gas Hob Area"
    ),
    val editMode: String = "REPLACE",
    val voiceCommand: String = "",
    val voiceState: VoiceSessionState = VoiceSessionState.IDLE,
    val transcript: List<LiveTranscriptLine> = listOf(
        LiveTranscriptLine(
            speaker = "LIVE_SAMPLE",
            text = "Tap any spot on the picture, then tap Speak or type how to change it. (Firebase required for live AI.)",
            isSampleNotice = true
        )
    ),
    val editUiState: AiEditUiState = AiEditUiState.Idle,
    val showBeforeAfter: Boolean = false,
    val compareSplit: Float = 0.5f
)

data class StoreFeedbackEvent(
    val message: String,
    val isError: Boolean = false,
    val triggerWhatsAppAfter: Boolean = false
)

class PrsaViewModel @JvmOverloads constructor(
    application: Application,
    private val aiRepository: AiRepository = PlaceholderAiRepository()
) : AndroidViewModel(application) {

    private val database = PrsaDatabase.getInstance(application)
    val repository = StoreRepository(database.prsaDao(), StorePreferences(application))

    private val _currentTab = MutableStateFlow(AppTab.STOCK)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _lockState = MutableStateFlow(LockScreenState())
    val lockState: StateFlow<LockScreenState> = _lockState.asStateFlow()

    private val _lowStockLimit = MutableStateFlow(repository.preferences.lowStockLimit)
    val lowStockLimit: StateFlow<Int> = _lowStockLimit.asStateFlow()

    private val _whatsAppNumber = MutableStateFlow(repository.preferences.whatsAppAlertNumber)
    val whatsAppNumber: StateFlow<String> = _whatsAppNumber.asStateFlow()

    private val _feedback = MutableStateFlow<StoreFeedbackEvent?>(null)
    val feedback: StateFlow<StoreFeedbackEvent?> = _feedback.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterItemCode = MutableStateFlow("")
    val filterItemCode: StateFlow<String> = _filterItemCode.asStateFlow()

    private val _filterTxType = MutableStateFlow("ALL") // "ALL", "RECEIVED", "ISSUED"
    val filterTxType: StateFlow<String> = _filterTxType.asStateFlow()

    private val _preselectedIssueCode = MutableStateFlow("")
    val preselectedIssueCode: StateFlow<String> = _preselectedIssueCode.asStateFlow()

    private val _pointAiState = MutableStateFlow(PointAiState())
    val pointAiState: StateFlow<PointAiState> = _pointAiState.asStateFlow()

    val stockItems: StateFlow<List<StockItemEntity>> = repository.stockItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockItems: StateFlow<List<StockItemEntity>> = combine(
        stockItems,
        _lowStockLimit
    ) { items, limit ->
        items.filter { it.qty < limit }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions,
        _searchQuery,
        _filterItemCode,
        _filterTxType
    ) { list, query, itemCode, txType ->
        val q = query.trim().lowercase()
        list.filter { tx ->
            val matchesQuery = q.isEmpty() ||
                tx.itemCode.lowercase().contains(q) ||
                tx.itemName.lowercase().contains(q) ||
                tx.dateLabel.lowercase().contains(q) ||
                tx.receiverName.lowercase().contains(q) ||
                tx.supplier.lowercase().contains(q) ||
                tx.dnNo.lowercase().contains(q) ||
                tx.lpoNo.lowercase().contains(q)
            val matchesItem = itemCode.isBlank() || tx.itemCode.equals(itemCode, ignoreCase = true)
            val matchesType = txType == "ALL" || tx.type == txType
            matchesQuery && matchesItem && matchesType
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiHistory: StateFlow<List<AiEditHistoryEntity>> = repository.aiHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.seedInitialStockIfEmpty()
        }
        viewModelScope.launch {
            loadBundledSamplePhoto(R.drawable.img_sample_villa_kitchen_1797773454894, "Depa Villa Kitchen (Sample)")
        }
        viewModelScope.launch {
            while (true) {
                refreshLockoutCountdown()
                delay(1000L)
            }
        }
    }

    private fun refreshLockoutCountdown() {
        val lockUntil = repository.preferences.lockUntilMillis
        val remainingMs = lockUntil - System.currentTimeMillis()
        val remainingSec = if (remainingMs > 0) (remainingMs / 1000L).toInt() + 1 else 0
        _lockState.update { state ->
            if (state.lockedRemainingSeconds != remainingSec) {
                state.copy(
                    lockedRemainingSeconds = remainingSec,
                    errorMessage = if (remainingSec == 0 && state.errorMessage?.startsWith("Locked") == true) null else state.errorMessage
                )
            } else {
                state
            }
        }
    }

    fun unlockApp(enteredPassword: String) {
        val prefs = repository.preferences
        val now = System.currentTimeMillis()
        if (now < prefs.lockUntilMillis) {
            val secs = ((prefs.lockUntilMillis - now) / 1000L).toInt() + 1
            _lockState.update {
                it.copy(
                    errorMessage = "Locked. Try again in ${secs}s.",
                    lockedRemainingSeconds = secs
                )
            }
            return
        }

        if (enteredPassword == prefs.password) {
            prefs.wrongAttempts = 0
            prefs.lockUntilMillis = 0L
            _lockState.value = LockScreenState(isUnlocked = true)
        } else {
            val attempts = prefs.wrongAttempts + 1
            if (attempts >= 3) {
                prefs.wrongAttempts = 0
                prefs.lockUntilMillis = now + StorePreferences.LOCKOUT_DURATION_MS
                _lockState.update {
                    it.copy(
                        isUnlocked = false,
                        errorMessage = "3 wrong attempts. Locked for 5 minutes.",
                        lockedRemainingSeconds = (StorePreferences.LOCKOUT_DURATION_MS / 1000L).toInt()
                    )
                }
            } else {
                prefs.wrongAttempts = attempts
                val left = 3 - attempts
                _lockState.update {
                    it.copy(
                        isUnlocked = false,
                        errorMessage = "Wrong password. $left attempt${if (left == 1) "" else "s"} left."
                    )
                }
            }
        }
    }

    fun lockApp() {
        _lockState.update { it.copy(isUnlocked = false, errorMessage = null) }
    }

    fun changePassword(oldPass: String, newPass: String, confirmPass: String): String? {
        val prefs = repository.preferences
        if (oldPass != prefs.password) return "Old password is incorrect."
        if (newPass.length < 4) return "New password must be at least 4 characters."
        if (newPass != confirmPass) return "Passwords do not match."
        prefs.password = newPass
        emitFeedback("Password updated successfully.")
        return null
    }

    fun updateSettings(lowLimit: Int, whatsAppNo: String) {
        val safeLimit = lowLimit.coerceIn(1, 50)
        val cleanNo = whatsAppNo.filter { it.isDigit() }
        repository.preferences.lowStockLimit = safeLimit
        if (cleanNo.isNotBlank()) {
            repository.preferences.whatsAppAlertNumber = cleanNo
            _whatsAppNumber.value = cleanNo
        }
        _lowStockLimit.value = safeLimit
        emitFeedback("Store settings saved.")
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openIssueForItem(code: String) {
        _preselectedIssueCode.value = code
        _currentTab.value = AppTab.ISSUE
    }

    fun consumePreselectedIssueCode() {
        _preselectedIssueCode.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateFilterItemCode(code: String) {
        _filterItemCode.value = code
    }

    fun updateFilterTxType(type: String) {
        _filterTxType.value = type
    }

    fun addNewItem(code: String, name: String, openingQtyText: String, dnNo: String, lpoNo: String, onSuccess: () -> Unit) {
        val qty = openingQtyText.toIntOrNull() ?: 0
        viewModelScope.launch {
            when (val res = repository.addNewItem(code, name, qty, dnNo, lpoNo)) {
                is StoreOperationResult.Success -> {
                    emitFeedback(res.message)
                    onSuccess()
                }
                is StoreOperationResult.Failure -> emitFeedback(res.reason, isError = true)
            }
        }
    }

    fun saveReceiving(
        itemCode: String,
        materialName: String,
        dnNo: String,
        lpoNo: String,
        supplier: String,
        qtyReceivedText: String,
        qtyAcceptedText: String,
        vehicleNo: String,
        driver: String,
        itemPhotoPath: String?,
        dnPhotoPath: String?,
        signatureBitmap: Bitmap?,
        onSuccess: () -> Unit
    ) {
        val qtyRecv = qtyReceivedText.toIntOrNull() ?: 0
        val qtyAcc = qtyAcceptedText.toIntOrNull() ?: qtyRecv
        viewModelScope.launch {
            val sigPath = signatureBitmap?.let {
                ImageStorageHelper.saveBitmapToInternal(getApplication(), it, "recv_sig")
            }
            when (
                val res = repository.recordReceiving(
                    itemCode = itemCode,
                    materialName = materialName,
                    dnNo = dnNo,
                    lpoNo = lpoNo,
                    supplier = supplier,
                    qtyReceived = qtyRecv,
                    qtyAccepted = qtyAcc,
                    vehicleNo = vehicleNo,
                    driver = driver,
                    itemPhotoPath = itemPhotoPath,
                    dnPhotoPath = dnPhotoPath,
                    signaturePath = sigPath
                )
            ) {
                is StoreOperationResult.Success -> {
                    emitFeedback(res.message)
                    onSuccess()
                }
                is StoreOperationResult.Failure -> emitFeedback(res.reason, isError = true)
            }
        }
    }

    fun saveIssue(
        itemCode: String,
        qtyOutText: String,
        issuedTo: String,
        receiverName: String,
        receiverMobile: String,
        itemPhotoPath: String?,
        facePhotoPath: String?,
        signatureBitmap: Bitmap?,
        onSuccess: () -> Unit
    ) {
        val qtyOut = qtyOutText.toIntOrNull() ?: 0
        viewModelScope.launch {
            val sigPath = signatureBitmap?.let {
                ImageStorageHelper.saveBitmapToInternal(getApplication(), it, "issue_sig")
            }
            when (
                val res = repository.recordIssue(
                    itemCode = itemCode,
                    qtyOut = qtyOut,
                    issuedTo = issuedTo,
                    receiverName = receiverName,
                    receiverMobile = receiverMobile,
                    itemPhotoPath = itemPhotoPath,
                    facePhotoPath = facePhotoPath,
                    signaturePath = sigPath
                )
            ) {
                is StoreOperationResult.Success -> {
                    val isLow = res.qtyAfter < _lowStockLimit.value
                    emitFeedback(res.message, triggerWhatsAppAfter = isLow)
                    onSuccess()
                }
                is StoreOperationResult.Failure -> emitFeedback(res.reason, isError = true)
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun emitFeedback(message: String, isError: Boolean = false, triggerWhatsAppAfter: Boolean = false) {
        _feedback.value = StoreFeedbackEvent(message, isError, triggerWhatsAppAfter)
    }

    fun buildWhatsAppUri(): Uri {
        val low = lowStockItems.value
        val message = repository.buildLowStockWhatsAppMessage(low)
        val phone = _whatsAppNumber.value.ifBlank { StorePreferences.DEFAULT_WHATSAPP }
        return Uri.parse("https://wa.me/$phone?text=${Uri.encode(message)}")
    }

    // --- Point & Speak AI Studio (Routed strictly through AiRepository) ---

    fun loadBundledSamplePhoto(resId: Int, label: String) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                ImageStorageHelper.loadBitmapFromDrawable(getApplication(), resId, 1280)
            }
            if (bitmap != null) {
                _pointAiState.update {
                    it.copy(
                        sourceLabel = label,
                        sourceBitmap = bitmap,
                        editUiState = AiEditUiState.Idle,
                        showBeforeAfter = false
                    )
                }
            }
        }
    }

    fun loadPhotoFromUri(uri: Uri, label: String = "Picked Photo") {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                ImageStorageHelper.decodeSampledBitmapFromUri(getApplication(), uri, 1280)
            }
            if (bitmap != null) {
                _pointAiState.update {
                    it.copy(
                        sourceLabel = label,
                        sourceBitmap = bitmap,
                        editUiState = AiEditUiState.Idle,
                        showBeforeAfter = false
                    )
                }
                _currentTab.value = AppTab.POINT_AI
            } else {
                emitFeedback("Could not open selected image.", isError = true)
            }
        }
    }

    fun loadPhotoFromBitmap(bitmap: Bitmap, label: String) {
        _pointAiState.update {
            it.copy(
                sourceLabel = label,
                sourceBitmap = bitmap,
                editUiState = AiEditUiState.Idle,
                showBeforeAfter = false
            )
        }
        _currentTab.value = AppTab.POINT_AI
    }

    fun loadPhotoFromFilePath(path: String?, label: String) {
        if (path.isNullOrBlank()) return
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                ImageStorageHelper.loadBitmapFromFile(path, 1280)
            }
            if (bitmap != null) {
                _pointAiState.update {
                    it.copy(
                        sourceLabel = label,
                        sourceBitmap = bitmap,
                        editUiState = AiEditUiState.Idle,
                        showBeforeAfter = false
                    )
                }
                _currentTab.value = AppTab.POINT_AI
            }
        }
    }

    fun updatePointTarget(xFraction: Float, yFraction: Float) {
        val label = inferRegionName(xFraction, yFraction, _pointAiState.value.sourceLabel)
        _pointAiState.update {
            it.copy(
                target = it.target.copy(
                    xFraction = xFraction.coerceIn(0.03f, 0.97f),
                    yFraction = yFraction.coerceIn(0.03f, 0.97f),
                    regionLabel = label
                )
            )
        }
    }

    fun updateTargetRadius(radiusFraction: Float) {
        _pointAiState.update {
            it.copy(
                target = it.target.copy(radiusFraction = radiusFraction.coerceIn(0.08f, 0.28f))
            )
        }
    }

    fun updateEditMode(mode: String) {
        _pointAiState.update { it.copy(editMode = mode) }
    }

    fun updateVoiceCommand(text: String) {
        _pointAiState.update { it.copy(voiceCommand = text) }
    }

    fun setVoiceState(state: VoiceSessionState) {
        _pointAiState.update { it.copy(voiceState = state) }
    }

    fun updateCompareSplit(split: Float) {
        _pointAiState.update { it.copy(compareSplit = split.coerceIn(0.05f, 0.95f)) }
    }

    fun toggleBeforeAfter(show: Boolean) {
        _pointAiState.update { it.copy(showBeforeAfter = show) }
    }

    fun submitVoiceQueryToLiveApi(spokenText: String) {
        val clean = spokenText.trim()
        if (clean.isEmpty()) return
        val currentTarget = _pointAiState.value.target
        _pointAiState.update {
            it.copy(
                voiceCommand = clean,
                voiceState = VoiceSessionState.PROCESSING,
                transcript = (it.transcript + LiveTranscriptLine("YOU", clean)).takeLast(8)
            )
        }
        viewModelScope.launch {
            try {
                val reply = aiRepository.interpretPointedRegion(currentTarget, clean)
                _pointAiState.update {
                    it.copy(
                        voiceState = VoiceSessionState.IDLE,
                        transcript = (it.transcript + reply).takeLast(8)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _pointAiState.update {
                    it.copy(
                        voiceState = VoiceSessionState.IDLE,
                        transcript = (it.transcript + LiveTranscriptLine("LIVE_SAMPLE", "Voice preview failed: ${e.localizedMessage}", true)).takeLast(8)
                    )
                }
            }
        }
    }

    fun applyPointEditWithNanoBanana() {
        val snapshot = _pointAiState.value
        val source = snapshot.sourceBitmap ?: run {
            _pointAiState.update {
                it.copy(editUiState = AiEditUiState.Error("Load or capture a photo first."))
            }
            return
        }
        val command = snapshot.voiceCommand.trim().ifBlank {
            "Highlight and inspect ${snapshot.target.regionLabel}"
        }

        _pointAiState.update {
            it.copy(
                editUiState = AiEditUiState.Loading,
                voiceCommand = command,
                transcript = (it.transcript + LiveTranscriptLine("YOU", "Apply (${snapshot.editMode}): $command")).takeLast(8)
            )
        }
        viewModelScope.launch {
            try {
                val response = aiRepository.editImageAtPoint(
                    AiEditRequest(
                        sourceBitmap = source,
                        target = snapshot.target,
                        voiceInstruction = command,
                        editMode = snapshot.editMode
                    )
                )
                repository.saveAiHistoryEntry(
                    AiEditHistoryEntity(
                        sourceLabel = snapshot.sourceLabel,
                        pinX = snapshot.target.xFraction,
                        pinY = snapshot.target.yFraction,
                        regionLabel = snapshot.target.regionLabel,
                        voiceCommand = command,
                        responseSummary = response.planSummary,
                        isSamplePreview = response.isSampleResponse
                    )
                )
                _pointAiState.update {
                    it.copy(
                        editUiState = AiEditUiState.Success(response),
                        showBeforeAfter = true,
                        compareSplit = 0.5f,
                        transcript = (it.transcript + LiveTranscriptLine("LIVE_SAMPLE", response.spokenReply, response.isSampleResponse)).takeLast(8)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _pointAiState.update {
                    it.copy(editUiState = AiEditUiState.Error(e.localizedMessage ?: "Edit preview failed."))
                }
            }
        }
    }

    private fun inferRegionName(x: Float, y: Float, sourceLabel: String): String {
        val horizontal = when {
            x < 0.35f -> "Left"
            x > 0.65f -> "Right"
            else -> "Center"
        }
        val vertical = when {
            y < 0.35f -> "Upper"
            y > 0.65f -> "Lower"
            else -> "Middle"
        }
        return if (sourceLabel.contains("Kitchen", ignoreCase = true) && y < 0.4f && x in 0.25f..0.75f) {
            "Extractor Hood Area"
        } else if (sourceLabel.contains("Kitchen", ignoreCase = true) && y > 0.55f && x in 0.28f..0.75f) {
            "Gas Hob Area"
        } else {
            "$vertical $horizontal Spot"
        }
    }
}
