package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.GitHubReleaseEntry
import com.example.ui.theme.MonoCodeSmall
import com.example.ui.theme.RouteCobalt
import com.example.ui.theme.RouteCobaltContainer
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldContainer
import java.util.Locale

data class LocalChangelogVersion(
    val version: String,
    val title: String,
    val highlights: List<String>
)

val BUILTIN_APP_CHANGELOG: List<LocalChangelogVersion> = listOf(
    LocalChangelogVersion(
        version = "v1.10.0",
        title = "Calamba–Iba 71 Places & Terminal-Free Calculator Picks",
        highlights = listOf(
            "Replaced old example data with the official 71 registered places (0 KM Calamba / Turbina / Sta. Rosa to 275 KM Iba).",
            "Added Calamba Terminal (00 KM) and Iba Terminal (275 KM) with bidirectional CAL-IBA and IBA-CAL routes.",
            "Excluded Terminals from Calculator From/To picks and passenger breakdown while preserving terminal-driven route ordering.",
            "Added searchable place picker and one-tap Auto-Add places between terminals in Route Editor."
        )
    ),
    LocalChangelogVersion(
        version = "v1.9.0",
        title = "Trip Route Title, Onboard Head Count & Searchable Stops",
        highlights = listOf(
            "Replaced duplicate Calculator Route dropdown with active Trip's Route Title banner.",
            "Added Onboard Passenger Count by Place dropdown ordered by route, subtracting dropped-off passengers at each To stop.",
            "Added search bars inside From & To pickers, bolder KM & Fare readouts, Express KM highlight, and smoother in-place APK updates."
        )
    ),
    LocalChangelogVersion(
        version = "v1.8.0",
        title = "Terminals, Directional Routes & Route-First Trips",
        highlights = listOf(
            "Added Terminals screen with Registered KM and optional Express KM.",
            "Routes select Starting Terminal → Ending Terminal and automatically sort places Lowest → Highest KM or Highest → Lowest KM.",
            "Trip creation now selects a Route first and loads its stops in the Calculator."
        )
    ),
    LocalChangelogVersion(
        version = "v1.7.0",
        title = "Versioned Releases, Changelog & Install Check",
        highlights = listOf(
            "Every GitHub build now creates its own versioned tag and APK filename (ByaheFare-v1.7.x.apk) so downloads never collide or corrupt.",
            "Added APK ZIP, alignment, and signature verification in GitHub Actions before publishing releases.",
            "Added multi-version GitHub release changelog viewer and upgrade troubleshooting guide in Settings."
        )
    ),
    LocalChangelogVersion(
        version = "v1.6.0",
        title = "Express Registered KM & Top-Right Notice",
        highlights = listOf(
            "Added optional Express Registered KM in Add/Edit Place and an Express ON/OFF toggle in the Fare Calculator.",
            "Replaced the Issue Ticket pop-up dialog with a sliding top-right \"Ticket is recorded\" notification."
        )
    ),
    LocalChangelogVersion(
        version = "v1.5.0",
        title = "Unified Poppins Typography",
        highlights = listOf(
            "Applied friendly Poppins font across all screens and numeric displays."
        )
    ),
    LocalChangelogVersion(
        version = "v1.4.0",
        title = "Minimum KM & Minimum Fare",
        highlights = listOf(
            "Configured ₱60.00 minimum fare up to 21 KM, with ₱2.78/KM Regular and ₱2.22/KM Discounted rates beyond 21 KM."
        )
    ),
    LocalChangelogVersion(
        version = "v1.3.0",
        title = "Trip Grouping & Trip History",
        highlights = listOf(
            "Added Trip grouping on Calculator and Trip History screen showing Total Gross and all grouped tickets."
        )
    ),
    LocalChangelogVersion(
        version = "v1.2.0",
        title = "Large Fare UI & Pure-White Popups",
        highlights = listOf(
            "Enlarged From, To, Registered KM, and Fare readouts; removed Municipality/Province inputs; made all popups pure white."
        )
    ),
    LocalChangelogVersion(
        version = "v1.1.0",
        title = "GitHub Updates, 00 KM & Rounding",
        highlights = listOf(
            "Added GitHub update checker in Settings, 00 KM places, ₱/KM discount pricing, and .50/.40 fare rounding."
        )
    ),
    LocalChangelogVersion(
        version = "v1.0.0",
        title = "Initial Offline Release",
        highlights = listOf(
            "Offline Room SQLite route fare calculator, places, routes, groups, local JSON backup, and ticketing."
        )
    )
)

@Composable
fun GitHubReleaseItemCard(
    entry: GitHubReleaseEntry,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dateShort = entry.publishedAt.take(10).ifBlank { "Recent" }
    val sizeLabel = entry.apkSizeBytes?.let { bytes ->
        String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (entry.isNewer) SignalEmerald else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = entry.releaseName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append(dateShort)
                            if (entry.apkFileName != null) {
                                append(" • ")
                                append(entry.apkFileName)
                            }
                            if (sizeLabel != null) {
                                append(" (")
                                append(sizeLabel)
                                append(")")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        label = entry.tagName,
                        containerColor = if (entry.isNewer) SignalEmeraldContainer else RouteCobaltContainer,
                        contentColor = if (entry.isNewer) SignalEmerald else RouteCobalt
                    )
                    if (entry.isCurrent) {
                        StatusPill(
                            label = "Installed",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (entry.isNewer) {
                        StatusPill(
                            label = "New",
                            containerColor = SignalEmerald,
                            contentColor = Color.White
                        )
                    }
                }
            }

            if (entry.releaseNotes.isNotBlank()) {
                Text(
                    text = entry.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val targetUrl = entry.apkDownloadUrl ?: entry.releasePageUrl
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (entry.apkDownloadUrl != null) "Download ${entry.tagName} APK" else "Open Release")
            }
        }
    }
}

@Composable
fun AppChangelogDialog(
    currentVersion: String,
    currentVersionCode: Int,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ByaheFare Changelog", fontWeight = FontWeight.Bold)
                Text(
                    text = "Installed: v$currentVersion (Build $currentVersionCode)",
                    style = MonoCodeSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BUILTIN_APP_CHANGELOG.forEach { item ->
                    val isInstalled = item.version.removePrefix("v") == currentVersion.substringBefore("-")
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = Color.White,
                        border = BorderStroke(
                            1.dp,
                            if (isInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.version,
                                    style = MonoCodeSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (isInstalled) {
                                    StatusPill(
                                        label = "Current",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            item.highlights.forEach { line ->
                                Text(
                                    text = "• $line",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_changelog_dialog_button")
            ) {
                Text("Close")
            }
        }
    )
}
