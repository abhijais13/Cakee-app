package com.example.data.repository

import com.example.data.local.dao.CakeOrderDao
import com.example.data.local.dao.ExpenseDao
import com.example.data.local.entity.BakeryCatalogItem
import com.example.data.local.entity.CakeOrderEntity
import com.example.data.local.entity.DiscountType
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.OrderStatus
import com.example.data.local.entity.PaymentStatus
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow

class BakeryRepository(
    private val orderDao: CakeOrderDao,
    private val expenseDao: ExpenseDao
) {
    val allOrders: Flow<List<CakeOrderEntity>> = orderDao.observeAllOrders()
    val allExpenses: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()

    val catalogItems: List<BakeryCatalogItem> = listOf(
        BakeryCatalogItem(
            skuBarcode = "PC-CAKE-101",
            name = "Belgian Truffle Celebration",
            flavour = "Dark Chocolate Truffle",
            defaultWeight = "1 kg",
            defaultPrice = 950.0
        ),
        BakeryCatalogItem(
            skuBarcode = "PC-CAKE-102",
            name = "Strawberry Rose Cream",
            flavour = "Fresh Strawberry",
            defaultWeight = "1 kg",
            defaultPrice = 850.0
        ),
        BakeryCatalogItem(
            skuBarcode = "PC-CAKE-103",
            name = "Royal Rasmalai Fusion",
            flavour = "Rasmalai Pistachio",
            defaultWeight = "1 kg",
            defaultPrice = 1100.0
        ),
        BakeryCatalogItem(
            skuBarcode = "PC-CAKE-104",
            name = "Classic Black Forest",
            flavour = "Chocolate Cherry",
            defaultWeight = "0.5 kg",
            defaultPrice = 500.0
        ),
        BakeryCatalogItem(
            skuBarcode = "PC-CAKE-105",
            name = "Butterscotch Crunch",
            flavour = "Caramel Butterscotch",
            defaultWeight = "1 kg",
            defaultPrice = 780.0
        ),
        BakeryCatalogItem(
            skuBarcode = "PC-CAKE-106",
            name = "Red Velvet Cream Cheese",
            flavour = "Red Velvet",
            defaultWeight = "1 kg",
            defaultPrice = 1050.0
        )
    )

    suspend fun ensureSeedData() {
        val today = DateUtils.todayIso()
        val yesterday = DateUtils.offsetDaysIso(-1)
        val twoDaysAgo = DateUtils.offsetDaysIso(-2)
        val tomorrow = DateUtils.offsetDaysIso(1)

        if (orderDao.getOrderCount() == 0) {
            val sampleOrders = listOf(
                CakeOrderEntity(
                    barcodeId = "PC1001",
                    customerName = "Aarav Sharma",
                    customerPhone = "9820411234",
                    cakeName = "Strawberry Rose Cream",
                    flavour = "Fresh Strawberry",
                    weight = "1.5 kg",
                    quantity = 1,
                    basePrice = 1250.0,
                    discountType = DiscountType.AMOUNT.name,
                    discountValue = 100.0,
                    discountAmount = 100.0,
                    finalTotal = 1150.0,
                    paymentStatus = PaymentStatus.ADVANCE.name,
                    orderStatus = OrderStatus.PENDING.name,
                    orderDate = yesterday,
                    deliveryDate = today,
                    deliveryTime = "04:30 PM",
                    notes = "Write 'Happy Birthday Ananya' in pink icing"
                ),
                CakeOrderEntity(
                    barcodeId = "PC1002",
                    customerName = "Meera Patel",
                    customerPhone = "9876543210",
                    cakeName = "Royal Rasmalai Fusion",
                    flavour = "Rasmalai Pistachio",
                    weight = "1 kg",
                    quantity = 1,
                    basePrice = 1100.0,
                    discountType = DiscountType.PERCENT.name,
                    discountValue = 10.0,
                    discountAmount = 110.0,
                    finalTotal = 990.0,
                    paymentStatus = PaymentStatus.PAID.name,
                    orderStatus = OrderStatus.READY.name,
                    orderDate = today,
                    deliveryDate = today,
                    deliveryTime = "06:00 PM",
                    notes = "Eggless, extra pistachio garnish"
                ),
                CakeOrderEntity(
                    barcodeId = "PC1003",
                    customerName = "Rohan Verma",
                    customerPhone = "9911223344",
                    cakeName = "Belgian Truffle Celebration",
                    flavour = "Dark Chocolate Truffle",
                    weight = "1 kg",
                    quantity = 2,
                    basePrice = 950.0,
                    discountType = DiscountType.AMOUNT.name,
                    discountValue = 150.0,
                    discountAmount = 150.0,
                    finalTotal = 1750.0,
                    paymentStatus = PaymentStatus.PAID.name,
                    orderStatus = OrderStatus.DELIVERED.name,
                    orderDate = today,
                    deliveryDate = today,
                    deliveryTime = "11:30 AM",
                    notes = "Office anniversary celebration"
                ),
                CakeOrderEntity(
                    barcodeId = "PC1004",
                    customerName = "Kavita Joshi",
                    customerPhone = "9819055678",
                    cakeName = "Red Velvet Cream Cheese",
                    flavour = "Red Velvet",
                    weight = "2 kg",
                    quantity = 1,
                    basePrice = 2000.0,
                    discountType = DiscountType.PERCENT.name,
                    discountValue = 5.0,
                    discountAmount = 100.0,
                    finalTotal = 1900.0,
                    paymentStatus = PaymentStatus.PENDING.name,
                    orderStatus = OrderStatus.PENDING.name,
                    orderDate = today,
                    deliveryDate = tomorrow,
                    deliveryTime = "05:00 PM",
                    notes = "Heart-shaped 2-tier design"
                ),
                CakeOrderEntity(
                    barcodeId = "PC1005",
                    customerName = "Siddharth Nair",
                    customerPhone = "9765412098",
                    cakeName = "Butterscotch Crunch",
                    flavour = "Caramel Butterscotch",
                    weight = "1 kg",
                    quantity = 1,
                    basePrice = 780.0,
                    discountType = DiscountType.AMOUNT.name,
                    discountValue = 0.0,
                    discountAmount = 0.0,
                    finalTotal = 780.0,
                    paymentStatus = PaymentStatus.PAID.name,
                    orderStatus = OrderStatus.DELIVERED.name,
                    orderDate = twoDaysAgo,
                    deliveryDate = yesterday,
                    deliveryTime = "07:15 PM",
                    notes = ""
                )
            )
            orderDao.insertOrders(sampleOrders)
        }

        if (expenseDao.getExpenseCount() == 0) {
            val sampleExpenses = listOf(
                ExpenseEntity(
                    itemName = "Tropolite Whipping Cream (6x1L)",
                    supplier = "Shree Sai Dairy Mart",
                    cost = 1080.0,
                    expenseDate = today,
                    category = "Ingredients"
                ),
                ExpenseEntity(
                    itemName = "10-inch Gold Cake Boxes (30 pcs)",
                    supplier = "PackWell Bakery Supplies",
                    cost = 640.0,
                    expenseDate = today,
                    category = "Packaging"
                ),
                ExpenseEntity(
                    itemName = "Dark Compound Chocolate (5 kg)",
                    supplier = "Morde Cocoa Traders",
                    cost = 1450.0,
                    expenseDate = yesterday,
                    category = "Ingredients"
                )
            )
            expenseDao.insertExpenses(sampleExpenses)
        }
    }

    suspend fun insertOrder(order: CakeOrderEntity): Long {
        return orderDao.insertOrder(order)
    }

    suspend fun findOrderByBarcode(barcodeId: String): CakeOrderEntity? {
        return orderDao.getOrderByBarcode(barcodeId.trim().uppercase())
    }

    fun findCatalogItemByBarcode(barcodeId: String): BakeryCatalogItem? {
        return catalogItems.firstOrNull {
            it.skuBarcode.equals(barcodeId.trim(), ignoreCase = true)
        }
    }

    suspend fun updateOrderStatus(orderId: Long, status: OrderStatus) {
        orderDao.updateOrderStatus(orderId, status.name)
    }

    suspend fun updatePaymentStatus(orderId: Long, paymentStatus: PaymentStatus) {
        orderDao.updatePaymentStatus(orderId, paymentStatus.name)
    }

    suspend fun deleteOrder(order: CakeOrderEntity) {
        orderDao.deleteOrder(order)
    }

    suspend fun insertExpense(expense: ExpenseEntity): Long {
        return expenseDao.insertExpense(expense)
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.deleteExpense(expense)
    }
}
