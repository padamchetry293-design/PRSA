package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ImageStorageHelper
import com.example.data.StockItemEntity
import com.example.data.TransactionEntity
import com.example.ui.components.FirebaseRequiredNoticeBanner
import com.example.ui.theme.IssueEmerald
import com.example.ui.theme.IssueEmeraldContainer
import com.example.ui.theme.IssueEmeraldOnContainer
import com.example.ui.theme.ReceiveAmber
import com.example.ui.theme.ReceiveAmberContainer
import com.example.ui.theme.ReceiveAmberOnContainer

@Composable
fun HistoryScreen(
    transactions: List<TransactionEntity>,
    stockItems: List<StockItemEntity>,
    searchQuery: String,
    filterItemCode: String,
    filterTxType: String,
    onSearchChange: (String) -> Unit,
    onFilterItemChange: (String) -> Unit,
    onFilterTypeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTx by remember { mutableStateOf<TransactionEntity?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search code, date, receiver, DN, LPO") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "RECEIVED" to "Received", "ISSUED" to "Issued").forEach { (key, label) ->
                        FilterChip(
                            selected = filterTxType == key,
                            onClick = { onFilterTypeChange(key) },
                            label = { Text(label) }
                        )
                    }
                    stockItems.forEach { item ->
                        FilterChip(
                            selected = filterItemCode == item.code,
                            onClick = {
                                onFilterItemChange(if (filterItemCode == item.code) "" else item.code)
                            },
                            label = { Text(item.code, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "Found: ${transactions.size} transaction${if (transactions.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = stringResource(R.string.empty_history),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(transactions, key = { it.id }) { tx ->
                    TransactionRowCard(tx = tx, onClick = { selectedTx = tx })
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    selectedTx?.let { tx ->
        TransactionDetailDialog(tx = tx, onDismiss = { selectedTx = null })
    }
}

@Composable
private fun TransactionRowCard(
    tx: TransactionEntity,
    onClick: () -> Unit
) {
    val isReceived = tx.type == "RECEIVED"
    val badgeBg = if (isReceived) ReceiveAmberContainer else IssueEmeraldContainer
    val badgeFg = if (isReceived) ReceiveAmberOnContainer else IssueEmeraldOnContainer
    val accent = if (isReceived) ReceiveAmber else IssueEmerald

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("tx_card_${tx.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = tx.type,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = tx.dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${tx.itemCode}  •  ${tx.itemName}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isReceived) "+${tx.qty} Nos" else "-${tx.qty} Nos",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = "Stock ${tx.qtyBefore} → ${tx.qtyAfter}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = if (isReceived) {
                    "DN: ${tx.dnNo.ifBlank { "-" }} | LPO: ${tx.lpoNo.ifBlank { "-" }} | ${tx.supplier}"
                } else {
                    "Receiver: ${tx.receiverName} ${if (tx.receiverMobile.isNotBlank()) "- ${tx.receiverMobile}" else ""} | Sign & Face saved"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TransactionDetailDialog(
    tx: TransactionEntity,
    onDismiss: () -> Unit
) {
    val sigBitmap = remember(tx.signaturePath) { ImageStorageHelper.loadBitmapFromFile(tx.signaturePath, 640) }
    val proofBitmap = remember(tx.proofPhotoPath) { ImageStorageHelper.loadBitmapFromFile(tx.proofPhotoPath, 640) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.History, contentDescription = null) },
        title = { Text("${tx.type} • ${tx.itemCode}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(tx.itemName, style = MaterialTheme.typography.titleSmall)
                Text("Date: ${tx.dateLabel}  |  Qty: ${tx.qty} Nos  (${tx.qtyBefore} → ${tx.qtyAfter})", style = MaterialTheme.typography.bodySmall)
                if (tx.dnNo.isNotBlank() || tx.lpoNo.isNotBlank()) {
                    Text("DN: ${tx.dnNo.ifBlank { "-" }}  |  LPO: ${tx.lpoNo.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                }
                if (tx.supplier.isNotBlank()) {
                    Text("Supplier: ${tx.supplier} ${if (tx.vehicleNo.isNotBlank()) "• ${tx.vehicleNo}" else ""}", style = MaterialTheme.typography.bodySmall)
                }
                if (tx.receiverName.isNotBlank()) {
                    Text("Receiver: ${tx.receiverName} ${tx.receiverMobile}", style = MaterialTheme.typography.bodySmall)
                }
                if (proofBitmap != null) {
                    Text(
                        text = if (tx.type == "RECEIVED") "DN Copy Proof" else "Receiver Face Photo",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Image(
                        bitmap = proofBitmap.asImageBitmap(),
                        contentDescription = "Proof Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                if (sigBitmap != null) {
                    Text("Signature", style = MaterialTheme.typography.labelMedium)
                    Image(
                        bitmap = sigBitmap.asImageBitmap(),
                        contentDescription = "Signature",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun SettingsDialog(
    currentLowLimit: Int,
    currentWhatsApp: String,
    onDismiss: () -> Unit,
    onSaveSettings: (Int, String) -> Unit,
    onChangePassword: (oldPass: String, newPass: String, confirmPass: String) -> String?
) {
    var lowLimitText by remember { mutableStateOf(currentLowLimit.toString()) }
    var whatsAppText by remember { mutableStateOf(currentWhatsApp) }
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var passError by remember { mutableStateOf<String?>(null) }
    var passSuccess by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FirebaseRequiredNoticeBanner()

                Text("Alert Thresholds", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lowLimitText,
                        onValueChange = { lowLimitText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Low Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.38f)
                    )
                    OutlinedTextField(
                        value = whatsAppText,
                        onValueChange = { whatsAppText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("WhatsApp No.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(0.62f)
                    )
                }
                Button(
                    onClick = {
                        onSaveSettings(lowLimitText.toIntOrNull() ?: 5, whatsAppText)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Alert Settings")
                }

                HorizontalDivider()
                Text("Change Password", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = oldPass,
                    onValueChange = { oldPass = it; passError = null; passSuccess = false },
                    label = { Text("Old Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; passError = null; passSuccess = false },
                    label = { Text("New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; passError = null; passSuccess = false },
                    label = { Text("Confirm Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (passError != null) {
                    Text(passError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (passSuccess) {
                    Text("Password changed.", color = IssueEmerald, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val err = onChangePassword(oldPass, newPass, confirmPass)
                        passError = err
                        if (err == null) {
                            passSuccess = true
                            oldPass = ""
                            newPass = ""
                            confirmPass = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Update Password")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
