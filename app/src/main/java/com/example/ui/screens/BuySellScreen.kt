package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.DiscountType
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PaymentStatus
import com.example.ui.BakeryUiState
import com.example.ui.theme.ExpenseRed
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

private enum class DateTarget { ORDER_DATE, DELIVERY_DATE, EXPENSE_DATE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuySellScreen(
    state: BakeryUiState,
    onCreateOrder: (
        customerName: String,
        customerPhone: String,
        cakeName: String,
        flavour: String,
        weight: String,
        quantity: Int,
        basePrice: Double,
        discountType: DiscountType,
        discountValue: Double,
        paymentStatus: PaymentStatus,
        orderDate: String,
        deliveryDate: String,
        deliveryTime: String,
        notes: String
    ) -> Unit,
    onAddExpense: (
        itemName: String,
        supplier: String,
        cost: Double,
        expenseDate: String,
        category: String
    ) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onOpenScanner: () -> Unit,
    onConsumedPrefill: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMode by rememberSaveable { mutableIntStateOf(0) } // 0 = New Sale, 1 = Purchase/Expense

    // Sale / Order form state
    var customerName by rememberSaveable { mutableStateOf("") }
    var customerPhone by rememberSaveable { mutableStateOf("") }
    var cakeName by rememberSaveable { mutableStateOf("") }
    var flavour by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("1 kg") }
    var quantityText by rememberSaveable { mutableStateOf("1") }
    var basePriceText by rememberSaveable { mutableStateOf("") }
    var discountType by rememberSaveable { mutableStateOf(DiscountType.AMOUNT) }
    var discountValueText by rememberSaveable { mutableStateOf("0") }
    var paymentStatus by rememberSaveable { mutableStateOf(PaymentStatus.PAID) }
    var orderDate by rememberSaveable { mutableStateOf(DateUtils.todayIso()) }
    var deliveryDate by rememberSaveable { mutableStateOf(DateUtils.todayIso()) }
    var deliveryTime by rememberSaveable { mutableStateOf("05:00 PM") }
    var notes by rememberSaveable { mutableStateOf("") }
    var formError by rememberSaveable { mutableStateOf<String?>(null) }

    // Expense form state
    var expenseItemName by rememberSaveable { mutableStateOf("") }
    var expenseSupplier by rememberSaveable { mutableStateOf("") }
    var expenseCostText by rememberSaveable { mutableStateOf("") }
    var expenseCategory by rememberSaveable { mutableStateOf("Ingredients") }
    var expenseDate by rememberSaveable { mutableStateOf(DateUtils.todayIso()) }
    var expenseError by rememberSaveable { mutableStateOf<String?>(null) }

    // Date & Time pickers
    var activeDateTarget by remember { mutableStateOf<DateTarget?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.prefillCatalogItem) {
        val prefill = state.prefillCatalogItem
        if (prefill != null) {
            selectedMode = 0
            cakeName = prefill.name
            flavour = prefill.flavour
            weight = prefill.defaultWeight
            basePriceText = prefill.defaultPrice.toInt().toString()
            onConsumedPrefill()
        }
    }

    val qty = quantityText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val basePrice = basePriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val subtotal = basePrice * qty
    val rawDiscount = discountValueText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discountAmount = when (discountType) {
        DiscountType.AMOUNT -> rawDiscount.coerceIn(0.0, subtotal)
        DiscountType.PERCENT -> ((subtotal * rawDiscount.coerceIn(0.0, 100.0)) / 100.0)
            .let { (it * 100.0).roundToInt() / 100.0 }
    }
    val finalTotal = (subtotal - discountAmount).coerceAtLeast(0.0)

