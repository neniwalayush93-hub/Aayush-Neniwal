package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppStatus
import com.example.data.model.DeveloperProfile
import com.example.data.model.DownloadEvent
import com.example.data.model.ModerationLog
import com.example.data.model.ReportItem
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategorySpec
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.i18n.LocalStrings
import com.example.ui.components.CyanVioletButton
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalStoreColors

@Composable
fun AdminPanelScreen(
    appsState: UiState<List<StoreApp>>,
    reports: List<ReportItem>,
    users: List<UserProfile>,
    developers: List<DeveloperProfile>,
    downloads: List<DownloadEvent>,
    logs: List<ModerationLog>,
    categories: List<StoreCategorySpec>,
    onModerateApp: (StoreApp, AppStatus, String, (Result<Unit>) -> Unit) -> Unit,
    onToggleHighlights: (StoreApp, Boolean, Boolean, (Result<Unit>) -> Unit) -> Unit,
    onToggleUserSuspended: (UserProfile, Boolean, (Result<Unit>) -> Unit) -> Unit,
    onToggleDeveloperVerified: (DeveloperProfile, Boolean, (Result<Unit>) -> Unit) -> Unit,
    onUpdateReport: (ReportItem, String, String, (Result<Unit>) -> Unit) -> Unit,
    onSaveCategory: (String, String, String, Int, Boolean, (Result<Unit>) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalStrings.current
    val storeColors = LocalStoreColors.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var moderationDialogApp by remember { mutableStateOf<Pair<StoreApp, AppStatus>?>(null) }

    val allApps = (appsState as? UiState.Success)?.data ?: emptyList()
    val pendingApps = allApps.filter {
        it.appStatus() == AppStatus.PENDING || it.appStatus() == AppStatus.CHANGES_REQUESTED
    }
    val approvedAppsCount = allApps.count { it.appStatus() == AppStatus.APPROVED }
    val totalReviewsCount = allApps.sumOf { it.reviewCount }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(strings.adminPanelTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }

            // Summary KPI Grid
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AdminKpi(strings.adminUsersTotal, "${users.size}")
                        AdminKpi(strings.adminDevsTotal, "${developers.size}")
                        AdminKpi(strings.adminAppsTotal, "${allApps.size}")
                        AdminKpi(strings.adminPendingTotal, "${pendingApps.size}")
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AdminKpi(strings.adminApprovedTotal, "$approvedAppsCount")
                        AdminKpi(strings.adminReportsTotal, "${reports.count { it.status == "open" }}/${reports.size}")
                        AdminKpi(strings.adminDownloadsTotal, "${downloads.size}")
                        AdminKpi(strings.adminReviewsTotal, "$totalReviewsCount")
                    }
                }
            }

            // Tab Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(
                        strings.moderationQueue,
                        strings.reportsTab,
                        strings.usersTab,
                        strings.categoriesTab,
                        strings.auditLogsTab
                    )
                    tabs.forEachIndexed { idx, label ->
                        item {
                            FilterChip(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                label = { Text(label) },
                                modifier = Modifier.testTag("admin_tab_$idx")
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    when (appsState) {
                        is UiState.Loading -> item { LoadingStateBox() }
                        is UiState.Error -> item { ErrorStateCard(appsState.message) }
                        is UiState.Success -> {
                            items(allApps, key = { it.id }) { app ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${app.developerName} • v${app.versionName} • ${app.category}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = app.downloadUrl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = storeColors.accentCyan
                                            )
                                        }
                                        StatusBadge(app.appStatus())
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            Button(
                                                onClick = {
                                                    onModerateApp(app, AppStatus.APPROVED, "Approved by admin") { res ->
                                                        res.onSuccess { onShowMessage("${app.name}: ${strings.statusApproved}") }
                                                    }
                                                },
                                                modifier = Modifier.testTag("approve_app_${app.id}")
                                            ) { Text(strings.approve) }
                                        }
                                        item {
                                            OutlinedButton(
                                                onClick = { moderationDialogApp = app to AppStatus.CHANGES_REQUESTED }
                                            ) { Text(strings.requestChanges) }
                                        }
                                        item {
                                            OutlinedButton(
                                                onClick = { moderationDialogApp = app to AppStatus.REJECTED }
                                            ) { Text(strings.reject) }
                                        }
                                        item {
                                            OutlinedButton(
                                                onClick = { moderationDialogApp = app to AppStatus.SUSPENDED }
                                            ) { Text(strings.suspend) }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = app.featured,
                                            onClick = {
                                                onToggleHighlights(app, !app.featured, app.trending) {
                                                    it.onSuccess { onShowMessage("Updated Featured") }
                                                }
                                            },
                                            label = { Text(strings.toggleFeatured) }
                                        )
                                        FilterChip(
                                            selected = app.trending,
                                            onClick = {
                                                onToggleHighlights(app, app.featured, !app.trending) {
                                                    it.onSuccess { onShowMessage("Updated Trending") }
                                                }
                                            },
                                            label = { Text(strings.toggleTrending) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    items(reports, key = { it.id }) { rep ->
                        var note by remember(rep.id) { mutableStateOf(rep.adminNote) }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${rep.targetTitle} (${rep.targetType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${rep.reason} • [${rep.status}]", style = MaterialTheme.typography.labelMedium, color = storeColors.accentCyan)
                            Spacer(Modifier.height(4.dp))
                            Text(rep.details, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                label = { Text("Admin Note") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    onUpdateReport(rep, "resolved", note) {
                                        it.onSuccess { onShowMessage("Report resolved") }
                                    }
                                }) { Text("Resolve") }
                                OutlinedButton(onClick = {
                                    onUpdateReport(rep, "dismissed", note) {
                                        it.onSuccess { onShowMessage("Report dismissed") }
                                    }
                                }) { Text("Dismiss") }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Text(strings.adminDevsTotal, style = MaterialTheme.typography.titleMedium)
                    }
                    items(developers, key = { it.userId }) { dev ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dev.studioName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${dev.appCount} apps • ${dev.totalDownloads} ↓", style = MaterialTheme.typography.bodySmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(strings.verifyBadge, style = MaterialTheme.typography.labelSmall)
                                    Spacer(Modifier.width(6.dp))
                                    Switch(
                                        checked = dev.verifiedBadge,
                                        onCheckedChange = { checked ->
                                            onToggleDeveloperVerified(dev, checked) {
                                                it.onSuccess { onShowMessage("Updated badge") }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Text(strings.adminUsersTotal, style = MaterialTheme.typography.titleMedium)
                    }
                    items(users, key = { it.userId }) { u ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.titleSmall)
                                    Text("${u.email} • ${u.role}", style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(onClick = {
                                    onToggleUserSuspended(u, !u.suspended) {
                                        it.onSuccess { onShowMessage("Updated user status") }
                                    }
                                }) {
                                    Text(if (u.suspended) strings.unsuspend else strings.suspend)
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        var slug by remember { mutableStateOf("") }
                        var nameEn by remember { mutableStateOf("") }
                        var nameHi by remember { mutableStateOf("") }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.categoriesTab, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(slug, { slug = it }, label = { Text("Slug") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(nameEn, { nameEn = it }, label = { Text("Name (EN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(nameHi, { nameHi = it }, label = { Text("Name (HI)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(10.dp))
                            CyanVioletButton(
                                text = "Save Category",
                                enabled = slug.trim().length >= 2 && nameEn.trim().length >= 2 && nameHi.trim().length >= 2,
                                onClick = {
                                    onSaveCategory(slug, nameEn, nameHi, categories.size + 1, true) { res ->
                                        res.onSuccess {
                                            slug = ""; nameEn = ""; nameHi = ""
                                            onShowMessage("Category saved")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    items(categories, key = { it.slug }) { cat ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${cat.nameHi} / ${cat.nameEn} (${cat.slug})", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }

                4 -> {
                    items(logs, key = { it.id }) { log ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${log.action} → ${log.targetName}", style = MaterialTheme.typography.titleSmall, color = storeColors.accentCyan)
                            Text("By: ${log.adminEmail} • ${log.reason}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    moderationDialogApp?.let { (targetApp, targetStatus) ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { moderationDialogApp = null },
            title = { Text("${targetApp.name} → ${targetStatus.value}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(strings.reportReason) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = reason.trim().length >= 3,
                    onClick = {
                        val r = reason
                        moderationDialogApp = null
                        onModerateApp(targetApp, targetStatus, r) { res ->
                            res.onSuccess { onShowMessage("Moderation saved") }
                        }
                    }
                ) {
                    Text(strings.submitReport)
                }
            },
            dismissButton = {
                TextButton(onClick = { moderationDialogApp = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun AdminKpi(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
