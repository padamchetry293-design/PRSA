package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Outbox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.StockItemEntity
import com.example.ui.components.AccentCard
import com.example.ui.components.PhotoCaptureField
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.SignatureController
import com.example.ui.components.SignaturePadField
import com.example.ui.theme.IssueEmerald

@Composable
fun IssueScreen(
    stockItems: List<StockItemEntity>,
    preselectedCode: String,
    onConsumePreselected: () -> Unit,
    onOpenPhotoInAi: (String, String) -> Unit,
    onSaveIssue: (
        itemCode: String,
        qtyOutText: String,
        issuedTo: String,
        receiverName: String,
        receiverMobile: String,
        itemPhotoPath: String?,
        facePhotoPath: String?,
        signatureBitmap: Bitmap?,
        onSuccess: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var itemPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var facePhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var itemCode by rememberSaveable { mutableStateOf("") }
    var qtyOut by rememberSaveable { mutableStateOf("1") }
    var issuedTo by rememberSaveable { mutableStateOf("") }
    var receiverName by rememberSaveable { mutableStateOf("") }
    var receiverMobile by rememberSaveable { mutableStateOf("") }

    val signatureController = remember { SignatureController() }

    LaunchedEffect(preselectedCode) {
        if (preselectedCode.isNotBlank()) {
            itemCode = preselectedCode
            onConsumePreselected()
        }
    }

    val matchedItem = remember(stockItems, itemCode) {
        stockItems.firstOrNull { it.code.equals(itemCode.trim(), ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AccentCard(accentColor = IssueEmerald) {
            SectionHeaderRow(
                icon = Icons.Filled.Outbox,
                title = "Issued Entry",
                subtitle = "Require receiver signature & face photo proof",
                accentColor = IssueEmerald
            )

            Spacer(modifier = Modifier.height(14.dp))

            PhotoCaptureField(
                label = "Item Photo",
                photoPath = itemPhotoPath,
                filePrefix = "issue_item",
                onPhotoSaved = { itemPhotoPath = it },
                onOpenInAiEditor = { path -> onOpenPhotoInAi(path, itemCode.ifBlank { "Issued Item" }) },
                testTag = "issue_item_photo"
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Select Stock Item",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stockItems.forEach { item ->
                    FilterChip(
                        selected = itemCode.equals(item.code, ignoreCase = true),
                        onClick = { itemCode = item.code },
                        label = {
                            Text(
                                text = "${item.code} (${item.qty})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = itemCode,
                onValueChange = { itemCode = it },
                label = { Text("Item Code *") },
                supportingText = matchedItem?.let {
                    { Text("${it.name} • Available: ${it.qty} Nos") }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("issue_item_code_input")
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = qtyOut,
                    onValueChange = { qtyOut = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Qty OUT *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.42f)
                        .testTag("issue_qty_input")
                )
                OutlinedTextField(
                    value = issuedTo,
                    onValueChange = { issuedTo = it },
                    label = { Text("Issued To (Area)") },
                    singleLine = true,
                    modifier = Modifier.weight(0.58f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = receiverName,
                onValueChange = { receiverName = it },
                label = { Text("Receiver Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("issue_receiver_name_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = receiverMobile,
                onValueChange = { receiverMobile = it },
                label = { Text("Receiver Mobile") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            SignaturePadField(
                label = "Receiver Signature *",
                controller = signatureController,
                testTag = "issue_signature_pad"
            )

            Spacer(modifier = Modifier.height(14.dp))

            PhotoCaptureField(
                label = "Receiver Face Photo",
                photoPath = facePhotoPath,
                filePrefix = "issue_face",
                onPhotoSaved = { facePhotoPath = it },
                isRequired = true,
                testTag = "issue_face_photo"
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    onSaveIssue(
                        itemCode,
                        qtyOut,
                        issuedTo,
                        receiverName,
                        receiverMobile,
                        itemPhotoPath,
                        facePhotoPath,
                        signatureController.exportBitmap()
                    ) {
                        itemCode = ""
                        qtyOut = "1"
                        issuedTo = ""
                        receiverName = ""
                        receiverMobile = ""
                        itemPhotoPath = null
                        facePhotoPath = null
                        signatureController.clear()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IssueEmerald,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_issue_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Issued (Sign + Face)", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
