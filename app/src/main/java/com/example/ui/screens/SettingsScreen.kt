package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AppSettingsEntity
import com.example.domain.CurrencyOption
import com.example.ui.components.AppFooterBanner
import com.example.ui.theme.BorderSilver

@Composable
fun SettingsScreen(
    settings: AppSettingsEntity,
    currency: CurrencyOption,
    onCurrencyChange: (CurrencyOption) -> Unit,
    onUpdateSettings: ((AppSettingsEntity) -> AppSettingsEntity) -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAbout: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Currency, scanner, backup, and app preferences",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Currency
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BorderSilver)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Currency", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CurrencyOption.entries.forEach { option ->
                            FilterChip(
                                selected = currency == option,
                                onClick = { onCurrencyChange(option) },
                                label = { Text("${option.code} (${option.symbol})") },
                                modifier = Modifier.testTag("currency_chip_${option.code}")
                            )
                        }
                    }
                }
            }
        }

        // Scanner Preferences
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BorderSilver)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Barcode Scanner", style = MaterialTheme.typography.titleMedium)
                    SettingSwitchRow(
                        title = "Continuous Scanning",
                        subtitle = "Auto-lookup without resetting after each scan",
                        checked = settings.continuousScanEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(continuousScanEnabled = checked) }
                        }
                    )
                    HorizontalDivider(color = BorderSilver)
                    SettingSwitchRow(
                        title = "Scan Sound Feedback",
                        subtitle = "Play beep tone when a barcode is recognized",
                        checked = settings.scannerBeepEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(scannerBeepEnabled = checked) }
                        }
                    )
                    HorizontalDivider(color = BorderSilver)
                    SettingSwitchRow(
                        title = "Vibration Feedback",
                        subtitle = "Haptic pulse on barcode capture",
                        checked = settings.scannerVibrationEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(scannerVibrationEnabled = checked) }
                        }
                    )
                }
            }
        }

        // Data Backup & Restore
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBackupRestore)
                    .testTag("settings_backup_restore_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BorderSilver)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Backup & Restore", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Export JSON, ZIP with images, AES-256 encrypted archives, or restore",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        // About
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAbout)
                    .testTag("settings_about_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BorderSilver)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("About EXPIRY TRACKER PRO", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Version 1.0.0 • Owner: Julhas Miea",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        item {
            AppFooterBanner()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
