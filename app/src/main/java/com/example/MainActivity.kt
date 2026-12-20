package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Outbox
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Outbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.IssueScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.PointAndSpeakScreen
import com.example.ui.screens.ReceivingScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.StockScreen
import com.example.ui.theme.PrsaCobalt
import com.example.ui.theme.PrsaStoreTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.PrsaViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PrsaStoreTheme {
                PrsaStoreRootApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(AppTab.STOCK, Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_stock"),
    NavDestination(AppTab.RECEIVE, Icons.Filled.LocalShipping, Icons.Outlined.LocalShipping, "nav_receive"),
    NavDestination(AppTab.ISSUE, Icons.Filled.Outbox, Icons.Outlined.Outbox, "nav_issue"),
    NavDestination(AppTab.POINT_AI, Icons.Filled.AutoFixHigh, Icons.Outlined.AutoFixHigh, "nav_point_ai"),
    NavDestination(AppTab.HISTORY, Icons.Filled.History, Icons.Outlined.History, "nav_history")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrsaStoreRootApp(
    viewModel: PrsaViewModel = viewModel()
) {
    val context = LocalContext.current
    val lockState by viewModel.lockState.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val stockItems by viewModel.stockItems.collectAsStateWithLifecycle()
    val lowStockItems by viewModel.lowStockItems.collectAsStateWithLifecycle()
    val lowStockLimit by viewModel.lowStockLimit.collectAsStateWithLifecycle()
    val whatsAppNumber by viewModel.whatsAppNumber.collectAsStateWithLifecycle()
    val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filterItemCode by viewModel.filterItemCode.collectAsStateWithLifecycle()
    val filterTxType by viewModel.filterTxType.collectAsStateWithLifecycle()
    val preselectedIssueCode by viewModel.preselectedIssueCode.collectAsStateWithLifecycle()
    val pointAiState by viewModel.pointAiState.collectAsStateWithLifecycle()
    val aiHistory by viewModel.aiHistory.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }

    val openWhatsApp: () -> Unit = {
        if (lowStockItems.isEmpty()) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("All stock levels are healthy ($lowStockLimit or above).")
            }
        } else {
            val intent = Intent(Intent.ACTION_VIEW, viewModel.buildWhatsAppUri())
            runCatching { context.startActivity(intent) }
        }
    }

    LaunchedEffect(feedback) {
        val event = feedback ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = if (event.triggerWhatsAppAfter) "WhatsApp" else null,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && event.triggerWhatsAppAfter) {
            openWhatsApp()
        }
        viewModel.clearFeedback()
    }

    if (!lockState.isUnlocked) {
        LockScreen(
            state = lockState,
            onUnlock = viewModel::unlockApp
        )
        return
    }

    if (currentTab != AppTab.STOCK) {
        BackHandler { viewModel.selectTab(AppTab.STOCK) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    windowInsets = WindowInsets.safeDrawing
                ) {
                    Spacer(modifier = Modifier.weight(0.2f))
                    navDestinations.forEach { dest ->
                        NavigationRailItem(
                            selected = currentTab == dest.tab,
                            onClick = { viewModel.selectTab(dest.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == dest.tab) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.tab.label
                                )
                            },
                            label = { Text(dest.tab.label) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (currentTab) {
                                    AppTab.STOCK -> "PRSA Store"
                                    AppTab.RECEIVE -> "Receiving"
                                    AppTab.ISSUE -> "Issued"
                                    AppTab.POINT_AI -> "Point & Speak AI"
                                    AppTab.HISTORY -> "Ledger History"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = PrsaCobalt,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        actions = {
                            IconButton(
                                onClick = { showSettingsDialog = true },
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = stringResource(R.string.cd_settings)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.lockApp() },
                                modifier = Modifier.testTag("lock_app_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = stringResource(R.string.cd_lock_app)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                    )
                },
                floatingActionButton = {
                    if (currentTab == AppTab.STOCK) {
                        FloatingActionButton(
                            onClick = { showAddItemDialog = true },
                            containerColor = PrsaCobalt,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("add_item_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.add_item_title)
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navDestinations.forEach { dest ->
                                NavigationBarItem(
                                    selected = currentTab == dest.tab,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentTab == dest.tab) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.tab.label
                                        )
                                    },
                                    label = { Text(dest.tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                val contentModifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .widthIn(max = 720.dp)

                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (currentTab) {
                        AppTab.STOCK -> StockScreen(
                            stockItems = stockItems,
                            lowStockItems = lowStockItems,
                            lowStockLimit = lowStockLimit,
                            onWhatsAppAlert = openWhatsApp,
                            onOpenPointAi = { viewModel.selectTab(AppTab.POINT_AI) },
                            onIssueItem = viewModel::openIssueForItem,
                            onEditItemPhotoInAi = { path, code ->
                                viewModel.loadPhotoFromFilePath(path, "$code Photo")
                            },
                            showAddDialog = showAddItemDialog,
                            onDismissAddDialog = { showAddItemDialog = false },
                            onAddNewItem = { code, name, qty, dn, lpo ->
                                viewModel.addNewItem(code, name, qty, dn, lpo) {
                                    showAddItemDialog = false
                                }
                            },
                            modifier = contentModifier
                        )

                        AppTab.RECEIVE -> ReceivingScreen(
                            stockItems = stockItems,
                            onOpenPhotoInAi = { path, label ->
                                viewModel.loadPhotoFromFilePath(path, label)
                            },
                            onSaveReceiving = viewModel::saveReceiving,
                            modifier = contentModifier
                        )

                        AppTab.ISSUE -> IssueScreen(
                            stockItems = stockItems,
                            preselectedCode = preselectedIssueCode,
                            onConsumePreselected = viewModel::consumePreselectedIssueCode,
                            onOpenPhotoInAi = { path, label ->
                                viewModel.loadPhotoFromFilePath(path, label)
                            },
                            onSaveIssue = viewModel::saveIssue,
                            modifier = contentModifier
                        )

                        AppTab.POINT_AI -> PointAndSpeakScreen(
                            state = pointAiState,
                            aiHistory = aiHistory,
                            onLoadSamplePhoto = viewModel::loadBundledSamplePhoto,
                            onLoadPhotoUri = { uri -> viewModel.loadPhotoFromUri(uri) },
                            onLoadCameraBitmap = { bmp -> viewModel.loadPhotoFromBitmap(bmp, "Captured Photo") },
                            onPointChanged = viewModel::updatePointTarget,
                            onRadiusChanged = viewModel::updateTargetRadius,
                            onEditModeChanged = viewModel::updateEditMode,
                            onVoiceCommandChanged = viewModel::updateVoiceCommand,
                            onVoiceStateChanged = viewModel::setVoiceState,
                            onAskLiveApi = viewModel::submitVoiceQueryToLiveApi,
                            onApplyNanoBananaEdit = viewModel::applyPointEditWithNanoBanana,
                            onToggleBeforeAfter = viewModel::toggleBeforeAfter,
                            onCompareSplitChanged = viewModel::updateCompareSplit,
                            modifier = contentModifier
                        )

                        AppTab.HISTORY -> HistoryScreen(
                            transactions = filteredTransactions,
                            stockItems = stockItems,
                            searchQuery = searchQuery,
                            filterItemCode = filterItemCode,
                            filterTxType = filterTxType,
                            onSearchChange = viewModel::updateSearchQuery,
                            onFilterItemChange = viewModel::updateFilterItemCode,
                            onFilterTypeChange = viewModel::updateFilterTxType,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            currentLowLimit = lowStockLimit,
            currentWhatsApp = whatsAppNumber,
            onDismiss = { showSettingsDialog = false },
            onSaveSettings = viewModel::updateSettings,
            onChangePassword = viewModel::changePassword
        )
    }
}
