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
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.PrsaCobalt
import com.example.ui.theme.ReceiveAmber

@Composable
fun ReceivingScreen(
    stockItems: List<StockItemEntity>,
    onOpenPhotoInAi: (String, String) -> Unit,
    onSaveReceiving: (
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
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var itemPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var dnPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var itemCode by rememberSaveable { mutableStateOf("") }
    var materialName by rememberSaveable { mutableStateOf("") }
    var dnNo by rememberSaveable { mutableStateOf("56,079") }
    var lpoNo by rememberSaveable { mutableStateOf("25464") }
    var supplier by rememberSaveable { mutableStateOf("") }
    var qtyReceived by rememberSaveable { mutableStateOf("") }
    var qtyAccepted by rememberSaveable { mutableStateOf("") }
    var vehicleNo by rememberSaveable { mutableStateOf("") }
    var driver by rememberSaveable { mutableStateOf("") }

    val signatureController = remember { SignatureController() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AccentCard(accentColor = ReceiveAmber) {
            SectionHeaderRow(
                icon = Icons.Filled.LocalShipping,
                title = "Receiving Entry",
                subtitle = "Log delivered items with DN copy photo & signature",
                accentColor = ReceiveAmber
            )

            Spacer(modifier = Modifier.height(14.dp))

            PhotoCaptureField(
                label = "Item Photo",
                photoPath = itemPhotoPath,
                filePrefix = "recv_item",
                onPhotoSaved = { itemPhotoPath = it },
                onOpenInAiEditor = { path -> onOpenPhotoInAi(path, itemCode.ifBlank { "Received Item" }) },
                testTag = "recv_item_photo"
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Quick Select Item Code",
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
                        onClick = {
                            itemCode = item.code
                            materialName = item.name
                            if (item.dnNo.isNotBlank()) dnNo = item.dnNo
                            if (item.lpoNo.isNotBlank()) lpoNo = item.lpoNo
                        },
                        label = { Text(item.code, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = itemCode,
                onValueChange = { itemCode = it },
                label = { Text("Item Code from Photo *") },
                placeholder = { Text("PRF0183865") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recv_item_code_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = materialName,
                onValueChange = { materialName = it },
                label = { Text("Material Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = dnNo,
                    onValueChange = { dnNo = it },
                    label = { Text("DN Number *") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("recv_dn_input")
                )
                OutlinedTextField(
                    value = lpoNo,
                    onValueChange = { lpoNo = it },
                    label = { Text("LPO *") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("recv_lpo_input")
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = supplier,
                onValueChange = { supplier = it },
                label = { Text("Supplier *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recv_supplier_input")
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = qtyReceived,
                    onValueChange = { qtyReceived = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Qty Received *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("recv_qty_input")
                )
                OutlinedTextField(
                    value = qtyAccepted,
                    onValueChange = { qtyAccepted = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Qty Accepted") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = vehicleNo,
                    onValueChange = { vehicleNo = it },
                    label = { Text("Vehicle No.") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = driver,
                    onValueChange = { driver = it },
                    label = { Text("Driver / Mobile") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            PhotoCaptureField(
                label = "DN Copy Photo (Proof)",
                photoPath = dnPhotoPath,
                filePrefix = "recv_dn",
                onPhotoSaved = { dnPhotoPath = it },
                isRequired = true,
                testTag = "recv_dn_photo"
            )

            Spacer(modifier = Modifier.height(14.dp))

            SignaturePadField(
                label = "Your Signature *",
                controller = signatureController,
                testTag = "recv_signature_pad"
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    onSaveReceiving(
                        itemCode,
                        materialName,
                        dnNo,
                        lpoNo,
                        supplier,
                        qtyReceived,
                        qtyAccepted,
                        vehicleNo,
                        driver,
                        itemPhotoPath,
                        dnPhotoPath,
                        signatureController.exportBitmap()
                    ) {
                        itemCode = ""
                        materialName = ""
                        supplier = ""
                        qtyReceived = ""
                        qtyAccepted = ""
                        vehicleNo = ""
                        driver = ""
                        itemPhotoPath = null
                        dnPhotoPath = null
                        signatureController.clear()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrsaCobalt,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_receiving_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Receiving", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
