package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.InputSanitizer
import com.example.data.model.DeveloperProfile
import com.example.data.model.StoreApp
import com.example.data.model.UiState
import com.example.i18n.LocalStrings
import com.example.ui.components.AppCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.theme.LocalStoreColors

@Composable
fun DeveloperProfileScreen(
    developerState: UiState<DeveloperProfile?>,
    developerApprovedApps: List<StoreApp>,
    favoriteIds: Set<String>,
    onOpenApp: (String) -> Unit,
    onToggleFavorite: (StoreApp, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val storeColors = LocalStoreColors.current
    val context = LocalContext.current

    when (developerState) {
        is UiState.Loading -> LoadingStateBox()
        is UiState.Error -> ErrorStateCard(developerState.message)
        is UiState.Success -> {
            val dev = developerState.data
            if (dev == null) {
                EmptyStateView(
                    title = strings.noAppsFound,
                    subtitle = strings.noAppsHint
                )
                return
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = dev.studioName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (dev.verifiedBadge) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = strings.verifiedDeveloper,
                                        tint = storeColors.accentCyan,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            if (dev.tagline.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = dev.tagline,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = storeColors.accentCyan
                                )
                            }
                            if (dev.description.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(dev.description, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${developerApprovedApps.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(strings.totalApps, style = MaterialTheme.typography.labelSmall)
                                }
                                Column {
                                    Text("${dev.totalDownloads}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(strings.totalDownloads, style = MaterialTheme.typography.labelSmall)
                                }
                                if (dev.contactEmail.isNotBlank()) {
                                    Column {
                                        Text(dev.contactEmail, style = MaterialTheme.typography.bodySmall)
                                        Text(strings.contactEmailLabel, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (dev.websiteUrl.isNotBlank() && InputSanitizer.isSafeHttpsUrl(dev.websiteUrl)) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dev.websiteUrl)))
                                    }
                                ) {
                                    Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(dev.websiteUrl)
                                }
                            }
                        }
                    }

                    if (developerApprovedApps.isEmpty()) {
                        item {
                            EmptyStateView(title = strings.noAppsFound, subtitle = strings.noAppsHint)
                        }
                    } else {
                        items(developerApprovedApps, key = { it.id }) { app ->
                            val isFav = app.id in favoriteIds
                            AppCard(
                                app = app,
                                isFavorite = isFav,
                                onClick = { onOpenApp(app.id) },
                                onToggleFavorite = { onToggleFavorite(app, isFav) }
                            )
                        }
                    }
                }
            }
        }
    }
}
