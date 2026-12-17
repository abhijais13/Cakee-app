package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PoonamCakeDatabase
import com.example.data.local.entity.BakeryCatalogItem
import com.example.data.local.entity.CakeOrderEntity
import com.example.data.local.entity.DiscountType
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.PaymentStatus
import com.example.data.repository.BakeryRepository
import com.example.util.BakeryNotificationHelper
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface BarcodeLookupResult {
    data object Idle : BarcodeLookupResult
    data class FoundOrder(val order: CakeOrderEntity) : BarcodeLookupResult
    data class FoundCatalog(val item: BakeryCatalogItem) : BarcodeLookupResult
    data class NotFound(val query: String) : BarcodeLookupResult
}

data class BakeryUiState(
    val orders: List<CakeOrderEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val catalogItems: List<BakeryCatalogItem> = emptyList(),
    val todayIso: String = DateUtils.todayIso(),
    val todaySales: Double = 0.0,
    val todayExpenses: Double = 0.0,
    val todayNetProfit: Double = 0.0,
    val todayDeliveries: List<CakeOrderEntity> = emptyList(),
    val todayPendingReminders: List<CakeOrderEntity> = emptyList(),
    val selectedOrderForReceipt: CakeOrderEntity? = null,
    val barcodeLookupResult: BarcodeLookupResult = BarcodeLookupResult.Idle,
    val prefillCatalogItem: BakeryCatalogItem? = null,
    val notificationsGranted: Boolean = false,
    val snackbarMessage: String? = null
)

class BakeryViewModel(application: Application) : AndroidViewModel(application) {
    private val database = PoonamCakeDatabase.getInstance(application)
    private val repository = BakeryRepository(
        orderDao = database.cakeOrderDao(),
        expenseDao = database.expenseDao()
    )

    private val selectedOrderForReceipt = MutableStateFlow<CakeOrderEntity?>(null)
    private val barcodeLookupResult = MutableStateFlow<BarcodeLookupResult>(BarcodeLookupResult.Idle)
    private val prefillCatalogItem = MutableStateFlow<BakeryCatalogItem?>(null)
    private val notificationsGranted = MutableStateFlow(
        BakeryNotificationHelper.hasNotificationPermission(application)
    )
    private val snackbarMessage = MutableStateFlow<String?>(null)

    private data class EphemeralState(
        val receiptOrder: CakeOrderEntity?,
        val lookupResult: BarcodeLookupResult,
        val prefillItem: BakeryCatalogItem?,
        val notificationsGranted: Boolean,
        val snackbar: String?
    )

    private val ephemeralFlow = combine(
        selectedOrderForReceipt,
        barcodeLookupResult,
        prefillCatalogItem,
        notificationsGranted,
        snackbarMessage
    ) { receipt, lookup, prefill, notifGranted, snack ->
        EphemeralState(receipt, lookup, prefill, notifGranted, snack)
    }

