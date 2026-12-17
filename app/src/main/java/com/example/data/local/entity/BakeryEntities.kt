package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class DiscountType(val label: String) {
    AMOUNT("₹ Off"),
    PERCENT("% Off")
}

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    ADVANCE("Advance"),
    PENDING("Pending")
}

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    READY("Ready"),
    DELIVERED("Delivered")
}

@Entity(
    tableName = "cake_orders",
    indices = [Index(value = ["barcodeId"], unique = true)]
)
data class CakeOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barcodeId: String,
    val customerName: String,
    val customerPhone: String,
    val cakeName: String,
    val flavour: String,
    val weight: String,
    val quantity: Int,
    val basePrice: Double,
    val discountType: String,
    val discountValue: Double,
    val discountAmount: Double,
    val finalTotal: Double,
    val paymentStatus: String,
    val orderStatus: String,
    val orderDate: String,
    val deliveryDate: String,
    val deliveryTime: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemName: String,
    val supplier: String,
    val cost: Double,
    val expenseDate: String,
    val category: String = "Ingredients",
    val createdAt: Long = System.currentTimeMillis()
)

data class BakeryCatalogItem(
    val skuBarcode: String,
    val name: String,
    val flavour: String,
    val defaultWeight: String,
    val defaultPrice: Double
)
