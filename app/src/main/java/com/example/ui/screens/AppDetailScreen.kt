package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.firebase.InputSanitizer
import com.example.data.model.AppCategories
import com.example.data.model.AppReview
import com.example.data.model.AppStatus
import com.example.data.model.AppVersion
import com.example.data.model.StoreApp
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.i18n.LocalLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppIconBadge
import com.example.ui.components.CyanVioletButton
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.RatingDistributionChart
import com.example.ui.components.SafetyNoticeBanner
import com.example.ui.components.StarRatingSelector
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalStoreColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreen(
    appState: UiState<StoreApp?>,
    reviews: List<AppReview>,
    versions: List<AppVersion>,
    currentUserId: String,
    currentUserProfile: UserProfile?,
    isFavorite: Boolean,
    onLoadedRecentView: (StoreApp) -> Unit,
    onOpenDeveloperProfile: (String) -> Unit,
    onToggleFavorite: (StoreApp) -> Unit,
    onRecordDownloadAndOpen: (StoreApp, onOpen: (String) -> Unit, onError: (String) -> Unit) -> Unit,
    onSubmitReview: (StoreApp, Int, String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onDeleteMyReview: (onDone: (Result<Unit>) -> Unit) -> Unit,
    onReportReview: (String, String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onSubmitAppReport: (StoreApp, String, String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = LocalLanguage.current
    val storeColors = LocalStoreColors.current
    val context = LocalContext.current

    var showSafetyDialog by remember { mutableStateOf<StoreApp?>(null) }
    var showReportDialog by remember { mutableStateOf<StoreApp?>(null) }

    when (appState) {
        is UiState.Loading -> LoadingStateBox()
        is UiState.Error -> ErrorStateCard(appState.message)
        is UiState.Success -> {
            val app = appState.data
            if (app == null) {
                ErrorStateCard(strings.noAppsFound)
                return
            }

            LaunchedEffect(app.id, app.status) {
                onLoadedRecentView(app)
            }

            val myReview = reviews.firstOrNull { it.userId == currentUserId }
            var ratingInput by remember(myReview?.rating) {
                mutableIntStateOf((myReview?.rating ?: 5L).toInt().coerceIn(1, 5))
            }
            var commentInput by remember(myReview?.comment) {
                mutableStateOf(myReview?.comment.orEmpty())
            }
            var isSubmittingReview by remember { mutableStateOf(false) }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Card
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppIconBadge(name = app.name, iconUrl = app.iconUrl, size = 76.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable { onOpenDeveloperProfile(app.developerId) }
                                            .padding(vertical = 4.dp)
                                            .testTag("developer_profile_link")
                                    ) {
                                        Text(
                                            text = app.developerName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = storeColors.accentCyan
                                        )
                                        if (app.developerVerified) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Default.Verified,
                                                contentDescription = strings.verifiedDeveloper,
                                                tint = storeColors.accentCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AssistChip(
                                            onClick = {},
                                            label = { Text(AppCategories.localizedName(app.category, currentLanguage)) }
                                        )
                                        if (app.appStatus() != AppStatus.APPROVED) {
                                            StatusBadge(app.appStatus())
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // Key Stats Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatPill(
                                    label = strings.ratingLabel,
                                    value = "★ ${String.format(Locale.US, "%.1f", app.averageRating)} (${app.reviewCount})"
                                )
                                StatPill(
                                    label = strings.downloadsLabel,
                                    value = "${app.downloadCount}"
                                )
                                StatPill(
                                    label = strings.sizeLabel,
                                    value = String.format(Locale.US, "%.1f MB", app.apkSizeMb)
                                )
                                StatPill(
                                    label = strings.versionLabel,
                                    value = "v${app.versionName}"
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CyanVioletButton(
                                    text = "${strings.downloadApk} (v${app.versionName})",
                                    onClick = { showSafetyDialog = app },
                                    enabled = app.appStatus() == AppStatus.APPROVED,
                                    modifier = Modifier.weight(1f),
                                    testTag = "download_apk_button"
                                )
                                IconButton(
                                    onClick = { onToggleFavorite(app) },
                                    modifier = Modifier.testTag("detail_favorite_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = strings.navFavorites,
                                        tint = if (isFavorite) storeColors.danger else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "${app.name} v${app.versionName} (${app.developerName}) on Aayush App Store\n${app.downloadUrl}"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, strings.shareApp))
                                    },
                                    modifier = Modifier.testTag("detail_share_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = strings.shareApp)
                                }
                                IconButton(
                                    onClick = { showReportDialog = app },
                                    modifier = Modifier.testTag("detail_report_button")
                                ) {
                                    Icon(Icons.Default.Flag, contentDescription = strings.reportApp)
                                }
                            }
                        }
                    }

                    // Safety Notice
                    item {
                        SafetyNoticeBanner(text = strings.downloadSafetyBody, isWarning = true)
                    }

                    // Screenshots
                    if (app.screenshotUrls.isNotEmpty()) {
                        item {
                            Text(strings.screenshots, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(app.screenshotUrls) { url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "${app.name} screenshot",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(180.dp)
                                            .height(300.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, storeColors.glassBorder, RoundedCornerShape(16.dp))
                                    )
                                }
                            }
                        }
                    }

                    // About & Metadata
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.aboutApp, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            Text(app.description, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(12.dp))
                            val dateStr = remember(app.updatedAt) {
                                val date = app.updatedAt?.toDate() ?: app.createdAt?.toDate() ?: Date()
                                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
                            }
                            Text(
                                text = "${strings.minAndroidLabel}: ${app.minAndroidVersion}  •  ${strings.updatedLabel}: $dateStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (app.supportContact.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${strings.supportContactLabel}: ${app.supportContact}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = storeColors.accentCyan
                                )
                            }
                            if (app.privacyPolicyUrl.isNotBlank() && InputSanitizer.isSafeHttpsUrl(app.privacyPolicyUrl)) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(app.privacyPolicyUrl)))
                                    }
                                ) {
                                    Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.privacyPolicy)
                                }
                            }
                        }
                    }

                    // Permissions Disclosure
                    if (app.permissionsDisclosure.isNotEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(strings.permissionsDisclosure, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    app.permissionsDisclosure.forEach { perm ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, storeColors.glassBorder)
                                        ) {
                                            Text(
                                                text = perm,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Update History
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.updateHistory, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            if (versions.isEmpty()) {
                                Text(
                                    text = "v${app.versionName} • ${app.changelog.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            } else {
                                versions.forEach { ver ->
                                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                        Text(
                                            text = "v${ver.versionName} (${ver.minAndroidVersion} • ${String.format(Locale.US, "%.1f MB", ver.apkSizeMb)})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = storeColors.accentCyan
                                        )
                                        Text(
                                            text = ver.changelog.ifBlank { "-" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Rating Distribution & Review Composer
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(strings.ratingDistribution, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(10.dp))
                            RatingDistributionChart(reviews = reviews)
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = if (myReview == null) strings.writeReview else strings.editReview,
                                style = MaterialTheme.typography.titleMedium
                            )
                            StarRatingSelector(
                                rating = ratingInput,
                                onRatingSelected = { ratingInput = it }
                            )
                            OutlinedTextField(
                                value = commentInput,
                                onValueChange = { commentInput = it },
                                placeholder = { Text(strings.reviewCommentHint) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_comment_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CyanVioletButton(
                                    text = strings.submitReview,
                                    enabled = !isSubmittingReview && commentInput.trim().length >= 2,
                                    onClick = {
                                        isSubmittingReview = true
                                        onSubmitReview(app, ratingInput, commentInput) { res ->
                                            isSubmittingReview = false
                                            res.onSuccess {
                                                onShowMessage(strings.reviewSavedMsg)
                                            }.onFailure {
                                                onShowMessage(it.message ?: "Failed to save review")
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "submit_review_button"
                                )
                                if (myReview != null) {
                                    OutlinedButton(
                                        onClick = {
                                            isSubmittingReview = true
                                            onDeleteMyReview { res ->
                                                isSubmittingReview = false
                                                res.onSuccess {
                                                    commentInput = ""
                                                    onShowMessage(strings.reviewDeletedMsg)
                                                }.onFailure {
                                                    onShowMessage(it.message ?: "Failed to delete review")
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("delete_review_button")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.deleteReview)
                                    }
                                }
                            }
                        }
                    }

                    // Reviews List
                    item {
                        Text(
                            text = "${strings.reviewsLabel} (${reviews.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    if (reviews.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = strings.noReviewsYet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(reviews, key = { it.userId }) { rev ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rev.username,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = storeColors.starGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("${rev.rating}/5", style = MaterialTheme.typography.labelMedium)
                                        if (rev.userId != currentUserId) {
                                            IconButton(
                                                onClick = {
                                                    onReportReview(
                                                        rev.userId,
                                                        currentUserProfile?.displayName ?: "User"
                                                    ) { res ->
                                                        res.onSuccess {
                                                            onShowMessage(strings.reviewReportedMsg)
                                                        }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Default.Flag,
                                                    contentDescription = strings.reportApp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // Download Safety Warning Dialog
            showSafetyDialog?.let { targetApp ->
                AlertDialog(
                    onDismissRequest = { showSafetyDialog = null },
                    title = { Text(strings.downloadSafetyTitle) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.downloadSafetyBody, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${targetApp.name} v${targetApp.versionName} • ${String.format(Locale.US, "%.1f MB", targetApp.apkSizeMb)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = storeColors.accentCyan
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showSafetyDialog = null
                                if (!InputSanitizer.isSafeHttpsUrl(targetApp.downloadUrl)) {
                                    onShowMessage(strings.invalidDownloadUrlMsg)
                                } else {
                                    onRecordDownloadAndOpen(
                                        targetApp,
                                        { url ->
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            } catch (_: Exception) {
                                                onShowMessage(strings.downloadOpenErrorMsg)
                                            }
                                        },
                                        { err -> onShowMessage(err) }
                                    )
                                }
                            },
                            modifier = Modifier.testTag("confirm_download_button")
                        ) {
                            Text(strings.proceedDownload)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showSafetyDialog = null }) {
                            Text(strings.cancel)
                        }
                    }
                )
            }

            // Report App Dialog
            showReportDialog?.let { targetApp ->
                var reason by remember { mutableStateOf("") }
                var details by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { showReportDialog = null },
                    title = { Text("${strings.reportApp}: ${targetApp.name}") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = reason,
                                onValueChange = { reason = it },
                                label = { Text(strings.reportReason) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = details,
                                onValueChange = { details = it },
                                label = { Text(strings.reportDetails) },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            enabled = reason.trim().length >= 2 && details.trim().length >= 5,
                            onClick = {
                                val r = reason
                                val d = details
                                showReportDialog = null
                                onSubmitAppReport(targetApp, r, d) { res ->
                                    res.onSuccess {
                                        onShowMessage(strings.reportSubmittedMsg)
                                    }.onFailure {
                                        onShowMessage(it.message ?: "Failed to submit report")
                                    }
                                }
                            }
                        ) {
                            Text(strings.submitReport)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showReportDialog = null }) {
                            Text(strings.cancel)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
