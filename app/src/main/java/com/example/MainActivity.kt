package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.entity.OrderStatus
import com.example.ui.BakeryViewModel
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.ReceiptDialog
import com.example.ui.screens.BarcodeScreen
import com.example.ui.screens.BuySellScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.theme.PoonamCakeTheme

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_BUY_SELL = "buy_sell"
const val ROUTE_BARCODE = "barcode"
const val ROUTE_ORDERS = "orders"

private data class BakeryNavDestination(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bakeryDestinations = listOf(
    BakeryNavDestination(
        route = ROUTE_DASHBOARD,
        labelResId = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_dashboard"
    ),
    BakeryNavDestination(
        route = ROUTE_BUY_SELL,
        labelResId = R.string.nav_pos,
        selectedIcon = Icons.Filled.PointOfSale,
        unselectedIcon = Icons.Outlined.PointOfSale,
        testTag = "nav_buy_sell"
    ),
    BakeryNavDestination(
        route = ROUTE_BARCODE,
        labelResId = R.string.nav_scanner,
        selectedIcon = Icons.Filled.QrCodeScanner,
        unselectedIcon = Icons.Outlined.QrCodeScanner,
        testTag = "nav_barcode"
    ),
    BakeryNavDestination(
        route = ROUTE_ORDERS,
        labelResId = R.string.nav_orders,
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "nav_orders"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PoonamCakeTheme {
                PoonamCakeApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoonamCakeApp(
    viewModel: BakeryViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD
    val snackbarHostState = remember { SnackbarHostState() }
    var showNotificationsSheet by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshNotificationPermission()
        if (granted) {
            viewModel.triggerTodayDeliveryNotifications()
        }
    }

    val requestOrTriggerNotifications: () -> Unit = {
        if (!state.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.triggerTodayDeliveryNotifications()
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    navigationIcon = {
                        Icon(
                            imageVector = Icons.Filled.Cake,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .size(24.dp)
                        )
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier.testTag("top_bell_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (state.todayPendingReminders.isNotEmpty()) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text("${state.todayPendingReminders.size}")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        bakeryDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToRoute(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelResId)
                                    )
                                },
                                label = { Text(stringResource(dest.labelResId)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        bakeryDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelResId)
                                    )
                                },
                                label = { Text(stringResource(dest.labelResId)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                state = state,
                                onNavigateToPos = { navigateToRoute(ROUTE_BUY_SELL) },
                                onNavigateToScanner = { navigateToRoute(ROUTE_BARCODE) },
                                onNavigateToOrders = { navigateToRoute(ROUTE_ORDERS) },
                                onEnableOrTriggerNotifications = requestOrTriggerNotifications,
                                onUpdateOrderStatus = { order, status ->
                                    viewModel.updateOrderStatus(order, status)
                                },
                                onOpenReceipt = { order ->
                                    viewModel.openReceipt(order)
                                }
                            )
                        }

                        composable(ROUTE_BUY_SELL) {
                            BuySellScreen(
                                state = state,
                                onCreateOrder = { cName, cPhone, cake, flav, wt, qty, price, dType, dVal, pay, oDate, dDate, dTime, notes ->
                                    viewModel.createOrder(
                                        customerName = cName,
                                        customerPhone = cPhone,
                                        cakeName = cake,
                                        flavour = flav,
                                        weight = wt,
                                        quantity = qty,
                                        basePrice = price,
                                        discountType = dType,
                                        discountValue = dVal,
                                        paymentStatus = pay,
                                        orderDate = oDate,
                                        deliveryDate = dDate,
                                        deliveryTime = dTime,
                                        notes = notes
                                    )
                                },
                                onAddExpense = { item, supplier, cost, date, cat ->
                                    viewModel.addExpense(item, supplier, cost, date, cat)
                                },
                                onDeleteExpense = { expense ->
                                    viewModel.deleteExpense(expense)
                                },
                                onOpenScanner = { navigateToRoute(ROUTE_BARCODE) },
                                onConsumedPrefill = { viewModel.clearPrefillCatalogItem() }
                            )
                        }

                        composable(ROUTE_BARCODE) {
                            BarcodeScreen(
                                state = state,
                                onLookupBarcode = { code -> viewModel.lookupBarcode(code) },
                                onClearLookup = { viewModel.clearBarcodeLookup() },
                                onUpdateOrderStatus = { order, status ->
                                    viewModel.updateOrderStatus(order, status)
                                },
                                onOpenReceipt = { order -> viewModel.openReceipt(order) },
                                onAddCatalogItemToBill = { sku ->
                                    viewModel.selectCatalogItemForBilling(sku)
                                    navigateToRoute(ROUTE_BUY_SELL)
                                }
                            )
                        }

                        composable(ROUTE_ORDERS) {
                            OrdersScreen(
                                state = state,
                                onUpdateOrderStatus = { order, status ->
                                    viewModel.updateOrderStatus(order, status)
                                },
                                onOpenReceipt = { order -> viewModel.openReceipt(order) },
                                onDeleteOrder = { order -> viewModel.deleteOrder(order) }
                            )
                        }
                    }
                }
            }
        }
    }

    state.selectedOrderForReceipt?.let { receiptOrder ->
        ReceiptDialog(
            order = receiptOrder,
            onDismiss = { viewModel.closeReceipt() }
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            pendingTodayOrders = state.todayPendingReminders,
            notificationsGranted = state.notificationsGranted,
            onRequestEnableNotifications = requestOrTriggerNotifications,
            onSendAlertsNow = { viewModel.triggerTodayDeliveryNotifications() },
            onMarkDelivered = { order ->
                viewModel.updateOrderStatus(order, OrderStatus.DELIVERED)
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}