    if (activeDateTarget != null) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            val picked = sdf.format(Date(millis))
                            when (activeDateTarget) {
                                DateTarget.ORDER_DATE -> orderDate = picked
                                DateTarget.DELIVERY_DATE -> deliveryDate = picked
                                DateTarget.EXPENSE_DATE -> expenseDate = picked
                                null -> Unit
                            }
                        }
                        activeDateTarget = null
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { activeDateTarget = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(initialHour = 17, initialMinute = 0)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Delivery Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deliveryTime = DateUtils.formatTime12Hour(
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        showTimePicker = false
                    }
                ) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("mode_new_sale_button")
                ) {
                    Text("New Sale / Order")
                }
                SegmentedButton(
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("mode_expense_button")
                ) {
                    Text("Purchase / Expense")
                }
            }
        }

        if (selectedMode == 0) {
            // Quick-Fill Catalog Bar
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Quick-Fill Signature Cakes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onOpenScanner) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Scan SKU")
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.catalogItems.forEach { item ->
                                FilterChip(
                                    selected = cakeName.equals(item.name, ignoreCase = true),
                                    onClick = {
                                        cakeName = item.name
                                        flavour = item.flavour
                                        weight = item.defaultWeight
                                        basePriceText = item.defaultPrice.toInt().toString()
                                    },
                                    label = {
                                        Text("${item.name} (${CurrencyUtils.formatRupees(item.defaultPrice)})")
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Customer & Cake Details Form
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Customer & Cake Details",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it; formError = null },
                            label = { Text("Customer Name *") },
                            placeholder = { Text("e.g. Priya Deshmukh") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_customer_name_input")
                        )

                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("Phone Number") },
                            placeholder = { Text("e.g. 9820123456") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_phone_input")
                        )

                        OutlinedTextField(
                            value = cakeName,
                            onValueChange = { cakeName = it; formError = null },
                            label = { Text("Cake Name / Item *") },
                            placeholder = { Text("e.g. Belgian Truffle Celebration") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_cake_name_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = flavour,
                                onValueChange = { flavour = it },
                                label = { Text("Flavour") },
                                placeholder = { Text("Chocolate") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = weight,
                                onValueChange = { weight = it },
                                label = { Text("Weight") },
                                placeholder = { Text("1 kg") },
                                singleLine = true,
                                modifier = Modifier.weight(0.75f)
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("0.5 kg", "1 kg", "1.5 kg", "2 kg", "3 kg").forEach { w ->
                                FilterChip(
                                    selected = weight == w,
                                    onClick = { weight = w },
                                    label = { Text(w) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = quantityText,
                                onValueChange = { quantityText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Qty") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.55f)
                            )
                            OutlinedTextField(
                                value = basePriceText,
                                onValueChange = {
                                    basePriceText = it.filter { ch -> ch.isDigit() || ch == '.' }
                                    formError = null
                                },
                                label = { Text("Base Price (₹) *") },
                                placeholder = { Text("850") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pos_base_price_input")
                            )
                        }

                        // Discount row (₹ vs %)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Discount",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(0.9f)) {
                                    DiscountType.entries.forEachIndexed { idx, type ->
                                        SegmentedButton(
                                            selected = discountType == type,
                                            onClick = { discountType = type },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = idx,
                                                count = DiscountType.entries.size
                                            )
                                        ) {
                                            Text(type.label)
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = discountValueText,
                                    onValueChange = {
                                        discountValueText = it.filter { ch -> ch.isDigit() || ch == '.' }
                                    },
                                    label = {
                                        Text(if (discountType == DiscountType.AMOUNT) "Amount (₹)" else "Percent (%)")
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pos_discount_input")
                                )
                            }
                        }

                        // Dates & Time
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PickerSummaryField(
                                label = "Order Date",
                                value = DateUtils.formatShortDate(orderDate),
                                icon = Icons.Filled.CalendarToday,
                                onClick = { activeDateTarget = DateTarget.ORDER_DATE },
                                modifier = Modifier.weight(1f)
                            )
                            PickerSummaryField(
                                label = "Delivery Date",
                                value = DateUtils.formatShortDate(deliveryDate),
                                icon = Icons.Filled.CalendarToday,
                                onClick = { activeDateTarget = DateTarget.DELIVERY_DATE },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        PickerSummaryField(
                            label = "Delivery Time",
                            value = deliveryTime,
                            icon = Icons.Filled.Schedule,
                            onClick = { showTimePicker = true },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Payment Status
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Payment Status",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaymentStatus.entries.forEach { status ->
                                    FilterChip(
                                        selected = paymentStatus == status,
                                        onClick = { paymentStatus = status },
                                        label = { Text(status.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Cake Message / Special Notes") },
                            placeholder = { Text("e.g. Happy Birthday, Eggless") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Live Calculated Total Breakdown Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Subtotal ($qty × ${CurrencyUtils.formatRupees(basePrice)})")
                                    Text(
                                        CurrencyUtils.formatRupees(subtotal),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (discountAmount > 0.0) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Discount", color = ExpenseRed)
                                        Text(
                                            "- ${CurrencyUtils.formatRupees(discountAmount)}",
                                            color = ExpenseRed,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Final Total",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = CurrencyUtils.formatRupees(finalTotal),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (formError != null) {
                            Text(
                                text = formError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = {
                                when {
                                    customerName.isBlank() -> formError = "Please enter customer name."
                                    cakeName.isBlank() -> formError = "Please enter cake name or select a signature cake."
                                    basePrice <= 0.0 -> formError = "Please enter a valid base price in ₹."
                                    else -> {
                                        onCreateOrder(
                                            customerName,
                                            customerPhone,
                                            cakeName,
                                            flavour.ifBlank { "Classic" },
                                            weight.ifBlank { "1 kg" },
                                            qty,
                                            basePrice,
                                            discountType,
                                            rawDiscount,
                                            paymentStatus,
                                            orderDate,
                                            deliveryDate,
                                            deliveryTime,
                                            notes
                                        )
                                        customerName = ""
                                        customerPhone = ""
                                        cakeName = ""
                                        flavour = ""
                                        weight = "1 kg"
                                        quantityText = "1"
                                        basePriceText = ""
                                        discountValueText = "0"
                                        notes = ""
                                        formError = null
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_bill_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Receipt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Order & Generate Bill")
                        }
                    }
                }
            }
        } else {
            // Purchase / Expense Log Form
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Log Raw Material / Purchase",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Maida Flour (10 kg)" to "Ingredients",
                                "Whipping Cream (5L)" to "Ingredients",
                                "Cake Boxes (50 pcs)" to "Packaging",
                                "Dark Chocolate" to "Ingredients",
                                "Gas / Oven Utility" to "Utilities"
                            ).forEach { (preset, cat) ->
                                FilterChip(
                                    selected = expenseItemName == preset,
                                    onClick = {
                                        expenseItemName = preset
                                        expenseCategory = cat
                                    },
                                    label = { Text(preset) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = expenseItemName,
                            onValueChange = { expenseItemName = it; expenseError = null },
                            label = { Text("Item Name *") },
                            placeholder = { Text("e.g. Whipping Cream, Boxes") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_item_input")
                        )

                        OutlinedTextField(
                            value = expenseSupplier,
                            onValueChange = { expenseSupplier = it },
                            label = { Text("Supplier Name") },
                            placeholder = { Text("e.g. Shree Sai Dairy Mart") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_supplier_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = expenseCostText,
                                onValueChange = {
                                    expenseCostText = it.filter { ch -> ch.isDigit() || ch == '.' }
                                    expenseError = null
                                },
                                label = { Text("Cost (₹) *") },
                                placeholder = { Text("650") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("expense_cost_input")
                            )
                            PickerSummaryField(
                                label = "Date",
                                value = DateUtils.formatShortDate(expenseDate),
                                icon = Icons.Filled.CalendarToday,
                                onClick = { activeDateTarget = DateTarget.EXPENSE_DATE },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Ingredients", "Packaging", "Utilities", "Other").forEach { cat ->
                                FilterChip(
                                    selected = expenseCategory == cat,
                                    onClick = { expenseCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }

                        if (expenseError != null) {
                            Text(
                                text = expenseError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = {
                                val cost = expenseCostText.toDoubleOrNull() ?: 0.0
                                when {
                                    expenseItemName.isBlank() -> expenseError = "Please enter purchased item name."
                                    cost <= 0.0 -> expenseError = "Please enter a valid cost in ₹."
                                    else -> {
                                        onAddExpense(
                                            expenseItemName,
                                            expenseSupplier.ifBlank { "Local Market" },
                                            cost,
                                            expenseDate,
                                            expenseCategory
                                        )
                                        expenseItemName = ""
                                        expenseSupplier = ""
                                        expenseCostText = ""
                                        expenseError = null
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("log_expense_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Purchase Expense")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Purchases & Expenses",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Today: ${CurrencyUtils.formatRupees(state.todayExpenses)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ExpenseRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            items(state.expenses, key = { it.id }) { expense ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = expense.itemName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${expense.supplier} • ${expense.category} • ${DateUtils.formatShortDate(expense.expenseDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = CurrencyUtils.formatRupees(expense.cost),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed
                            )
                            IconButton(onClick = { onDeleteExpense(expense) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete expense",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun PickerSummaryField(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
