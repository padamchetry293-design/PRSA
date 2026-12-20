package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Outbox
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StockItemEntity
import com.example.ui.components.LowStockAlertBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AiCyan
import com.example.ui.theme.LowStockContainer
import com.example.ui.theme.LowStockRed
import com.example.ui.theme.PrsaCobalt
import com.example.ui.theme.PrsaCobaltDark
import com.example.ui.theme.WhatsAppGreen

@Composable
fun StockScreen(
    stockItems: List<StockItemEntity>,
    lowStockItems: List<StockItemEntity>,
    lowStockLimit: Int,
    onWhatsAppAlert: () -> Unit,
    onOpenPointAi: () -> Unit,
    onIssueItem: (String) -> Unit,
    onEditItemPhotoInAi: (String, String) -> Unit,
    showAddDialog: Boolean,
    onDismissAddDialog: () -> Unit,
    onAddNewItem: (code: String, name: String, qtyText: String, dnNo: String, lpoNo: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalUnits = remember(stockItems) { stockItems.sumOf { it.qty } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Low stock alert banner
        item {
            AnimatedVisibility(visible = lowStockItems.isNotEmpty()) {
                LowStockAlertBanner(
                    summaryText = "LOW STOCK: " + lowStockItems.joinToString(" | ") { "${it.code} (${it.qty})" }
                )
            }
        }

        // Hero Point & Speak AI quick launcher card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 4.dp,
                onClick = onOpenPointAi,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_point_ai_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(PrsaCobalt, PrsaCobaltDark, Color(0xFF064E63))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = AiCyan.copy(alpha = 0.25f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TouchApp,
                                    contentDescription = null,
                                    tint = Color(0xFF9DF0FF),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "LIVE API + NANO BANANA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCCF8FF),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "Point & Speak Photo Editor",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Tap any part of a villa or item photo and say how to change it. (Sample preview until Firebase is enabled.)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6E4FF)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Open Editor",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF9DF0FF)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF9DF0FF),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // KPI row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricTile(
                    label = "SKUs",
                    value = stockItems.size.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricTile(
                    label = "Total Units",
                    value = totalUnits.toString(),
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricTile(
                    label = "Low (<$lowStockLimit)",
                    value = lowStockItems.size.toString(),
                    accent = if (lowStockItems.isNotEmpty()) LowStockRed else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // WhatsApp Low Stock Alert button
        item {
            Button(
                onClick = onWhatsAppAlert,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("whatsapp_alert_button")
            ) {
                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (lowStockItems.isEmpty()) {
                        stringResource(R.string.whatsapp_alert_cta)
                    } else {
                        "Send WhatsApp Alert (${lowStockItems.size} Low)"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Current Stock",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${stockItems.size} items",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Stock Item Cards
        items(stockItems, key = { it.code }) { item ->
            val isLow = item.qty < lowStockLimit
            StockItemCard(
                item = item,
                isLow = isLow,
                onIssueClick = { onIssueItem(item.code) },
                onAiEditPhoto = {
                    val path = item.lastPhotoPath
                    if (!path.isNullOrBlank()) {
                        onEditItemPhotoInAi(path, item.code)
                    } else {
                        onOpenPointAi()
                    }
                }
            )
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showAddDialog) {
        AddNewItemDialog(
            onDismiss = onDismissAddDialog,
            onConfirm = onAddNewItem
        )
    }
}

@Composable
private fun KpiMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StockItemCard(
    item: StockItemEntity,
    isLow: Boolean,
    onIssueClick: () -> Unit,
    onAiEditPhoto: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isLow) LowStockContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isLow) 0.dp else 1.dp,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isLow) LowStockRed.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("stock_card_${item.code}")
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
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = item.code,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                StatusPill(
                    isLow = isLow,
                    label = if (isLow) "LOW STOCK" else "OK"
                )
            }

            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.qty} Nos",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isLow) LowStockRed else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "DN: ${item.dnNo.ifBlank { "-" }}  |  LPO: ${item.lpoNo.ifBlank { "-" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onIssueClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("issue_quick_${item.code}")
                ) {
                    Icon(Icons.Filled.Outbox, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Issue Stock")
                }
                OutlinedButton(
                    onClick = onAiEditPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_photo_${item.code}")
                ) {
                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Point & Edit")
                }
            }
        }
    }
}

@Composable
private fun AddNewItemDialog(
    onDismiss: () -> Unit,
    onConfirm: (code: String, name: String, qtyText: String, dnNo: String, lpoNo: String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("0") }
    var dn by remember { mutableStateOf("") }
    var lpo by remember { mutableStateOf("25464") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
        title = { Text(stringResource(R.string.add_item_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Item Code *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_item_code_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Material Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_item_name_input")
                )
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Opening Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_item_qty_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dn,
                        onValueChange = { dn = it },
                        label = { Text("DN No.") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lpo,
                        onValueChange = { lpo = it },
                        label = { Text("LPO No.") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(code, name, qty, dn, lpo) },
                modifier = Modifier.testTag("add_item_save_button")
            ) {
                Text("Save Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
