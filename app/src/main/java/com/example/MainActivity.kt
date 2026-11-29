package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.StockMovementType
import com.example.ui.MainViewModel
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProductFormScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ExpiryTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExpiryTrackerTheme {
                ExpiryTrackerRoot()
            }
        }
    }
}

private data class TopNavItem(
    val label: String,
    val route: AppRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun ExpiryTrackerRoot(viewModel: MainViewModel = viewModel()) {
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    MainAppShell(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState
    )
}

@Composable
private fun MainAppShell(
    viewModel: MainViewModel,
    snackbarHostState: SnackbarHostState
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val dashboardMetrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val backupRecords by viewModel.backupRecords.collectAsStateWithLifecycle()
    val lookupState by viewModel.lookupState.collectAsStateWithLifecycle()
    val pendingOnlineMatch by viewModel.pendingOnlineMatch.collectAsStateWithLifecycle()
    val backupPreview by viewModel.backupPreview.collectAsStateWithLifecycle()
    val pendingEncryptedBackupBytes by viewModel.pendingEncryptedBackupBytes.collectAsStateWithLifecycle()

    var pendingProductSearchQuery by remember { mutableStateOf("") }

    val topLevelItems = remember {
        listOf(
            TopNavItem("Dashboard", AppRoute.Dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
            TopNavItem("Products", AppRoute.Products, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "nav_products"),
            TopNavItem("Scan", AppRoute.Scanner, Icons.Rounded.QrCodeScanner, Icons.Outlined.QrCodeScanner, "nav_scanner"),
            TopNavItem("Alerts", AppRoute.Alerts, Icons.Rounded.NotificationsActive, Icons.Outlined.NotificationsActive, "nav_alerts"),
            TopNavItem("Reports", AppRoute.Reports, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports"),
            TopNavItem("Settings", AppRoute.Settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val isTopLevel = topLevelItems.any { item ->
        currentDestination?.hasRoute(item.route::class) == true
    }

    fun navigateTopLevel(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        topLevelItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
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
                if (isTopLevel && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        topLevelItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoute.Dashboard,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<AppRoute.Dashboard> {
                        DashboardScreen(
                            metrics = dashboardMetrics,
                            currency = currency,
                            onQuickScan = { navigateTopLevel(AppRoute.Scanner) },
                            onAddProduct = {
                                viewModel.setPendingOnlineMatch(null)
                                navController.navigate(AppRoute.ProductForm())
                            },
                            onSearchProducts = { query ->
                                pendingProductSearchQuery = query
                                navigateTopLevel(AppRoute.Products)
                            },
                            onOpenProduct = { id ->
                                navController.navigate(AppRoute.ProductDetail(id))
                            },
                            onOpenAlerts = { navigateTopLevel(AppRoute.Alerts) }
                        )
                    }

                    composable<AppRoute.Products> {
                        ProductsScreen(
                            products = products,
                            categories = categories,
                            currency = currency,
                            initialQuery = pendingProductSearchQuery,
                            onOpenProduct = { id ->
                                navController.navigate(AppRoute.ProductDetail(id))
                            },
                            onAddProduct = {
                                viewModel.setPendingOnlineMatch(null)
                                navController.navigate(AppRoute.ProductForm())
                            }
                        )
                    }

                    composable<AppRoute.Scanner> {
                        ScannerScreen(
                            settings = settings,
                            lookupState = lookupState,
                            onLookupBarcode = viewModel::lookupBarcode,
                            onResetLookup = viewModel::resetLookup,
                            onToggleContinuousScan = { enabled ->
                                viewModel.updateSettings { it.copy(continuousScanEnabled = enabled) }
                            },
                            onOpenLocalProduct = { productId ->
                                viewModel.resetLookup()
                                navController.navigate(AppRoute.ProductDetail(productId))
                            },
                            onConfirmOnlineMatch = { match ->
                                viewModel.setPendingOnlineMatch(match)
                                viewModel.resetLookup()
                                navController.navigate(
                                    AppRoute.ProductForm(
                                        prefillBarcode = match.barcode,
                                        usePendingOnlineMatch = true
                                    )
                                )
                            },
                            onAddManualProduct = { barcode ->
                                viewModel.setPendingOnlineMatch(null)
                                viewModel.resetLookup()
                                navController.navigate(AppRoute.ProductForm(prefillBarcode = barcode))
                            }
                        )
                    }

                    composable<AppRoute.Alerts> {
                        AlertsScreen(
                            products = products,
                            onOpenProduct = { id ->
                                navController.navigate(AppRoute.ProductDetail(id))
                            },
                            onMarkExpired = { item ->
                                viewModel.adjustBatchStock(
                                    batchId = item.batch.id,
                                    movementType = StockMovementType.EXPIRED,
                                    amount = item.batch.quantity,
                                    reason = "Expired batch write-off"
                                )
                            }
                        )
                    }

                    composable<AppRoute.Reports> {
                        ReportsScreen(
                            buildReport = viewModel::buildReport,
                            onExportPdf = viewModel::exportReportPdf,
                            onExportExcel = viewModel::exportReportExcel
                        )
                    }

                    composable<AppRoute.Settings> {
                        SettingsScreen(
                            settings = settings,
                            currency = currency,
                            onCurrencyChange = viewModel::setCurrency,
                            onUpdateSettings = viewModel::updateSettings,
                            onOpenBackupRestore = { navController.navigate(AppRoute.BackupRestore) },
                            onOpenAbout = { navController.navigate(AppRoute.About) }
                        )
                    }

                    composable<AppRoute.ProductDetail> { entry ->
                        val route = entry.toRoute<AppRoute.ProductDetail>()
                        val detail by remember(route.productId) {
                            viewModel.observeProductDetail(route.productId)
                        }.collectAsStateWithLifecycle(initialValue = null)
                        val txs by remember(route.productId) {
                            viewModel.observeProductTransactions(route.productId)
                        }.collectAsStateWithLifecycle(initialValue = emptyList())

                        ProductDetailScreen(
                            detail = detail,
                            transactions = txs,
                            currency = currency,
                            onBack = { navController.popBackStack() },
                            onEditProduct = { productId ->
                                navController.navigate(AppRoute.ProductForm(productId = productId))
                            },
                            onDeleteProduct = { productId ->
                                viewModel.deleteProduct(productId) {
                                    navController.popBackStack()
                                }
                            },
                            onAddBatch = { pId, batchNo, qty, buy, sell, expDay, sup, loc, notes ->
                                viewModel.addBatch(pId, batchNo, qty, buy, sell, expDay, sup, loc, notes) {}
                            },
                            onAdjustStock = { batchId, type, amount, newLoc, reason ->
                                viewModel.adjustBatchStock(batchId, type, amount, newLoc, reason)
                            },
                            onDeleteBatch = viewModel::deleteBatch
                        )
                    }

                    composable<AppRoute.ProductForm> { entry ->
                        val route = entry.toRoute<AppRoute.ProductForm>()
                        val existing = remember(route.productId, products) {
                            route.productId?.let { id -> products.firstOrNull { it.product.id == id } }
                        }
                        val onlineMatch = if (route.usePendingOnlineMatch) pendingOnlineMatch else null

                        ProductFormScreen(
                            existingProduct = existing,
                            prefillBarcode = route.prefillBarcode,
                            onlineMatch = onlineMatch,
                            categories = categories,
                            currency = currency,
                            onBack = { navController.popBackStack() },
                            onSave = { id, name, barcode, brand, cat, unit, img, low, sup, loc, notes, bNo, bQty, buy, sell, expDay ->
                                viewModel.saveProduct(
                                    existingProductId = id,
                                    name = name,
                                    barcode = barcode,
                                    brand = brand,
                                    categoryName = cat,
                                    unit = unit,
                                    imageData = img,
                                    lowStockThreshold = low,
                                    supplier = sup,
                                    location = loc,
                                    notes = notes,
                                    batchNumber = bNo,
                                    batchQuantity = bQty,
                                    purchasePrice = buy,
                                    sellingPrice = sell,
                                    expiryDateEpochDay = expDay,
                                    onSaved = { navController.popBackStack() }
                                )
                            }
                        )
                    }

                    composable<AppRoute.BackupRestore> {
                        BackupRestoreScreen(
                            backupRecords = backupRecords,
                            backupPreview = backupPreview,
                            pendingEncryptedBytes = pendingEncryptedBackupBytes,
                            onBack = { navController.popBackStack() },
                            onExportJson = viewModel::exportJsonBackup,
                            onExportZip = viewModel::exportZipBackup,
                            onInspectUri = viewModel::inspectBackupUri,
                            onDecryptPending = viewModel::inspectBackupBytes,
                            onDismissDecrypt = viewModel::dismissEncryptedPrompt,
                            onDismissPreview = viewModel::dismissBackupPreview,
                            onConfirmRestore = viewModel::confirmRestore
                        )
                    }

                    composable<AppRoute.About> {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
