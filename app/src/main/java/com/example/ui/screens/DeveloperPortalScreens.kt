package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppCategories
import com.example.data.model.AppFormInput
import com.example.data.model.AppStatus
import com.example.data.model.DeveloperProfile
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategorySpec
import com.example.data.model.UiState
import com.example.i18n.LocalLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppIconBadge
import com.example.ui.components.CyanVioletButton
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SafetyNoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalStoreColors
import java.util.Locale

@Composable
fun DeveloperPortalScreen(
    developerState: UiState<DeveloperProfile?>,
    developerAppsState: UiState<List<StoreApp>>,
    isSuspended: Boolean,
    onRegisterDeveloper: (String, String, String, String, String, (Result<Unit>) -> Unit) -> Unit,
    onUpdateDeveloper: (String, String, String, String, String, (Result<Unit>) -> Unit) -> Unit,
    onOpenSubmitApp: () -> Unit,
    onOpenEditApp: (String) -> Unit,
    onOpenAppDetail: (String) -> Unit,
    onArchiveApp: (String, (Result<Unit>) -> Unit) -> Unit,
    onDeleteApp: (String, (Result<Unit>) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalStrings.current
    val storeColors = LocalStoreColors.current

    when (developerState) {
        is UiState.Loading -> LoadingStateBox()
        is UiState.Error -> ErrorStateCard(developerState.message)
        is UiState.Success -> {
            val dev = developerState.data
            if (dev == null) {
                // Free Developer Registration Flow
                var studioName by remember { mutableStateOf("") }
                var tagline by remember { mutableStateOf("") }
                var description by remember { mutableStateOf("") }
                var websiteUrl by remember { mutableStateOf("") }
                var contactEmail by remember { mutableStateOf("") }
                var isSaving by remember { mutableStateOf(false) }

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 700.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DeveloperHeroBanner(title = strings.registerDeveloperTitle, subtitle = strings.registerDeveloperDesc)
                        if (isSuspended) {
                            SafetyNoticeBanner(strings.suspendedBanner, isWarning = true)
                        }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = studioName,
                                onValueChange = { studioName = it },
                                label = { Text(strings.studioNameLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("dev_studio_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = tagline,
                                onValueChange = { tagline = it },
                                label = { Text(strings.taglineLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text(strings.descriptionLabel) },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = websiteUrl,
                                onValueChange = { websiteUrl = it },
                                label = { Text(strings.websiteLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = contactEmail,
                                onValueChange = { contactEmail = it },
                                label = { Text(strings.contactEmailLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(16.dp))
                            CyanVioletButton(
                                text = strings.becomeDeveloperBtn,
                                enabled = !isSaving && !isSuspended && studioName.trim().length >= 2,
                                onClick = {
                                    isSaving = true
                                    onRegisterDeveloper(studioName, tagline, description, websiteUrl, contactEmail) { res ->
                                        isSaving = false
                                        res.onSuccess {
                                            onShowMessage(strings.devAccountCreatedMsg)
                                        }.onFailure {
                                            onShowMessage(it.message ?: "Registration failed")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "register_developer_button"
                            )
                        }
                    }
                }
                return
            }

            // Developer Dashboard
            var showEditDevDialog by remember { mutableStateOf(false) }
            var confirmDeleteApp by remember { mutableStateOf<StoreApp?>(null) }
            val myApps = (developerAppsState as? UiState.Success)?.data ?: emptyList()
            val totalReviews = myApps.sumOf { it.reviewCount }
            val totalDownloads = myApps.sumOf { it.downloadCount }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        DeveloperHeroBanner(
                            title = dev.studioName,
                            subtitle = dev.tagline.ifBlank { strings.developerPortal }
                        )
                    }

                    if (isSuspended || dev.suspended) {
                        item { SafetyNoticeBanner(strings.suspendedBanner, isWarning = true) }
                    }

                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(strings.developerPortal, style = MaterialTheme.typography.titleLarge)
                                    if (dev.verifiedBadge) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Default.Verified,
                                            contentDescription = strings.verifiedDeveloper,
                                            tint = storeColors.accentCyan
                                        )
                                    }
                                }
                                IconButton(onClick = { showEditDevDialog = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Studio")
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                DevMetric(strings.totalApps, "${myApps.size}")
                                DevMetric(strings.totalDownloads, "$totalDownloads")
                                DevMetric(strings.reviewsLabel, "$totalReviews")
                            }
                            Spacer(Modifier.height(14.dp))
                            CyanVioletButton(
                                text = strings.submitNewApp,
                                enabled = !isSuspended && !dev.suspended,
                                onClick = onOpenSubmitApp,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "submit_new_app_button"
                            )
                        }
                    }

                    item {
                        SafetyNoticeBanner(strings.uploadLimitsNotice, isWarning = false)
                    }

                    item {
                        Text(strings.myPublishedApps, style = MaterialTheme.typography.titleLarge)
                    }

                    when (developerAppsState) {
                        is UiState.Loading -> item { LoadingStateBox() }
                        is UiState.Error -> item { ErrorStateCard(developerAppsState.message) }
                        is UiState.Success -> {
                            if (myApps.isEmpty()) {
                                item {
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = strings.noAppsHint,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                items(myApps, key = { it.id }) { app ->
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onOpenAppDetail(app.id) }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AppIconBadge(name = app.name, iconUrl = app.iconUrl, size = 52.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(app.name, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "v${app.versionName} • ${app.downloadCount} ↓ • ★ ${String.format(Locale.US, "%.1f", app.averageRating)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                StatusBadge(app.appStatus())
                                            }
                                            IconButton(onClick = { onOpenEditApp(app.id) }) {
                                                Icon(Icons.Default.Edit, contentDescription = strings.editAppListing)
                                            }
                                            if (app.appStatus() != AppStatus.ARCHIVED) {
                                                IconButton(onClick = {
                                                    onArchiveApp(app.id) { res ->
                                                        res.onSuccess { onShowMessage(strings.statusArchived) }
                                                    }
                                                }) {
                                                    Icon(Icons.Default.Archive, contentDescription = strings.archiveApp)
                                                }
                                            }
                                            IconButton(onClick = { confirmDeleteApp = app }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = strings.deleteApp,
                                                    tint = storeColors.danger
                                                )
                                            }
                                        }
                                        if (app.rejectionReason.isNotBlank()) {
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = "${strings.rejectionReasonPrefix}${app.rejectionReason}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = storeColors.warning
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showEditDevDialog) {
                var sName by remember { mutableStateOf(dev.studioName) }
                var sTag by remember { mutableStateOf(dev.tagline) }
                var sDesc by remember { mutableStateOf(dev.description) }
                var sWeb by remember { mutableStateOf(dev.websiteUrl) }
                var sEmail by remember { mutableStateOf(dev.contactEmail) }
                AlertDialog(
                    onDismissRequest = { showEditDevDialog = false },
                    title = { Text(strings.developerPortal) },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(sName, { sName = it }, label = { Text(strings.studioNameLabel) }, singleLine = true)
                            OutlinedTextField(sTag, { sTag = it }, label = { Text(strings.taglineLabel) }, singleLine = true)
                            OutlinedTextField(sDesc, { sDesc = it }, label = { Text(strings.descriptionLabel) }, minLines = 2)
                            OutlinedTextField(sWeb, { sWeb = it }, label = { Text(strings.websiteLabel) }, singleLine = true)
                            OutlinedTextField(sEmail, { sEmail = it }, label = { Text(strings.contactEmailLabel) }, singleLine = true)
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            showEditDevDialog = false
                            onUpdateDeveloper(sName, sTag, sDesc, sWeb, sEmail) { res ->
                                res.onSuccess { onShowMessage(strings.studioUpdatedMsg) }
                                    .onFailure { onShowMessage(it.message ?: "Update failed") }
                            }
                        }) {
                            Text(strings.saveProfile)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showEditDevDialog = false }) { Text(strings.cancel) }
                    }
                )
            }

            confirmDeleteApp?.let { target ->
                AlertDialog(
                    onDismissRequest = { confirmDeleteApp = null },
                    title = { Text(strings.deleteApp) },
                    text = { Text("${target.name}?") },
                    confirmButton = {
                        Button(onClick = {
                            val id = target.id
                            confirmDeleteApp = null
                            onDeleteApp(id) { res ->
                                res.onSuccess { onShowMessage(strings.appDeletedMsg) }
                                    .onFailure { onShowMessage(it.message ?: "Delete failed") }
                            }
                        }) {
                            Text(strings.deleteApp)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDeleteApp = null }) { Text(strings.cancel) }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubmitOrEditAppScreen(
    existingApp: StoreApp?,
    categories: List<StoreCategorySpec>,
    onSubmit: (AppFormInput, (Result<Unit>) -> Unit) -> Unit,
    onDoneNavigateBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = LocalLanguage.current

    var name by remember(existingApp?.id) { mutableStateOf(existingApp?.name.orEmpty()) }
    var shortDesc by remember(existingApp?.id) { mutableStateOf(existingApp?.shortDescription.orEmpty()) }
    var fullDesc by remember(existingApp?.id) { mutableStateOf(existingApp?.description.orEmpty()) }
    var category by remember(existingApp?.id) { mutableStateOf(existingApp?.category ?: "Tools") }
    var categoryExpanded by remember { mutableStateOf(false) }

    var versionName by remember(existingApp?.id) { mutableStateOf(existingApp?.versionName ?: "1.0.0") }
    var versionCodeStr by remember(existingApp?.id) { mutableStateOf((existingApp?.versionCode ?: 1L).toString()) }
    var apkSizeStr by remember(existingApp?.id) { mutableStateOf((existingApp?.apkSizeMb ?: 12.5).toString()) }
    var minAndroid by remember(existingApp?.id) { mutableStateOf(existingApp?.minAndroidVersion ?: "Android 8.0+") }
    var changelog by remember(existingApp?.id) { mutableStateOf(existingApp?.changelog.orEmpty()) }
    var downloadUrl by remember(existingApp?.id) { mutableStateOf(existingApp?.downloadUrl.orEmpty()) }
    var iconUrl by remember(existingApp?.id) { mutableStateOf(existingApp?.iconUrl.orEmpty()) }
    var screenshotsRaw by remember(existingApp?.id) {
        mutableStateOf(existingApp?.screenshotUrls?.joinToString(", ").orEmpty())
    }
    var privacyUrl by remember(existingApp?.id) { mutableStateOf(existingApp?.privacyPolicyUrl.orEmpty()) }
    var supportContact by remember(existingApp?.id) { mutableStateOf(existingApp?.supportContact.orEmpty()) }
    var permissionsRaw by remember(existingApp?.id) {
        mutableStateOf(existingApp?.permissionsDisclosure?.joinToString(", ") ?: "Internet, Network State")
    }
    var isSaving by remember { mutableStateOf(false) }

    val commonPermissions = listOf("Internet", "Camera", "Location", "Notifications", "Bluetooth", "Microphone")

    // Zero-permission Android Photo Picker for selecting local icon preview or URI reference
    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onShowMessage(strings.imageSelectedMsg)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingApp == null) strings.submitNewApp else strings.editAppListing,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            SafetyNoticeBanner(strings.uploadLimitsNotice, isWarning = false)

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.appNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_form_name")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = shortDesc,
                    onValueChange = { shortDesc = it },
                    label = { Text(strings.shortDescLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_form_short_desc")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = fullDesc,
                    onValueChange = { fullDesc = it },
                    label = { Text(strings.fullDescLabel) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("app_form_full_desc")
                )
                Spacer(Modifier.height(10.dp))

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = AppCategories.localizedName(category, currentLanguage),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.categoryLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(AppCategories.localizedName(cat.slug, currentLanguage)) },
                                onClick = {
                                    category = cat.slug
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = versionName,
                        onValueChange = { versionName = it },
                        label = { Text(strings.versionNameLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = versionCodeStr,
                        onValueChange = { versionCodeStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.versionCodeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = apkSizeStr,
                        onValueChange = { apkSizeStr = it },
                        label = { Text(strings.apkSizeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minAndroid,
                        onValueChange = { minAndroid = it },
                        label = { Text(strings.minAndroidFieldLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = downloadUrl,
                    onValueChange = { downloadUrl = it },
                    label = { Text(strings.downloadUrlLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_form_download_url")
                )
                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = iconUrl,
                        onValueChange = { iconUrl = it },
                        label = { Text(strings.iconUrlLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            iconPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Default.Image, contentDescription = strings.pickFromGallery)
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = screenshotsRaw,
                    onValueChange = { screenshotsRaw = it },
                    label = { Text(strings.screenshotsLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = changelog,
                    onValueChange = { changelog = it },
                    label = { Text(strings.changelogLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = privacyUrl,
                    onValueChange = { privacyUrl = it },
                    label = { Text(strings.privacyUrlLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = supportContact,
                    onValueChange = { supportContact = it },
                    label = { Text(strings.supportContactLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = permissionsRaw,
                    onValueChange = { permissionsRaw = it },
                    label = { Text(strings.permissionsLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    commonPermissions.forEach { perm ->
                        val active = permissionsRaw.contains(perm, ignoreCase = true)
                        FilterChip(
                            selected = active,
                            onClick = {
                                val current = permissionsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                                if (active) current.removeAll { it.equals(perm, ignoreCase = true) }
                                else current.add(perm)
                                permissionsRaw = current.joinToString(", ")
                            },
                            label = { Text(perm) }
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                CyanVioletButton(
                    text = strings.submitForReviewBtn,
                    enabled = !isSaving,
                    onClick = {
                        val form = AppFormInput(
                            name = name,
                            shortDescription = shortDesc,
                            description = fullDesc,
                            category = category,
                            versionName = versionName,
                            versionCode = versionCodeStr.toIntOrNull() ?: 1,
                            apkSizeMb = apkSizeStr.toDoubleOrNull() ?: 0.0,
                            minAndroidVersion = minAndroid,
                            changelog = changelog,
                            downloadUrl = downloadUrl,
                            iconUrl = iconUrl,
                            screenshotUrls = screenshotsRaw.split(",").map { it.trim() }
                                .filter { it.startsWith("https://") }.take(8),
                            privacyPolicyUrl = privacyUrl,
                            permissionsDisclosure = permissionsRaw.split(",").map { it.trim() }
                                .filter { it.isNotBlank() }.take(20),
                            supportContact = supportContact
                        )
                        isSaving = true
                        onSubmit(form) { res ->
                            isSaving = false
                            res.onSuccess {
                                onShowMessage(strings.appSubmittedMsg)
                                onDoneNavigateBack()
                            }.onFailure {
                                onShowMessage(it.message ?: "Submission failed")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "submit_app_form_button"
                )
            }
        }
    }
}

@Composable
private fun DeveloperHeroBanner(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_dev_portal_banner),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF060B16).copy(alpha = 0.9f),
                            Color(0xFF060B16).copy(alpha = 0.4f)
                        )
                    )
                )
                .padding(18.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD0E6FF), maxLines = 2)
            }
        }
    }
}

@Composable
private fun DevMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
