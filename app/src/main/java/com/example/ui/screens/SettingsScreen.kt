package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.PassengerCategoryEntity
import com.example.data.local.RouteWithStops
import com.example.domain.DiscountType
import com.example.domain.MoneyFormatter
import com.example.domain.RoundingMethod
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoCodeSmall
import com.example.ui.viewmodel.SettingsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onSaveFareConfig: (
        defaultRateText: String,
        minimumFareText: String,
        roundingMethod: RoundingMethod,
        companyName: String,
        ticketPrefix: String,
        ticketFooter: String,
        showBreakdownOnTicket: Boolean,
        githubRepoUrl: String
    ) -> Unit,
    onFetchGitHubUpdate: (String) -> Unit,
    onUpdateRouteRate: (RouteWithStops, String?) -> Unit,
    onSaveCategory: (
        editingId: Long?,
        name: String,
        discountType: DiscountType,
        discountValueText: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteCategory: (PassengerCategoryEntity) -> Unit,
    onGenerateBackupJson: suspend () -> Result<String>,
    onBackupExported: (Boolean, String?) -> Unit,
    onValidateImportedBackup: (String) -> Unit,
    onConfirmRestoreBackup: () -> Unit,
    onCancelRestorePreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var defaultRateText by remember(uiState.config) {
        mutableStateOf(uiState.config.defaultPesoPerKm.toPlainString())
    }
    var minFareText by remember(uiState.config) {
        mutableStateOf(uiState.config.minimumFare.toPlainString())
    }
    var roundingMethod by remember(uiState.config) {
        mutableStateOf(uiState.config.roundingMethod)
    }
    var companyName by remember(uiState.config) {
        mutableStateOf(uiState.config.companyName)
    }
    var ticketPrefix by remember(uiState.config) {
        mutableStateOf(uiState.config.ticketPrefix)
    }
    var ticketFooter by remember(uiState.config) {
        mutableStateOf(uiState.config.ticketFooterMessage)
    }
    var showBreakdown by remember(uiState.config) {
        mutableStateOf(uiState.config.showBreakdownOnTicket)
    }
    var githubRepoInput by remember(uiState.config) {
        mutableStateOf(uiState.config.githubRepoUrl)
    }

    LaunchedEffect(uiState.config) {
        defaultRateText = uiState.config.defaultPesoPerKm.toPlainString()
        minFareText = uiState.config.minimumFare.toPlainString()
        roundingMethod = uiState.config.roundingMethod
        companyName = uiState.config.companyName
        ticketPrefix = uiState.config.ticketPrefix
        ticketFooter = uiState.config.ticketFooterMessage
        showBreakdown = uiState.config.showBreakdownOnTicket
        githubRepoInput = uiState.config.githubRepoUrl
    }

    var roundingMenuExpanded by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<PassengerCategoryEntity?>(null) }
    var showCategoryEditor by remember { mutableStateOf(false) }
    var editingRouteRate by remember { mutableStateOf<RouteWithStops?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val jsonResult = onGenerateBackupJson()
            jsonResult.onSuccess { json ->
                val writeResult = writeUriText(context, uri, json)
                onBackupExported(writeResult.isSuccess, writeResult.exceptionOrNull()?.message)
            }.onFailure { ex ->
                onBackupExported(false, ex.message)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            readUriText(context, uri)
                .onSuccess { rawJson -> onValidateImportedBackup(rawJson) }
                .onFailure { ex -> onBackupExported(false, "Unable to read backup file: ${ex.message}") }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "System Configuration",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Centralized fare rules, per-KM discounts, GitHub updates, and offline backup",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Centralized Fare & Ticket Format Settings
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fare Rules & Ticket Format",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                label = "Currency: ${uiState.config.currencyCode} (${uiState.config.currencySymbol})",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = defaultRateText,
                                onValueChange = { defaultRateText = it },
                                label = { Text("Default ₱/KM *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_default_rate_input")
                            )
                            OutlinedTextField(
                                value = minFareText,
                                onValueChange = { minFareText = it },
                                label = { Text("Minimum Fare (₱) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_min_fare_input")
                            )
                        }

                        ExposedDropdownMenuBox(
                            expanded = roundingMenuExpanded,
                            onExpandedChange = { roundingMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = roundingMethod.label,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Fare Rounding Method") },
                                supportingText = { Text(roundingMethod.description) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roundingMenuExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = roundingMenuExpanded,
                                onDismissRequest = { roundingMenuExpanded = false }
                            ) {
                                RoundingMethod.entries.forEach { method ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(method.label, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    method.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            roundingMethod = method
                                            roundingMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = companyName,
                                onValueChange = { companyName = it },
                                label = { Text("Ticket Header / Operator") },
                                singleLine = true,
                                modifier = Modifier.weight(0.68f)
                            )
                            OutlinedTextField(
                                value = ticketPrefix,
                                onValueChange = { ticketPrefix = it },
                                label = { Text("Prefix") },
                                singleLine = true,
                                modifier = Modifier.weight(0.32f)
                            )
                        }

                        OutlinedTextField(
                            value = ticketFooter,
                            onValueChange = { ticketFooter = it },
                            label = { Text("Ticket Footer Note") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Show Calculation Breakdown on Ticket",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = showBreakdown,
                                onCheckedChange = { showBreakdown = it }
                            )
                        }

                        Button(
                            onClick = {
                                onSaveFareConfig(
                                    defaultRateText,
                                    minFareText,
                                    roundingMethod,
                                    companyName,
                                    ticketPrefix,
                                    ticketFooter,
                                    showBreakdown,
                                    githubRepoInput
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_fare_config_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Fare Configuration")
                        }
                    }
                }
            }

            // 2. Individual Route Rates Quick Manager
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Individual Route ₱/KM Rates",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Override rates for specific routes without modifying registered places",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.routes.isEmpty()) {
                            Text(
                                text = "No routes configured yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            uiState.routes.forEachIndexed { index, r ->
                                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                val effective = r.route.pesoPerKmRate ?: uiState.config.defaultPesoPerKm
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = r.route.routeName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (r.route.pesoPerKmRate != null) {
                                                "Custom: ${MoneyFormatter.formatCurrency(effective, uiState.config.currencySymbol)}/KM"
                                            } else {
                                                "Default: ${MoneyFormatter.formatCurrency(effective, uiState.config.currencySymbol)}/KM"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(onClick = { editingRouteRate = r }) {
                                        Text("Edit Rate")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Passenger Discount Categories (% or ₱/KM)
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Passenger Discounts",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Configure by percentage (%) or peso per kilometer (₱/KM)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    editingCategory = null
                                    showCategoryEditor = true
                                }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Type")
                            }
                        }

                        uiState.categories.forEachIndexed { index, cat ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val desc = when (cat.discountType) {
                                DiscountType.PERCENTAGE ->
                                    "${MoneyFormatter.formatDecimalPlain(cat.discountPercent, 0)}% of base fare"
                                DiscountType.PESO_PER_KM ->
                                    "${MoneyFormatter.formatCurrency(cat.discountPerKm, uiState.config.currencySymbol)} / KM deduction"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = desc + if (!cat.isActive) " (Inactive)" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingCategory = cat
                                            showCategoryEditor = true
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit ${cat.name}")
                                    }
                                    if (!cat.isDefault) {
                                        IconButton(
                                            onClick = { onDeleteCategory(cat) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete ${cat.name}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. GitHub App Updates
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "App Updates (GitHub)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusPill(
                                label = "v${BuildConfig.VERSION_NAME}",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "Check your connected GitHub repository for the latest built APK release. Core ticketing works offline; internet is only used when you tap Check Update.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = githubRepoInput,
                            onValueChange = { githubRepoInput = it },
                            label = { Text("GitHub Repository (owner/repo or URL)") },
                            placeholder = { Text("e.g. username/byahefare") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_github_repo_input")
                        )

                        Button(
                            onClick = { onFetchGitHubUpdate(githubRepoInput) },
                            enabled = !uiState.isCheckingUpdate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fetch_github_update_button")
                        ) {
                            if (uiState.isCheckingUpdate) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Checking GitHub...")
                            } else {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Fetch Latest Update from GitHub")
                            }
                        }

                        uiState.updateStatusMessage?.let { status ->
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.latestUpdateInfo != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }

                        uiState.latestUpdateInfo?.let { info ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = info.releaseName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = info.latestTag,
                                            style = MonoCodeSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (info.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = info.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val targetUrl = info.apkDownloadUrl ?: info.releasePageUrl
                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                            context.startActivity(intent)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("open_github_release_button")
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (info.apkDownloadUrl != null) "Download APK in Browser" else "Open GitHub Release")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Offline Local Backup & Restore
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Local Backup & Restore (100% Offline)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Export all places, routes, groups, fare rules, and ticket records to a local JSON file with SHA-256 integrity verification. Files stay solely on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                    exportLauncher.launch("byahefare_backup_$stamp.json")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_backup_button")
                            ) {
                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                            OutlinedButton(
                                onClick = {
                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_backup_button")
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import JSON")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategoryEditor) {
        PassengerCategoryDialog(
            existing = editingCategory,
            currencySymbol = uiState.config.currencySymbol,
            onDismiss = { showCategoryEditor = false },
            onSave = { name, discountType, valueText, active ->
                onSaveCategory(editingCategory?.categoryId, name, discountType, valueText, active) {
                    showCategoryEditor = false
                }
            }
        )
    }

    editingRouteRate?.let { route ->
        RouteRateOverrideDialog(
            routeWithStops = route,
            defaultRate = uiState.config.defaultPesoPerKm,
            currencySymbol = uiState.config.currencySymbol,
            onDismiss = { editingRouteRate = null },
            onSave = { rateText ->
                onUpdateRouteRate(route, rateText)
                editingRouteRate = null
            }
        )
    }

    uiState.pendingRestorePreview?.let { preview ->
        val formattedDate = SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.US).format(Date(preview.exportedAt))
        ConfirmActionDialog(
            title = "Restore Offline Backup?",
            body = "Backup verified ($formattedDate).\n\nContains: ${preview.placesCount} places, ${preview.routesCount} routes, ${preview.groupsCount} groups, ${preview.categoriesCount} passenger types, and ${preview.ticketsCount} tickets.\n\nWARNING: Restoring will overwrite ALL current local records on this device.",
            confirmLabel = "Overwrite & Restore",
            isDestructive = true,
            onConfirm = onConfirmRestoreBackup,
            onDismiss = onCancelRestorePreview
        )
    }
}

@Composable
private fun PassengerCategoryDialog(
    existing: PassengerCategoryEntity?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (name: String, discountType: DiscountType, discountValueText: String, isActive: Boolean) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var discountType by remember(existing) {
        mutableStateOf(existing?.discountType ?: DiscountType.PERCENTAGE)
    }
    var valueText by remember(existing) {
        mutableStateOf(
            when (existing?.discountType) {
                DiscountType.PESO_PER_KM -> existing.discountPerKm.stripTrailingZeros().toPlainString()
                else -> existing?.discountPercent?.stripTrailingZeros()?.toPlainString() ?: "20"
            }
        )
    }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Passenger Category" else "Edit ${existing.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Category Name") },
                    enabled = existing?.isDefault != true,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Discount Basis",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = discountType == DiscountType.PERCENTAGE,
                        onClick = { discountType = DiscountType.PERCENTAGE; error = null },
                        label = { Text("% of Fare") }
                    )
                    FilterChip(
                        selected = discountType == DiscountType.PESO_PER_KM,
                        onClick = { discountType = DiscountType.PESO_PER_KM; error = null },
                        label = { Text("$currencySymbol / KM Off") }
                    )
                }

                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it; error = null },
                    label = {
                        Text(
                            if (discountType == DiscountType.PERCENTAGE) {
                                "Discount Percentage (%)"
                            } else {
                                "Discount per Kilometer ($currencySymbol/KM)"
                            }
                        )
                    },
                    supportingText = {
                        Text(
                            if (discountType == DiscountType.PERCENTAGE) {
                                "Also reduces effective ₱/KM rate proportionally"
                            } else {
                                "Deducted from route ₱/KM rate for every KM traveled"
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (existing?.isDefault != true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active")
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                    }
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amount = valueText.trim().toBigDecimalOrNull()
                if (name.isBlank()) {
                    error = "Name is required."
                } else if (amount == null || amount < java.math.BigDecimal.ZERO) {
                    error = "Enter a valid non-negative discount value."
                } else if (discountType == DiscountType.PERCENTAGE && amount > java.math.BigDecimal("100")) {
                    error = "Percentage discount must be between 0 and 100."
                } else {
                    onSave(name, discountType, valueText, isActive)
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RouteRateOverrideDialog(
    routeWithStops: RouteWithStops,
    defaultRate: java.math.BigDecimal,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit
) {
    var rateText by remember(routeWithStops) {
        mutableStateOf(routeWithStops.route.pesoPerKmRate?.stripTrailingZeros()?.toPlainString() ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate for ${routeWithStops.route.routeName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Leave blank to use the centralized system default (${MoneyFormatter.formatCurrency(defaultRate, currencySymbol)}/KM).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("Custom Rate ($currencySymbol/KM)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(rateText.ifBlank { null }) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            Row {
                if (routeWithStops.route.pesoPerKmRate != null) {
                    TextButton(onClick = { onSave(null) }) { Text("Reset Default") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

private suspend fun writeUriText(context: Context, uri: Uri, content: String): Result<Unit> =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Could not open file for writing.")
        }
    }

private suspend fun readUriText(context: Context, uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                reader.readText()
            } ?: error("Could not open selected backup file.")
        }
    }
