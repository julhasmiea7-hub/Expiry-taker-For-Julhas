package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ExpiryTrackerApp
import com.example.data.export.ExportedBackupFile
import com.example.data.export.ReportExporter
import com.example.data.export.ReportTable
import com.example.data.export.ReportType
import com.example.data.export.RestoreMode
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.BackupRecordEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.StockTransactionEntity
import com.example.domain.BackupImportPreview
import com.example.domain.BarcodeLookupState
import com.example.domain.CurrencyOption
import com.example.domain.DashboardMetrics
import com.example.domain.OpenFoodFactsMatch
import com.example.domain.ProductWithBatches
import com.example.domain.StockMovementType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ExpiryTrackerApp
    private val repository = app.repository
    private val lookupRepository = app.lookupRepository
    private val backupManager = app.backupManager
    private val reportExporter: ReportExporter = app.reportExporter

    private val _lookupState = MutableStateFlow<BarcodeLookupState>(BarcodeLookupState.Idle)
    val lookupState: StateFlow<BarcodeLookupState> = _lookupState.asStateFlow()

    private val _pendingOnlineMatch = MutableStateFlow<OpenFoodFactsMatch?>(null)
    val pendingOnlineMatch: StateFlow<OpenFoodFactsMatch?> = _pendingOnlineMatch.asStateFlow()

    private val _backupPreview = MutableStateFlow<BackupImportPreview?>(null)
    val backupPreview: StateFlow<BackupImportPreview?> = _backupPreview.asStateFlow()

    private val _pendingEncryptedUri = MutableStateFlow<Pair<String, ByteArray>?>(null)
    val pendingEncryptedBackupBytes: StateFlow<Pair<String, ByteArray>?> = _pendingEncryptedUri.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _lastExportedBackup = MutableStateFlow<ExportedBackupFile?>(null)
    val lastExportedBackup: StateFlow<ExportedBackupFile?> = _lastExportedBackup.asStateFlow()

    val settings: StateFlow<AppSettingsEntity> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsEntity())

    val currency: StateFlow<CurrencyOption> = settings
        .map { CurrencyOption.fromCode(it.currencyCode) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CurrencyOption.BDT)

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductWithBatches>> = repository.productsWithBatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = repository.dashboardMetrics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    val recentTransactions: StateFlow<List<StockTransactionEntity>> = repository.recentTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backupRecords: StateFlow<List<BackupRecordEntity>> = repository.backupRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val currentUsername: String = "Local Inventory"

    init {
        viewModelScope.launch {
            AppDatabase.seedInitialData(app.database)
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- Product & Batch Operations ---
    fun observeProductDetail(productId: String): Flow<ProductWithBatches?> =
        repository.observeProductDetail(productId)

    fun observeProductTransactions(productId: String): Flow<List<StockTransactionEntity>> =
        repository.observeTransactionsForProduct(productId)

    fun saveProduct(
        existingProductId: String?,
        name: String,
        barcode: String?,
        brand: String,
        categoryName: String,
        unit: String,
        imageData: ByteArray?,
        lowStockThreshold: Double,
        supplier: String,
        location: String,
        notes: String,
        batchNumber: String,
        batchQuantity: Double,
        purchasePrice: Double,
        sellingPrice: Double,
        expiryDateEpochDay: Long,
        onSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.saveProductWithInitialBatch(
                    existingProductId = existingProductId,
                    name = name,
                    barcode = barcode,
                    brand = brand,
                    categoryName = categoryName,
                    unit = unit,
                    imageData = imageData,
                    lowStockThreshold = lowStockThreshold,
                    supplier = supplier,
                    location = location,
                    notes = notes,
                    batchNumber = batchNumber,
                    batchQuantity = batchQuantity,
                    purchasePrice = purchasePrice,
                    sellingPrice = sellingPrice,
                    expiryDateEpochDay = expiryDateEpochDay,
                    performedBy = currentUsername
                )
            }.onSuccess { id ->
                _pendingOnlineMatch.value = null
                showMessage(if (existingProductId == null) "Product saved to inventory." else "Product updated.")
                onSaved(id)
            }.onFailure { err ->
                showMessage(err.message ?: "Failed to save product.")
            }
        }
    }

    fun addBatch(
        productId: String,
        batchNumber: String,
        quantity: Double,
        purchasePrice: Double,
        sellingPrice: Double,
        expiryDateEpochDay: Long,
        supplier: String,
        location: String,
        notes: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.addBatchToProduct(
                    productId = productId,
                    batchNumber = batchNumber,
                    quantity = quantity,
                    purchasePrice = purchasePrice,
                    sellingPrice = sellingPrice,
                    expiryDateEpochDay = expiryDateEpochDay,
                    supplier = supplier,
                    location = location,
                    notes = notes,
                    performedBy = currentUsername
                )
            }.onSuccess {
                showMessage("New batch added.")
                onDone()
            }.onFailure { err ->
                showMessage(err.message ?: "Could not add batch.")
            }
        }
    }

    fun adjustBatchStock(
        batchId: String,
        movementType: StockMovementType,
        amount: Double,
        newLocation: String = "",
        reason: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.adjustBatchStock(
                batchId = batchId,
                movementType = movementType,
                amount = amount,
                newLocation = newLocation,
                reason = reason,
                performedBy = currentUsername
            )
            if (res.isSuccess) {
                showMessage("${movementType.label} recorded.")
                onDone()
            } else {
                showMessage(res.exceptionOrNull()?.message ?: "Stock adjustment failed.")
            }
        }
    }

    fun deleteBatch(batchId: String) {
        viewModelScope.launch {
            repository.deleteBatch(batchId, currentUsername)
            showMessage("Batch deleted.")
        }
    }

    fun deleteProduct(productId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteProduct(productId, currentUsername)
            showMessage("Product deleted.")
            onDeleted()
        }
    }

    // --- Barcode Lookup ---
    fun lookupBarcode(barcode: String) {
        val trimmed = barcode.trim()
        if (trimmed.isEmpty()) return
        _lookupState.value = BarcodeLookupState.Loading(trimmed)
        viewModelScope.launch {
            _lookupState.value = lookupRepository.lookupBarcode(trimmed)
        }
    }

    fun resetLookup() {
        _lookupState.value = BarcodeLookupState.Idle
    }

    fun setPendingOnlineMatch(match: OpenFoodFactsMatch?) {
        _pendingOnlineMatch.value = match
    }

    // --- Reports ---
    fun buildReport(type: ReportType): ReportTable =
        reportExporter.buildReportTable(type, products.value, recentTransactions.value, currency.value)

    fun exportReportPdf(type: ReportType, onReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val table = buildReport(type)
                reportExporter.exportPdf(table)
            }.onSuccess { file ->
                showMessage("PDF report generated: ${file.name}")
                onReady(file)
            }.onFailure { err ->
                showMessage(err.message ?: "PDF export failed.")
            }
        }
    }

    fun exportReportExcel(type: ReportType, onReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val table = buildReport(type)
                reportExporter.exportExcelXlsx(table)
            }.onSuccess { file ->
                showMessage("Excel report generated: ${file.name}")
                onReady(file)
            }.onFailure { err ->
                showMessage(err.message ?: "Excel export failed.")
            }
        }
    }

    // --- Backup & Restore ---
    fun exportJsonBackup(onReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching { backupManager.exportJsonBackup() }
                .onSuccess { exported ->
                    _lastExportedBackup.value = exported
                    showMessage("JSON backup created (${exported.record.productCount} products).")
                    onReady(exported.file)
                }
                .onFailure { showMessage(it.message ?: "JSON backup failed.") }
        }
    }

    fun exportZipBackup(encryptionPassword: String? = null, onReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching { backupManager.exportZipBackup(encryptionPassword) }
                .onSuccess { exported ->
                    _lastExportedBackup.value = exported
                    val label = if (exported.record.encrypted) "Encrypted backup" else "ZIP backup"
                    showMessage("$label created (${exported.record.imageCount} images).")
                    onReady(exported.file)
                }
                .onFailure { showMessage(it.message ?: "ZIP backup failed.") }
        }
    }

    fun inspectBackupUri(uri: Uri, fileName: String) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                showMessage("Could not read selected backup file.")
                return@launch
            }
            inspectBackupBytes(fileName, bytes, password = null)
        }
    }

    fun inspectBackupBytes(fileName: String, bytes: ByteArray, password: String?) {
        viewModelScope.launch {
            runCatching {
                backupManager.inspectBackupBytes(fileName, bytes, password)
            }.onSuccess { preview ->
                _pendingEncryptedUri.value = null
                _backupPreview.value = preview
            }.onFailure { err ->
                if (err.message == "ENCRYPTED_BACKUP_PASSWORD_REQUIRED") {
                    _pendingEncryptedUri.value = fileName to bytes
                } else {
                    showMessage(err.message ?: "Invalid or corrupted backup file.")
                }
            }
        }
    }

    fun dismissEncryptedPrompt() {
        _pendingEncryptedUri.value = null
    }

    fun dismissBackupPreview() {
        _backupPreview.value = null
    }

    fun confirmRestore(mode: RestoreMode) {
        val preview = _backupPreview.value ?: return
        viewModelScope.launch {
            runCatching {
                backupManager.restoreFromPreview(preview, mode, currentUsername)
            }.onSuccess { (prodCount, batchCount) ->
                _backupPreview.value = null
                showMessage("Restored $prodCount products and $batchCount batches.")
            }.onFailure { err ->
                showMessage(err.message ?: "Restore failed.")
            }
        }
    }

    // --- Settings ---
    fun setCurrency(option: CurrencyOption) {
        viewModelScope.launch {
            repository.updateCurrency(option)
            showMessage("Currency switched to ${option.displayName}.")
        }
    }

    fun updateSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        viewModelScope.launch { repository.updateSettings(transform) }
    }
}
