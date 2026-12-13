package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.RouteWithStops
import com.example.domain.MoneyFormatter
import com.example.domain.RoundingMethod
import com.example.ui.components.AppChangelogDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.GitHubReleaseItemCard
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
        discountedRateText: String,
        minimumFareText: String,
        minimumKmText: String,
        roundingMethod: RoundingMethod,
        companyName: String,
        ticketPrefix: String,
        ticketFooter: String,
        showBreakdownOnTicket: Boolean,
        githubRepoUrl: String
    ) -> Unit,
    onFetchGitHubUpdate: (String) -> Unit,
    onUpdateRouteRate: (RouteWithStops, String?) -> Unit,
    onGenerateBackupJson: suspend () -> Result<String>,
    onBackupExported: (Boolean, String?) -> Unit,
    onValidateImportedBackup: (String) -> Unit,
    onConfirmRestoreBackup: () -> Unit,
    onCancelRestorePreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val computedDiscountedInitial = remember(uiState.config) {
        uiState.config.defaultPesoPerKm
            .subtract(uiState.config.discountPerKm)
            .max(java.math.BigDecimal.ZERO)
            .toPlainString()
    }

    var defaultRateText by remember(uiState.config) {
        mutableStateOf(uiState.config.defaultPesoPerKm.toPlainString())
    }
    var discountedRateText by remember(uiState.config) {
        mutableStateOf(computedDiscountedInitial)
    }
    var minFareText by remember(uiState.config) {
        mutableStateOf(uiState.config.minimumFare.toPlainString())
    }
    var minKmText by remember(uiState.config) {
        mutableStateOf(uiState.config.minimumKm.stripTrailingZeros().toPlainString())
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
        discountedRateText = uiState.config.defaultPesoPerKm
            .subtract(uiState.config.discountPerKm)
            .max(java.math.BigDecimal.ZERO)
            .toPlainString()
        minFareText = uiState.config.minimumFare.toPlainString()
        minKmText = uiState.config.minimumKm.stripTrailingZeros().toPlainString()
        roundingMethod = uiState.config.roundingMethod
        companyName = uiState.config.companyName
        ticketPrefix = uiState.config.ticketPrefix
        ticketFooter = uiState.config.ticketFooterMessage
        showBreakdown = uiState.config.showBreakdownOnTicket
        githubRepoInput = uiState.config.githubRepoUrl
    }

    var roundingMenuExpanded by remember { mutableStateOf(false) }
    var editingRouteRate by remember { mutableStateOf<RouteWithStops?>(null) }
    var showChangelogDialog by remember { mutableStateOf(false) }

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
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isNarrow = maxWidth < 400.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "System Settings",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Fare rate, single ₱/KM discount, GitHub updates, and offline backup",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 1. Fare Rules & Single Peso-per-KM Discount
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
                                    text = "Fare Rules & Discount",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    label = "${uiState.config.currencyCode} (${uiState.config.currencySymbol})",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            val regVal = defaultRateText.trim().toBigDecimalOrNull()
                            val discVal = discountedRateText.trim().toBigDecimalOrNull()
                            val discountDiffLabel = if (regVal != null && discVal != null && regVal >= discVal) {
                                "Discount: -${MoneyFormatter.formatCurrency(regVal.subtract(discVal), uiState.config.currencySymbol)}/KM"
                            } else {
                                "Discounted fare per KM"
                            }

                            if (isNarrow) {
                                OutlinedTextField(
                                    value = defaultRateText,
                                    onValueChange = { defaultRateText = it },
                                    label = { Text("Regular Fare (₱/KM) *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_default_rate_input")
                                )
                                OutlinedTextField(
                                    value = discountedRateText,
                                    onValueChange = { discountedRateText = it },
                                    label = { Text("Discounted Fare (₱/KM) *") },
                                    supportingText = { Text(discountDiffLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_discount_per_km_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = minFareText,
                                        onValueChange = { minFareText = it },
                                        label = { Text("Min. Fare (₱) *") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_min_fare_input")
                                    )
                                    OutlinedTextField(
                                        value = minKmText,
                                        onValueChange = { minKmText = it },
                                        label = { Text("Min. KM *") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_min_km_input")
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = defaultRateText,
                                        onValueChange = { defaultRateText = it },
                                        label = { Text("Regular ₱/KM *") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_default_rate_input")
                                    )
                                    OutlinedTextField(
                                        value = discountedRateText,
                                        onValueChange = { discountedRateText = it },
                                        label = { Text("Discounted ₱/KM *") },
                                        supportingText = { Text(discountDiffLabel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_discount_per_km_input")
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = minFareText,
                                        onValueChange = { minFareText = it },
                                        label = { Text("Minimum Fare (₱) *") },
                                        supportingText = { Text("Applies up to Minimum KM") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_min_fare_input")
                                    )
                                    OutlinedTextField(
                                        value = minKmText,
                                        onValueChange = { minKmText = it },
                                        label = { Text("Minimum KM *") },
                                        supportingText = { Text("e.g. 21 KM for ₱60 min") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_min_km_input")
                                    )
                                }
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

                            if (isNarrow) {
                                OutlinedTextField(
                                    value = companyName,
                                    onValueChange = { companyName = it },
                                    label = { Text("Ticket Header / Operator") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = ticketPrefix,
                                    onValueChange = { ticketPrefix = it },
                                    label = { Text("Ticket Serial Prefix") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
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
                                    text = "Show Breakdown on Issued Ticket",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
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
                                        discountedRateText,
                                        minFareText,
                                        minKmText,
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
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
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

                // 3. GitHub App Updates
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
                                    modifier = Modifier.weight(1f),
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
                                label = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "Fetch versioned APK releases and changelogs from your connected GitHub repository.",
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onFetchGitHubUpdate(githubRepoInput) },
                                enabled = !uiState.isCheckingUpdate,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fetch_github_update_button")
                            ) {
                                if (uiState.isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Checking...")
                                } else {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Fetch GitHub Releases")
                                }
                            }
                            OutlinedButton(
                                onClick = { showChangelogDialog = true },
                                modifier = Modifier.testTag("open_local_changelog_button")
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = "View Changelog", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Changelog")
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

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "Install tip: If Android shows \"package appears to be invalid\" when updating from an older v1.0 APK, export a JSON backup below, uninstall the old app, then install the new versioned APK (and check Samsung Settings → Security → Auto Blocker).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        uiState.latestUpdateInfo?.let { info ->
                            val releasesToShow = info.releases.ifEmpty {
                                listOf(
                                    com.example.domain.GitHubReleaseEntry(
                                        tagName = info.latestTag,
                                        releaseName = info.releaseName,
                                        publishedAt = info.publishedAt,
                                        releaseNotes = info.releaseNotes,
                                        releasePageUrl = info.releasePageUrl,
                                        apkDownloadUrl = info.apkDownloadUrl,
                                        apkFileName = info.apkFileName,
                                        apkSizeBytes = info.apkSizeBytes,
                                        isCurrent = false,
                                        isNewer = info.isUpdateAvailable
                                    )
                                )
                            }
                            Text(
                                text = "GitHub Version History (${releasesToShow.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("github_release_history_list")
                            ) {
                                releasesToShow.forEach { releaseEntry ->
                                    GitHubReleaseItemCard(entry = releaseEntry)
                                }
                            }
                        }
                    }
                }
            }

                // 4. Offline Local Backup & Restore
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
                                text = "Export all places, routes, groups, fare rules, and ticket records to a local JSON file with SHA-256 integrity verification.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isNarrow) {
                                Button(
                                    onClick = {
                                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                        exportLauncher.launch("byahefare_backup_$stamp.json")
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                        .fillMaxWidth()
                                        .testTag("import_backup_button")
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Import JSON")
                                }
                            } else {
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
        }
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
            body = "Backup verified ($formattedDate).\n\nContains: ${preview.terminalsCount} terminals, ${preview.placesCount} places, ${preview.routesCount} routes, ${preview.groupsCount} groups, ${preview.tripsCount} trips, and ${preview.ticketsCount} tickets.\n\nWARNING: Restoring will overwrite ALL current local records on this device.",
            confirmLabel = "Overwrite & Restore",
            isDestructive = true,
            onConfirm = onConfirmRestoreBackup,
            onDismiss = onCancelRestorePreview
        )
    }

    if (showChangelogDialog) {
        AppChangelogDialog(
            currentVersion = BuildConfig.VERSION_NAME,
            currentVersionCode = BuildConfig.VERSION_CODE,
            onDismiss = { showChangelogDialog = false }
        )
    }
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
        containerColor = Color.White,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text("Rate for ${routeWithStops.route.routeName}", fontWeight = FontWeight.Bold) },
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
