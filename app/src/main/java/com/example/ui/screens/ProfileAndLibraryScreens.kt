package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppCategories
import com.example.data.model.BookmarkApp
import com.example.data.model.DownloadEvent
import com.example.data.model.ReportItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.preferences.AppLanguage
import com.example.i18n.LocalLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppIconBadge
import com.example.ui.components.CyanVioletButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SafetyNoticeBanner
import com.example.ui.theme.LocalStoreColors

@Composable
fun FavoritesScreen(
    favorites: List<BookmarkApp>,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalStrings.current
    val currentLanguage = LocalLanguage.current
    val storeColors = LocalStoreColors.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = storeColors.danger)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.navFavorites, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
            }
            if (favorites.isEmpty()) {
                item {
                    EmptyStateView(
                        title = strings.navFavorites,
                        subtitle = strings.favoritesEmpty
                    )
                }
            } else {
                items(favorites, key = { it.appId }) { fav ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenApp(fav.appId) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconBadge(name = fav.appName, iconUrl = fav.iconUrl, size = 52.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fav.appName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${fav.developerName} • ${AppCategories.localizedName(fav.category, currentLanguage)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    isAdmin: Boolean,
    isEmailVerified: Boolean,
    language: AppLanguage,
    darkTheme: Boolean,
    downloads: List<DownloadEvent>,
    reports: List<ReportItem>,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSaveProfile: (String, String, String, (Result<Unit>) -> Unit) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSafety: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenContact: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalStrings.current
    val storeColors = LocalStoreColors.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    when (profileState) {
        is UiState.Loading -> LoadingStateBox()
        is UiState.Error -> ErrorStateCard(profileState.message)
        is UiState.Success -> {
            val profile = profileState.data
            var username by remember(profile?.username) { mutableStateOf(profile?.username.orEmpty()) }
            var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
            var bio by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
            var isSaving by remember { mutableStateOf(false) }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(strings.profileTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

                    if (profile?.suspended == true) {
                        SafetyNoticeBanner(strings.suspendedBanner, isWarning = true)
                    }

                    // User Header & Edit Card
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!profile?.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile?.photoUrl,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(64.dp).clip(CircleShape)
                                )
                            } else {
                                AppIconBadge(name = profile?.displayName ?: "U", iconUrl = "", size = 64.dp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile?.displayName ?: "User", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = profile?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (isEmailVerified) storeColors.success else storeColors.warning,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isEmailVerified) "Verified Google Account • ${profile?.role}" else "Unverified • ${profile?.role}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = storeColors.accentCyan
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(strings.displayNameLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(strings.usernameLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text(strings.bioLabel) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        CyanVioletButton(
                            text = strings.saveProfile,
                            enabled = !isSaving && profile?.suspended != true,
                            onClick = {
                                isSaving = true
                                onSaveProfile(username, displayName, bio) { res ->
                                    isSaving = false
                                    res.onSuccess {
                                        onShowMessage(strings.profileSavedMsg)
                                    }.onFailure {
                                        onShowMessage(it.message ?: "Save failed")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "save_profile_button"
                        )
                    }

                    // Admin Access Card (only shown when verified admin!)
                    if (isAdmin) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onOpenAdminPanel
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.AdminPanelSettings,
                                        contentDescription = strings.adminPanelTitle,
                                        tint = storeColors.accentCyan,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(strings.adminPanelTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = strings.adminCardSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text("→", style = MaterialTheme.typography.titleLarge, color = storeColors.accentCyan)
                            }
                        }
                    }

                    // Language & Theme Settings
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(strings.languageSetting, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppLanguage.entries.forEach { langOption ->
                                FilterChip(
                                    selected = language == langOption,
                                    onClick = { onSetLanguage(langOption) },
                                    label = { Text(langOption.label) },
                                    modifier = Modifier.testTag("profile_lang_${langOption.code}")
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(strings.themeSetting, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (darkTheme) strings.darkModeLabel else strings.lightModeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = darkTheme, onCheckedChange = onSetDarkTheme)
                        }
                    }

                    // Download History & Report History
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("${strings.myDownloads} (${downloads.size})", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        if (downloads.isEmpty()) {
                            Text("-", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            downloads.take(5).forEach { ev ->
                                Text(
                                    text = "• ${ev.appName} v${ev.versionName}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("${strings.myReports} (${reports.size})", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        if (reports.isEmpty()) {
                            Text("-", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            reports.take(5).forEach { rep ->
                                Text(
                                    text = "• ${rep.targetTitle}: ${rep.reason} [${rep.status}]",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // Info & Policies Navigation
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(strings.legalSectionTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.aboutStoreTitle)
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onOpenSafety, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.safetyGuideTitle)
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onOpenLegal, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.termsTitle)
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onOpenContact, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.contactTitle)
                        }
                    }

                    // Sign Out & Account Deletion
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.weight(1f).testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.signOut)
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = storeColors.danger),
                            border = BorderStroke(1.dp, storeColors.danger.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).testTag("delete_account_button")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.deleteAccount)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.footerCredit,
                        style = MaterialTheme.typography.labelMedium,
                        color = storeColors.accentViolet
                    )
                }
            }

            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text(strings.deleteAccount) },
                    text = { Text(strings.deleteAccountConfirm) },
                    confirmButton = {
                        Button(
                            onClick = {
                                showDeleteConfirm = false
                                onDeleteAccount()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = storeColors.danger)
                        ) {
                            Text(strings.deleteAccount)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
                    }
                )
            }
        }
    }
}