    val uiState: StateFlow<BakeryUiState> = combine(
        repository.allOrders,
        repository.allExpenses,
        ephemeralFlow
    ) { orders, expenses, ephemeral ->
        val today = DateUtils.todayIso()
        val todaySales = orders
            .filter { it.orderDate == today }
            .sumOf { it.finalTotal }
        val todayExpenses = expenses
            .filter { it.expenseDate == today }
            .sumOf { it.cost }
        val todayDeliveries = orders
            .filter { it.deliveryDate == today }
            .sortedWith(
                compareBy<CakeOrderEntity> {
                    when (it.orderStatus) {
                        OrderStatus.PENDING.name -> 0
                        OrderStatus.READY.name -> 1
                        else -> 2
                    }
                }.thenBy { it.deliveryTime }
            )
        val todayPendingReminders = todayDeliveries.filter {
            it.orderStatus != OrderStatus.DELIVERED.name
        }

        // Keep receipt dialog synced if order status changed
        val refreshedReceipt = ephemeral.receiptOrder?.let { current ->
            orders.firstOrNull { it.id == current.id } ?: current
        }

        // Keep barcode lookup result synced if order status changed
        val refreshedLookup = when (val lookup = ephemeral.lookupResult) {
            is BarcodeLookupResult.FoundOrder -> {
                val updated = orders.firstOrNull { it.id == lookup.order.id }
                if (updated != null) BarcodeLookupResult.FoundOrder(updated) else lookup
            }
            else -> lookup
        }

        BakeryUiState(
            orders = orders,
            expenses = expenses,
            catalogItems = repository.catalogItems,
            todayIso = today,
            todaySales = todaySales,
            todayExpenses = todayExpenses,
            todayNetProfit = todaySales - todayExpenses,
            todayDeliveries = todayDeliveries,
            todayPendingReminders = todayPendingReminders,
            selectedOrderForReceipt = refreshedReceipt,
            barcodeLookupResult = refreshedLookup,
            prefillCatalogItem = ephemeral.prefillItem,
            notificationsGranted = ephemeral.notificationsGranted,
            snackbarMessage = ephemeral.snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BakeryUiState(
            catalogItems = repository.catalogItems,
            notificationsGranted = BakeryNotificationHelper.hasNotificationPermission(application)
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureSeedData()
        }
    }

    fun refreshNotificationPermission() {
        notificationsGranted.value =
            BakeryNotificationHelper.hasNotificationPermission(getApplication())
    }

    fun triggerTodayDeliveryNotifications() {
        val context = getApplication<Application>()
        refreshNotificationPermission()
        val reminders = uiState.value.todayPendingReminders
        if (reminders.isEmpty()) {
            snackbarMessage.value = "All cakes due today are already delivered!"
            return
        }
        val sent = BakeryNotificationHelper.sendTodayDeliveryReminders(context, reminders)
        snackbarMessage.value = if (sent > 0) {
            "Sent $sent delivery reminder notification${if (sent > 1) "s" else ""}!"
        } else {
            "Please allow notification permission to receive delivery alerts."
        }
    }

    fun createOrder(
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
    ) {
        viewModelScope.launch {
            val safeQty = quantity.coerceAtLeast(1)
            val subtotal = basePrice.coerceAtLeast(0.0) * safeQty
            val discountAmt = when (discountType) {
                DiscountType.AMOUNT -> discountValue.coerceIn(0.0, subtotal)
                DiscountType.PERCENT -> ((subtotal * discountValue.coerceIn(0.0, 100.0)) / 100.0)
                    .let { (it * 100.0).roundToInt() / 100.0 }
            }
            val finalTotal = (subtotal - discountAmt).coerceAtLeast(0.0)

            val existingBarcodes = uiState.value.orders.map { it.barcodeId }.toSet()
            var seq = 1001 + uiState.value.orders.size
            var candidate = "PC$seq"
            while (candidate in existingBarcodes) {
                seq++
                candidate = "PC$seq"
            }

            val entity = CakeOrderEntity(
                barcodeId = candidate,
                customerName = customerName.trim(),
                customerPhone = customerPhone.trim(),
                cakeName = cakeName.trim(),
                flavour = flavour.trim(),
                weight = weight.trim(),
                quantity = safeQty,
                basePrice = basePrice,
                discountType = discountType.name,
                discountValue = discountValue,
                discountAmount = discountAmt,
                finalTotal = finalTotal,
                paymentStatus = paymentStatus.name,
                orderStatus = OrderStatus.PENDING.name,
                orderDate = orderDate,
                deliveryDate = deliveryDate,
                deliveryTime = deliveryTime,
                notes = notes.trim()
            )
            val newId = repository.insertOrder(entity)
            val savedOrder = entity.copy(id = newId)
            selectedOrderForReceipt.value = savedOrder
            prefillCatalogItem.value = null
            snackbarMessage.value = "Order $candidate saved & bill generated!"

            if (deliveryDate == DateUtils.todayIso() && notificationsGranted.value) {
                BakeryNotificationHelper.sendTodayDeliveryReminders(
                    getApplication(),
                    listOf(savedOrder)
                )
            }
        }
    }

    fun addExpense(
        itemName: String,
        supplier: String,
        cost: Double,
        expenseDate: String,
        category: String
    ) {
        viewModelScope.launch {
            repository.insertExpense(
                ExpenseEntity(
                    itemName = itemName.trim(),
                    supplier = supplier.trim(),
                    cost = cost.coerceAtLeast(0.0),
                    expenseDate = expenseDate,
                    category = category
                )
            )
            snackbarMessage.value = "Purchase expense logged!"
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            snackbarMessage.value = "Expense removed."
        }
    }

    fun updateOrderStatus(order: CakeOrderEntity, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(order.id, status)
            snackbarMessage.value = "${order.barcodeId} marked as ${status.label}"
        }
    }

    fun updatePaymentStatus(order: CakeOrderEntity, paymentStatus: PaymentStatus) {
        viewModelScope.launch {
            repository.updatePaymentStatus(order.id, paymentStatus)
            snackbarMessage.value = "${order.barcodeId} payment updated to ${paymentStatus.label}"
        }
    }

    fun deleteOrder(order: CakeOrderEntity) {
        viewModelScope.launch {
            repository.deleteOrder(order)
            snackbarMessage.value = "Order ${order.barcodeId} deleted."
        }
    }

    fun lookupBarcode(rawCode: String) {
        val code = rawCode.trim()
        if (code.isEmpty()) return
        viewModelScope.launch {
            val matchedOrder = repository.findOrderByBarcode(code)
            if (matchedOrder != null) {
                barcodeLookupResult.value = BarcodeLookupResult.FoundOrder(matchedOrder)
                return@launch
            }
            val matchedCatalog = repository.findCatalogItemByBarcode(code)
            if (matchedCatalog != null) {
                barcodeLookupResult.value = BarcodeLookupResult.FoundCatalog(matchedCatalog)
                return@launch
            }
            barcodeLookupResult.value = BarcodeLookupResult.NotFound(code)
        }
    }

    fun clearBarcodeLookup() {
        barcodeLookupResult.value = BarcodeLookupResult.Idle
    }

    fun selectCatalogItemForBilling(item: BakeryCatalogItem) {
        prefillCatalogItem.value = item
    }

    fun clearPrefillCatalogItem() {
        prefillCatalogItem.update { null }
    }

    fun openReceipt(order: CakeOrderEntity) {
        selectedOrderForReceipt.value = order
    }

    fun closeReceipt() {
        selectedOrderForReceipt.value = null
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }
}
