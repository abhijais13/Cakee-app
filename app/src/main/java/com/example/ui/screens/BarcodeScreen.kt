package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.entity.BakeryCatalogItem
import com.example.data.local.entity.CakeOrderEntity
import com.example.data.local.entity.OrderStatus
import com.example.ui.BakeryUiState
import com.example.ui.BarcodeLookupResult
import com.example.ui.components.BarcodeCard
import com.example.ui.components.CameraBarcodeScannerPreview
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.PaymentStatusPill
import com.example.util.CurrencyUtils
import com.example.util.DateUtils

@Composable
fun BarcodeScreen(
    state: BakeryUiState,
    onLookupBarcode: (String) -> Unit,
    onClearLookup: () -> Unit,
    onUpdateOrderStatus: (CakeOrderEntity, OrderStatus) -> Unit,
    onOpenReceipt: (CakeOrderEntity) -> Unit,
    onAddCatalogItemToBill: (BakeryCatalogItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchCode by rememberSaveable { mutableStateOf("") }
    var isCameraActive by rememberSaveable { mutableStateOf(false) }
    var cameraPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermissionGranted = granted
        isCameraActive = granted
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Camera Barcode Scanner Section
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Barcode Scanner & Lookup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Scan cake label or enter an order/SKU barcode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isCameraActive) {
                            FilledTonalButton(
                                onClick = { isCameraActive = false },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Stop")
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (cameraPermissionGranted) {
                                        isCameraActive = true
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("start_camera_scanner_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan Camera")
                            }
                        }
                    }

                    if (isCameraActive && cameraPermissionGranted) {
                        Spacer(modifier = Modifier.height(12.dp))
                        CameraBarcodeScannerPreview(
                            onBarcodeDetected = { detected ->
                                searchCode = detected
                                onLookupBarcode(detected)
                                isCameraActive = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchCode,
                            onValueChange = { searchCode = it },
                            label = { Text("Enter Barcode ID") },
                            placeholder = { Text("e.g. PC1001 or PC-CAKE-101") },
                            singleLine = true,
                            trailingIcon = {
                                if (searchCode.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            searchCode = ""
                                            onClearLookup()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear barcode search"
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { onLookupBarcode(searchCode) }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("barcode_search_input")
                        )
                        Button(
                            onClick = { onLookupBarcode(searchCode) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("barcode_lookup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Lookup barcode",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Quick tap test chips
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.orders.take(3).forEach { order ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.clickable {
                                    searchCode = order.barcodeId
                                    onLookupBarcode(order.barcodeId)
                                }
                            ) {
                                Text(
                                    text = "${order.barcodeId} • ${order.customerName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                        state.catalogItems.take(2).forEach { sku ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.clickable {
                                    searchCode = sku.skuBarcode
                                    onLookupBarcode(sku.skuBarcode)
                                }
                            ) {
                                Text(
                                    text = "${sku.skuBarcode} • ${sku.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Lookup Result Card
        when (val result = state.barcodeLookupResult) {
            is BarcodeLookupResult.FoundOrder -> {
                item {
                    val order = result.order
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Order Found",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OrderStatusPill(status = order.orderStatus)
                                    PaymentStatusPill(paymentStatus = order.paymentStatus)
                                }
                            }

                            BarcodeCard(
                                code = order.barcodeId,
                                barHeight = 52.dp,
                                caption = "${order.cakeName} (${order.weight})"
                            )

                            Text(
                                text = "${order.customerName} • ${order.customerPhone}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${order.cakeName} (${order.flavour}, ${order.weight} × ${order.quantity})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Delivery: ${DateUtils.formatDisplayDate(order.deliveryDate)} at ${order.deliveryTime} • Total: ${CurrencyUtils.formatRupees(order.finalTotal)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenReceipt(order) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ReceiptLong,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Receipt")
                                }
                                if (order.orderStatus != OrderStatus.DELIVERED.name) {
                                    Button(
                                        onClick = { onUpdateOrderStatus(order, OrderStatus.DELIVERED) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Mark Delivered")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            is BarcodeLookupResult.FoundCatalog -> {
                item {
                    val item = result.item
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Catalog Cake Found",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            BarcodeCard(
                                code = item.skuBarcode,
                                barHeight = 50.dp,
                                caption = item.name
                            )
                            Text(
                                text = "${item.name} • ${item.flavour} (${item.defaultWeight})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Standard Price: ${CurrencyUtils.formatRupees(item.defaultPrice)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Button(
                                onClick = { onAddCatalogItemToBill(item) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add to New Bill")
                            }
                        }
                    }
                }
            }

            is BarcodeLookupResult.NotFound -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No order or cake SKU found matching \"${result.query}\". Try scanning again or tap a barcode card below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            BarcodeLookupResult.Idle -> Unit
        }

        // Order Barcodes Directory
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Cake Product & Order Barcodes",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        items(state.catalogItems, key = { it.skuBarcode }) { sku ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sku.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${sku.flavour} • ${sku.defaultWeight} • ${CurrencyUtils.formatRupees(sku.defaultPrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onAddCatalogItemToBill(sku) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Bill")
                        }
                    }
                    BarcodeCard(code = sku.skuBarcode, barHeight = 42.dp)
                }
            }
        }

        items(state.orders.take(10), key = { "order_bc_${it.id}" }) { order ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${order.customerName} • ${order.cakeName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Delivery: ${DateUtils.formatShortDate(order.deliveryDate)} ${order.deliveryTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OrderStatusPill(status = order.orderStatus)
                    }
                    BarcodeCard(
                        code = order.barcodeId,
                        barHeight = 44.dp,
                        modifier = Modifier.clickable {
                            searchCode = order.barcodeId
                            onLookupBarcode(order.barcodeId)
                        }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
